// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.host;

import com.kuroneko87.bannerhost.Config;
import com.kuroneko87.bannerhost.allegiance.Allegiance;
import com.kuroneko87.bannerhost.allegiance.Stance;
import com.kuroneko87.bannerhost.combat.Engagement;
import com.kuroneko87.bannerhost.item.CommandHornItem;
import com.kuroneko87.bannerhost.military.Formation;
import com.kuroneko87.bannerhost.net.Net;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;

import java.util.*;

/**
 * Who listens to a player, and what they are told. With nothing selected everybody in earshot obeys. A squad obeys
 * as a whole when one of its soldiers hears the horn.
 */
public final class Command {
    private Command() {}

    /** Selected squads and soldiers picked by hand. Lasts until the player leaves. */
    private static final class Selection { @Nullable UUID army; int squads; final Set<UUID> picked = new LinkedHashSet<>(); int shown; }
    private static final Map<UUID, Selection> SELECTED = new HashMap<>();
    static void clear() { SELECTED.clear(); Flanks.clear(); }
    static void forget(UUID player) { SELECTED.remove(player); refused = false; }
    private static Selection of(ServerPlayer p) { return SELECTED.computeIfAbsent(p.getUUID(), k -> new Selection()); }

    private record Called(Map<Squad, List<Member>> squads, List<Member> singles) {
        int count() { return singles.size() + squads.values().stream().mapToInt(List::size).sum(); }
    }

    // ---- whose soldiers ----

    /** The army this player gives orders to: his own, or one in which somebody has given him rights. */
    public static UUID army(ServerPlayer p) {
        var x = of(p);
        if (x.army != null && !armies(p).contains(x.army)) army(p, null);
        return x.army == null ? p.getUUID() : x.army;
    }
    public static void army(ServerPlayer p, @Nullable UUID owner) { var x = of(p); x.army = owner == null || owner.equals(p.getUUID()) ? null : owner; x.squads = 0; x.picked.clear(); }
    /** Other players who have given this one any right. */
    public static List<UUID> armies(ServerPlayer p) {
        var host = HostStore.get(); if (host == null) return List.of();
        var out = new LinkedHashSet<UUID>(); var me = p.getUUID();
        for (var q : host.squads()) if (q.rights.containsKey(me)) out.add(q.owner);
        for (var e : host.roster()) if (e.alive() && e.standing.owner != null && e.standing.commanders.contains(me)) out.add(e.standing.owner);
        out.remove(me);
        return List.copyOf(out);
    }
    public static boolean commands(ServerPlayer p, Squad q) { return q.owner.equals(p.getUUID()) || q.grants(p.getUUID(), Squad.ORDERS) || legion(p, q); }
    private static boolean legion(ServerPlayer p, Squad q) { var host = HostStore.get(); return host != null && host.roster().stream().anyMatch(e -> e.alive() && e.squad == q.number && q.owner.equals(e.standing.owner) && e.standing.commanders.contains(p.getUUID())); }

    /** Rights over one squad. Whoever loses them no longer leads it. */
    public static void grant(ServerPlayer owner, int number, UUID to, String name, int bits) {
        var host = HostStore.get(); if (host == null || number < 1 || number > Squad.MOST || to.equals(owner.getUUID())) return;
        var q = host.squad(owner.getUUID(), number); bits &= Squad.ALL;
        if (bits == 0) q.rights.remove(to); else q.rights.put(to, new Squad.Grant(name, bits));
        if ((bits & Squad.ORDERS) == 0) for (var e : host.roster()) if (e.alive() && e.squad == number && q.owner.equals(e.standing.owner) && e.order.kind() == Order.Kind.FOLLOW && to.equals(e.order.leader())) {
            var s = host.member(e.id);
            if (s != null) s.guardHere(); else host.order(e, Order.guard(e.dimension, e.pos));
            if (q.order.equals(Order.follow(to))) q.ordered(e.order);
        }
        if ((bits & Squad.ORDERS) == 0) host.foreign.speaking(owner, () -> { for (var u : host.foreign.here()) if (host.squadOf(u) == q && u.order().equals(Order.follow(to))) { u.guardHere(); if (q.order.equals(Order.follow(to))) q.ordered(u.order()); } });
        host.changed();
    }
    public static void rename(ServerPlayer owner, int number, String name) {
        var host = HostStore.get(); if (host == null || number < 1 || number > Squad.MOST) return;
        var clean = net.minecraft.util.StringUtil.filterText(net.minecraft.ChatFormatting.stripFormatting(name)).strip();
        host.squad(owner.getUUID(), number).name = clean.substring(0, Math.min(Squad.NAME, clean.length()));
        host.changed();
    }

    // ---- selecting ----

    public static boolean selected(ServerPlayer p, int squad) { return (of(p).squads >> squad & 1) != 0; }
    public static void select(ServerPlayer p, int squad) { of(p).squads ^= 1 << squad; }
    /** The same as a click on the squad's row, with an answer above the hotbar. */
    public static void quick(ServerPlayer p, int squad) {
        var host = HostStore.get(); if (host == null || squad < 1 || squad > Squad.MOST || !holdsHorn(p)) return;
        select(p, squad);
        var name = host.squad(army(p), squad).name; var label = name.isEmpty() ? String.valueOf(squad) : squad + " " + name;
        p.displayClientMessage(net.minecraft.network.chat.Component.translatable(selected(p, squad) ? "bannerhost.squad.selected" : "bannerhost.squad.deselected", label, strength(p, squad)[0]), true);
    }
    public static void selectNone(ServerPlayer p) { of(p).squads = 0; of(p).picked.clear(); }
    public static int picked(ServerPlayer p) { var host = HostStore.get(); of(p).picked.removeIf(u -> { if (host == null) return true; var e = host.entry(u); if (e != null) return !e.alive(); var f = host.foreign.byMember(u); return f == null || !f.serves(); }); return of(p).picked.size(); }
    /** @return whether he is picked now */
    public static boolean pick(ServerPlayer p, Member s) { var x = of(p).picked; if (x.remove(s.memberId())) return false; x.add(s.memberId()); return true; }

    private static boolean owns(ServerPlayer p, Member s) { return army(p).equals(s.standing().owner); }

    private static List<Member> heard(ServerPlayer p, HostStore host) {
        double r = Config.HORN_RANGE.get();
        return host.members().stream().filter(s -> s.level() == p.level() && s.isAlive() && s.distanceToSqr(p) <= r * r && s.mayOrder(p.getUUID()) && (owns(p, s) || of(p).army == null && s.standing().commanders.contains(p.getUUID()))).sorted(Comparator.comparingInt(Member::getId)).toList();
    }

    private static Called called(ServerPlayer p, HostStore host) {
        var sel = of(p); picked(p);
        boolean all = sel.squads == 0 && sel.picked.isEmpty();
        var squads = new TreeMap<Squad, List<Member>>(Comparator.comparingInt(q -> q.number)); var singles = new ArrayList<Member>();
        for (var s : heard(p, host)) {
            var q = owns(p, s) ? host.squadOf(s) : null;
            if (sel.picked.contains(s.memberId()) || all && q == null) singles.add(s);
            else if (q != null && (all || (sel.squads >> q.number & 1) != 0)) squads.putIfAbsent(q, new ArrayList<>());
        }
        if (!squads.isEmpty()) for (var s : host.members()) {
            var q = s.level() == p.level() && s.isAlive() && owns(p, s) && !sel.picked.contains(s.memberId()) ? host.squadOf(s) : null;
            if (q != null && squads.containsKey(q)) squads.get(q).add(s);
        }
        return new Called(squads, singles);
    }

    // ---- orders. Each returns how many obey. ----

    /** @return those who obey. Units of other mods may refuse, and the player reads why. */
    private static int told(ServerPlayer p, HostStore host, java.util.function.IntSupplier orders) {
        var n = new int[1];
        host.foreign.speaking(p, () -> n[0] = orders.getAsInt());
        int no = host.foreign.refusals(p); refused = n[0] > 0 && no >= n[0];
        return Math.max(0, n[0] - no);
    }
    private static boolean refused;
    /** Whether the last order was heard, but by nobody who could follow it. He has been told already. */
    public static boolean allRefused() { return refused; }

    private static void give(HostStore host, Squad q, List<Member> all, Order o) { q.ordered(o); for (var s : all) s.command(o); host.changed(); }

    static void guard(HostStore host, Squad q, List<Member> all, float facing) {
        var at = q.order.kind() == Order.Kind.FOLLOW && q.base != null && q.formation != Formation.NONE ? q.base : null;
        if (at == null) {
            double x = all.stream().mapToDouble(Member::getX).average().orElse(0), z = all.stream().mapToDouble(Member::getZ).average().orElse(0);
            at = all.stream().min(Comparator.comparingDouble(s -> s.distanceToSqr(x, s.getY(), z))).orElseThrow().position();
        }
        q.facing = facing;
        var o = Order.guard(all.get(0).level().dimension().location().toString(), BlockPos.containing(at.x, at.y + 0.1, at.z));
        // Without a formation everybody has a post of his own.
        if (q.formation == Formation.NONE) { q.ordered(o); all.forEach(Member::guardHere); host.changed(); } else give(host, q, all, o);
    }

    public static int follow(ServerPlayer p) { var host = HostStore.get(); return host == null ? 0 : told(p, host, () -> followNow(p)); }
    private static int followNow(ServerPlayer p) {
        var host = HostStore.get(); if (host == null) return 0;
        var c = called(p, host); var o = Order.follow(p.getUUID());
        c.squads.forEach((q, all) -> { q.duty = Squad.Duty.NONE; give(host, q, all, o); });
        for (var s : c.singles) s.command(o);
        return c.count();
    }

    public static int guard(ServerPlayer p) { var host = HostStore.get(); return host == null ? 0 : told(p, host, () -> guardNow(p)); }
    private static int guardNow(ServerPlayer p) {
        var host = HostStore.get(); if (host == null) return 0;
        var c = called(p, host);
        c.squads.forEach((q, all) -> { q.duty = Squad.Duty.NONE; guard(host, q, all, p.getYRot()); });
        for (var s : c.singles) s.guardHere();
        return c.count();
    }

    /** Squads line up side by side and look where the player looks. Everybody else gathers round the place. */
    public static int go(ServerPlayer p, BlockPos to) { var host = HostStore.get(); return host == null ? 0 : told(p, host, () -> go(p, host, called(p, host), to, p.getYRot())); }
    private static int go(ServerPlayer p, HostStore host, Called c, BlockPos to, float facing) {
        var d = p.level().dimension().location().toString();
        c.squads.keySet().forEach(q -> q.duty = Squad.Duty.NONE);
        var formed = c.squads.keySet().stream().filter(q -> q.formation != Formation.NONE).toList();
        double total = formed.stream().mapToDouble(q -> width(q, c.squads.get(q))).sum(), x = -total / 2;
        var f = Vec3.directionFromRotation(0, facing);
        for (var q : formed) {
            double w = width(q, c.squads.get(q)), side = x + w / 2; x += w;
            q.facing = facing;
            var at = to.offset((int) Math.round(-f.z * side), 0, (int) Math.round(f.x * side));
            give(host, q, c.squads.get(q), Order.guard(d, formed.size() == 1 ? to : Places.around(p.level(), at, 0)));
        }
        var rest = new ArrayList<>(c.singles);
        c.squads.forEach((q, all) -> { if (q.formation == Formation.NONE) { q.facing = facing; q.ordered(Order.guard(d, to)); rest.addAll(all); } });
        int i = 0;
        for (var s : rest) s.command(Order.guard(d, Places.around(p.level(), to, i++)));
        return c.count();
    }
    private static double width(Squad q, List<Member> all) { var s = Ranks.spots(q.formation, all.size(), 0, all.stream().mapToDouble(Member::room).max().orElse(Member.ROOM) / Member.ROOM); return s.stream().mapToDouble(Formation.Spot::right).max().orElse(0) - s.stream().mapToDouble(Formation.Spot::right).min().orElse(0) + 3; }

    /** The rally point if it is in reach, or else the player himself. */
    public static boolean toRally(ServerPlayer p) {
        var host = HostStore.get(); var o = host == null ? null : host.rally(p.getUUID()); double r = Config.RALLY_RANGE.get();
        return o != null && o.pos() != null && p.level().dimension().location().toString().equals(o.dimension()) && o.pos().distToCenterSqr(p.position()) <= r * r;
    }
    /** Everybody leaves his enemy, goes back to the rally point or the player, and stands guard there with his face to the enemy. */
    public static int retreat(ServerPlayer p) { var host = HostStore.get(); return host == null ? 0 : told(p, host, () -> retreatNow(p)); }
    private static int retreatNow(ServerPlayer p) {
        var host = HostStore.get(); if (host == null) return 0;
        var c = called(p, host); var all = everybody(c);
        if (all.isEmpty()) return 0;
        var to = toRally(p) ? host.rally(p.getUUID()).pos() : p.blockPosition();
        // From the new place towards their enemies, or if they have none towards where they come from.
        var foes = all.stream().map(Member::getTarget).filter(Objects::nonNull).distinct().toList();
        var from = foes.isEmpty() ? all.stream().map(Member::position).toList() : foes.stream().map(LivingEntity::position).toList();
        double x = from.stream().mapToDouble(Vec3::x).average().orElse(0) - to.getX() - 0.5, z = from.stream().mapToDouble(Vec3::z).average().orElse(0) - to.getZ() - 0.5;
        // Pressed by an enemy, archers and casters cover the others. A second call takes them along at once.
        var cover = foes.isEmpty() || Config.COVER.get() == 0 ? List.<Member>of() : all.stream().filter(s -> s.fightsAs() != Engagement.Kind.MELEE && !s.covering() && !s.breakingOff() && !s.fleeing()).toList();
        var others = all.stream().filter(s -> !cover.contains(s)).toList();
        int n = go(p, host, c, to, x * x + z * z < 4 ? p.getYRot() : (float) Math.toDegrees(Math.atan2(-x, z)));
        others.forEach(Member::breakOff);
        if (others.isEmpty()) cover.forEach(Member::breakOff); else cover.forEach(s -> s.cover(others, Vec3.atBottomCenterOf(to)));
        return n;
    }
    /** Everybody leaves his enemy and returns to his place. Whoever was sent away from his squad comes back to it. */
    public static int regroup(ServerPlayer p) { var host = HostStore.get(); return host == null ? 0 : told(p, host, () -> regroupNow(p)); }
    private static int regroupNow(ServerPlayer p) {
        var host = HostStore.get(); if (host == null) return 0;
        var c = called(p, host); var me = Order.follow(p.getUUID());
        c.squads.forEach((q, all) -> {
            if ((q.formation == Formation.NONE || q.duty == Squad.Duty.GARRISON) && q.order.kind() == Order.Kind.GUARD) all.forEach(s -> s.command(s.order().kind() == Order.Kind.GUARD ? s.order() : q.order)); // each has a post of his own
            else give(host, q, all, q.order.kind() == Order.Kind.FREE ? me : q.order);
        });
        for (var s : c.singles) s.command(s.order().kind() == Order.Kind.FREE ? me : s.order());
        // Whoever has lost his courage finds it again first.
        everybody(c).forEach(s -> { s.takeHeart(); s.breakOff(); });
        return c.count();
    }
    private static List<Member> everybody(Called c) { var all = new ArrayList<>(c.singles); c.squads.values().forEach(all::addAll); return all; }

    /** Those told to attack leave their places for this one enemy and come back when it is dead. */
    public static int attack(ServerPlayer p, LivingEntity e) { var host = HostStore.get(); return host == null ? 0 : told(p, host, () -> attackNow(p, e)); }
    private static int attackNow(ServerPlayer p, LivingEntity e) {
        var host = HostStore.get(); if (host == null || !mayAttack(p, e)) return 0;
        var c = called(p, host);
        c.squads.values().forEach(all -> all.forEach(s -> s.attack(e)));
        c.singles.forEach(s -> s.attack(e));
        return c.count();
    }
    /**
     * One squad goes round the enemy and falls on his side. Of several the first attacks from the front while the others
     * take both sides. Soldiers without a squad go with the first.
     */
    public static int flank(ServerPlayer p, LivingEntity e) { var host = HostStore.get(); return host == null ? 0 : told(p, host, () -> flankNow(p, e)); }
    private static int flankNow(ServerPlayer p, LivingEntity e) {
        var host = HostStore.get(); if (host == null || !mayAttack(p, e)) return 0;
        var c = called(p, host);
        var groups = new ArrayList<List<Member>>(c.squads.values());
        if (!c.singles.isEmpty()) { if (groups.isEmpty()) groups.add(c.singles); else { var one = new ArrayList<>(groups.get(0)); one.addAll(c.singles); groups.set(0, one); } }
        groups.removeIf(List::isEmpty);
        if (groups.isEmpty()) return 0;
        var front = groups.size() > 1 ? groups.remove(0) : List.<Member>of();
        front.forEach(s -> s.attack(e));
        Flanks.begin(p.position(), e, front, groups);
        return c.count();
    }
    /** Enemies, and monsters that are still calm. Nobody can be sent against a villager, an animal or another player's people at peace. */
    public static boolean mayAttack(ServerPlayer p, LivingEntity e) { var s = Allegiance.stance(p, e); return e.isAlive() && !Allegiance.vetoed(p, e) && (s == Stance.ENEMY || s == Stance.NEUTRAL && e instanceof Enemy && Allegiance.side(e) == null); }

    // ---- squads ----

    /** Selected squads, or all that hear the player. */
    private static List<Squad> meant(ServerPlayer p, HostStore host) {
        int sel = of(p).squads;
        return sel == 0 ? List.copyOf(called(p, host).squads.keySet()) : host.squads().stream().filter(q -> q.owner.equals(army(p)) && commands(p, q) && (sel >> q.number & 1) != 0).toList();
    }
    public static void formation(ServerPlayer p, Formation f) { var host = HostStore.get(); if (host == null) return;
    for (var q : meant(p, host)) {
        boolean regroup = f != q.formation && (f == Formation.NONE || q.formation == Formation.NONE) && q.order.kind() == Order.Kind.GUARD && q.duty == Squad.Duty.NONE;
        q.formation = f; q.signature = null; q.narrowUntil = 0;
        var all = regroup ? host.members().stream().filter(s -> s.isAlive() && s.level() == p.level() && host.squadOf(s) == q).toList() : List.<Member>of();
        if (!all.isEmpty()) guard(host, q, all, q.facing);
    } host.changed(); }
    public static void hold(ServerPlayer p, boolean hold) { var host = HostStore.get(); if (host == null) return; for (var q : meant(p, host)) { q.hold = hold; q.signature = null; } host.changed(); }

    /** Puts the picked soldiers into a squad, or if there are none everybody in earshot who has no squad. */
    public static int assign(ServerPlayer p, int number) {
        // Only the owner decides who belongs to a squad.
        var host = HostStore.get(); if (host == null || number < 0 || number > Squad.MOST || of(p).army != null) return 0;
        var who = new ArrayList<RosterEntry>(); var foreign = new ArrayList<com.kuroneko87.bannerhost.foreign.Unit>();
        var ids = picked(p) > 0 ? List.copyOf(of(p).picked) : number > 0 ? heard(p, host).stream().filter(s -> owns(p, s) && host.squadOf(s) == null).map(Member::memberId).toList() : List.<UUID>of();
        for (var u : ids) { var e = host.entry(u); var f = e == null ? host.foreign.byMember(u) : null; if (e != null && p.getUUID().equals(e.standing.owner)) who.add(e); if (f != null && p.getUUID().equals(f.owner)) foreign.add(f); }
        of(p).picked.clear();
        return assign(p, host, who, number) + join(p, host, foreign, number);
    }
    /** The same for soldiers of other mods. Whether they follow the squad's order is their own affair, their place they have. */
    public static int join(ServerPlayer p, HostStore host, List<com.kuroneko87.bannerhost.foreign.Unit> who, int number) {
        if (who.isEmpty()) return 0;
        var q = number == 0 ? null : host.squad(p.getUUID(), number);
        if (q != null && q.order.kind() == Order.Kind.FREE) q.ordered(Order.follow(p.getUUID()));
        host.foreign.speaking(p, () -> { for (var u : who) { host.foreign.assign(u.key, number); if (q != null && u.here() != null) u.here().command(q.order); } });
        host.foreign.refusals(p); host.changed();
        return who.size();
    }
    public static int assign(ServerPlayer p, HostStore host, List<RosterEntry> who, int number) {
        if (who.isEmpty()) return 0;
        var q = number == 0 ? null : host.squad(p.getUUID(), number);
        for (var e : who) { e.squad = number; if (q != null) host.order(e, q.order.kind() == Order.Kind.FREE ? Order.follow(p.getUUID()) : q.order); }
        if (q != null && q.order.kind() == Order.Kind.FREE) q.ordered(Order.follow(p.getUUID()));
        host.changed();
        return who.size();
    }

    // ---- patrols and garrisons ----

    private static final int STAGE = 64;
    /** @return the number of points of the route, 0 if no squad is meant, -1 if it is too far from the last point, -2 if there are too many */
    public static int point(ServerPlayer p, BlockPos at) {
        var host = HostStore.get(); if (host == null) return 0;
        var d = p.level().dimension().location().toString(); int n = 0;
        for (var q : meant(p, host)) {
            if (!q.planning || !d.equals(q.routeDimension)) { q.route.clear(); q.planning = true; q.routeDimension = d; q.leg = 0; if (q.duty == Squad.Duty.PATROL) q.duty = Squad.Duty.NONE; }
            if (q.route.size() >= Squad.POINTS) return -2;
            if (!q.route.isEmpty() && q.route.get(q.route.size() - 1).distSqr(at) > STAGE * STAGE) return -1;
            q.route.add(at.immutable()); n = Math.max(n, q.route.size());
            for (var x : q.route) p.serverLevel().sendParticles(p, net.minecraft.core.particles.ParticleTypes.END_ROD, true, x.getX() + 0.5, x.getY() + 1.2, x.getZ() + 0.5, 24, 0.05, 0.7, 0.05, 0.005);
        }
        host.changed();
        return n;
    }
    public static boolean hasRoute(ServerPlayer p) { var host = HostStore.get(); return host != null && called(p, host).squads.keySet().stream().anyMatch(q -> q.route.size() >= 2 && q.routeDimension.equals(p.level().dimension().location().toString())); }
    /** Those with a route of two points or more walk it, beginning with the nearest. */
    public static int patrol(ServerPlayer p) { var host = HostStore.get(); return host == null ? 0 : told(p, host, () -> patrolNow(p)); }
    private static int patrolNow(ServerPlayer p) {
        var host = HostStore.get(); if (host == null) return 0;
        int n = 0;
        for (var x : called(p, host).squads.entrySet()) {
            var q = x.getKey();
            if (q.route.size() < 2 || !q.routeDimension.equals(p.level().dimension().location().toString())) continue;
            q.planning = false; q.duty = Squad.Duty.PATROL; q.arrived = q.legSince = 0;
            int near = 0; for (int i = 1; i < q.route.size(); i++) if (q.route.get(i).distSqr(p.blockPosition()) < q.route.get(near).distSqr(p.blockPosition())) near = i;
            Duties.go(host, q, near, x.getValue());
            n += x.getValue().size();
        }
        return n;
    }
    /** Each squad keeps posts all around that place. Soldiers without a squad stand guard there. */
    public static int garrison(ServerPlayer p, BlockPos at) { var host = HostStore.get(); return host == null ? 0 : told(p, host, () -> garrisonNow(p, at)); }
    private static int garrisonNow(ServerPlayer p, BlockPos at) {
        var host = HostStore.get(); if (host == null) return 0;
        var c = called(p, host); var o = Order.guard(p.level().dimension().location().toString(), at);
        c.squads.forEach((q, all) -> { q.duty = Squad.Duty.GARRISON; q.rounds = 0; q.facing = p.getYRot(); give(host, q, all, o); });
        int i = 0; for (var s : c.singles) s.command(Order.guard(o.dimension(), Places.around(p.level(), at, i++)));
        return c.count();
    }

    // ---- what the player looks at ----

    private static final double SIGHT = 64;
    @Nullable public static BlockPos spot(ServerPlayer p) {
        var hit = p.level().clip(new ClipContext(p.getEyePosition(), p.getEyePosition().add(p.getLookAngle().scale(SIGHT)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        return hit.getType() == HitResult.Type.BLOCK ? ((BlockHitResult) hit).getBlockPos().relative(((BlockHitResult) hit).getDirection()) : null;
    }
    @Nullable public static LivingEntity enemy(ServerPlayer p) {
        var eye = p.getEyePosition(); var far = p.getLookAngle().scale(SIGHT);
        var wall = p.level().clip(new ClipContext(eye, eye.add(far), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation();
        var hit = ProjectileUtil.getEntityHitResult(p.level(), p, eye, wall, p.getBoundingBox().expandTowards(far).inflate(1), e -> e instanceof LivingEntity l && mayAttack(p, l), 0.5F);
        return hit == null ? null : (LivingEntity) hit.getEntity();
    }

    // ---- showing who listens ----

    public static boolean holdsHorn(net.minecraft.world.entity.player.Player p) { return p.getMainHandItem().getItem() instanceof CommandHornItem || p.getOffhandItem().getItem() instanceof CommandHornItem; }

    /** While a player holds the horn, the soldiers who would obey are outlined for him alone. */
    static void tick(MinecraftServer server, HostStore host) {
        if (server.getTickCount() % 5 == 0) Flanks.tick();
        if (server.getTickCount() % 10 != 0) return;
        for (var p : server.getPlayerList().getPlayers()) {
            var sel = SELECTED.get(p.getUUID());
            boolean horn = holdsHorn(p);
            if (!horn && (sel == null || sel.shown == 0)) continue;
            var ids = new ArrayList<Integer>();
            if (horn && sel != null && (sel.squads != 0 || !sel.picked.isEmpty())) { var c = called(p, host); c.singles.forEach(s -> ids.add(s.getId())); c.squads.values().forEach(x -> x.forEach(s -> ids.add(s.getId()))); }
            Collections.sort(ids);
            int now = ids.isEmpty() ? 0 : ids.hashCode();
            sel = of(p);
            if (now == sel.shown) continue;
            sel.shown = now;
            Net.marked(p, ids);
        }
    }

    // ---- numbers for the screen ----

    /** Soldiers, how many of them are here, their health in percent, and how many run from a fight. */
    public static int[] strength(ServerPlayer p, int number) {
        var host = HostStore.get(); int n = 0, here = 0, flee = 0; double health = 0, full = 0;
        if (host != null) for (var e : host.roster()) if (e.alive() && e.squad == number && army(p).equals(e.standing.owner) && commands(p, host.squad(army(p), number))) {
            n++; health += e.health; full += e.maxHealth;
            var s = host.member(e.id); if (s != null && s.level() == p.level()) { here++; if (s.fleeing()) flee++; }
        }
        if (host != null && commands(p, host.squad(army(p), number))) for (var u : host.foreign.units()) if (u.serves() && u.squad == number && army(p).equals(u.owner)) {
            n++; health += u.health(); full += u.maxHealth(); if (u.here() != null && u.here().level() == p.level()) { here++; if (u.here().fleeing()) flee++; }
        }
        return new int[]{n, here, full == 0 ? 0 : (int) Math.round(health / full * 100), flee};
    }
}
