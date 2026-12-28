// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.host;

import net.minecraft.world.phys.shapes.CollisionContext;
import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.combat.Engagement;
import com.kuroneko87.bannerhost.combat.WeaponProfiles;
import com.kuroneko87.bannerhost.military.Formation;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;

import java.util.*;

/**
 * Gives every soldier of a squad his place in the formation. The squad's first row hangs behind its leader like a
 * cart behind a horse: it turns with the way he walks, not with where he looks. Where a formation finds no room,
 * the squad narrows to a column, and who still has no place simply follows.
 */
final class Ranks {
    private static final int EVERY = 5, NARROW = 60;
    private final HostStore host;
    Ranks(HostStore host) { this.host = host; }

    void tick(MinecraftServer server) {
        if (server.getTickCount() % EVERY != 0 || host.squads().isEmpty()) return;
        long now = server.getTickCount();
        var members = new HashMap<Squad, List<Soldier>>();
        for (var s : host.loaded()) {
            var q = host.squadOf(s);
            if (q == null || q.formation == Formation.NONE || !s.isAlive() || s.order.kind() == Order.Kind.FREE || !s.order.equals(q.order)) { s.leaveRanks(); continue; }
            members.computeIfAbsent(q, k -> new ArrayList<>()).add(s);
        }
        // Several squads behind one leader march one after the other.
        record Tail(Vec3 at, double fx, double fz) {}
        var tails = new HashMap<UUID, Tail>();
        members.keySet().stream().sorted(Comparator.comparingInt(q -> q.number)).forEach(q -> {
            var all = members.get(q);
            ServerLevel level; Vec3 base;
            if (q.order.kind() == Order.Kind.FOLLOW) {
                var p = server.getPlayerList().getPlayer(q.order.leader());
                if (p == null) { all.forEach(Soldier::leaveRanks); return; }
                level = p.serverLevel();
                // The first squad is drawn by the leader, each further one by the last row of the squad before it.
                var v = Vec3.directionFromRotation(0, p.getYRot());
                var ahead = tails.getOrDefault(p.getUUID(), new Tail(p.position(), v.x, v.z));
                double tow = tails.containsKey(p.getUUID()) ? 3 : 2.5;
                if (q.base == null || q.base.distanceToSqr(ahead.at) > 24 * 24) { q.fx = ahead.fx; q.fz = ahead.fz; q.base = new Vec3(ahead.at.x - q.fx * tow, p.getY(), ahead.at.z - q.fz * tow); }
                double dx = ahead.at.x - q.base.x, dz = ahead.at.z - q.base.z, d = Math.sqrt(dx * dx + dz * dz);
                if (d > tow + 0.2) { q.fx = dx / d; q.fz = dz / d; q.base = new Vec3(ahead.at.x - q.fx * tow, p.getY(), ahead.at.z - q.fz * tow); }
                base = q.base;
            } else {
                level = host.level(q.order.dimension());
                if (level == null) return;
                var v = Vec3.directionFromRotation(0, q.facing); q.fx = v.x; q.fz = v.z;
                base = q.base = Vec3.atBottomCenterOf(q.order.pos());
            }
            all.removeIf(s -> { if (s.level() == level) return false; s.leaveRanks(); return true; });
            if (all.isEmpty()) return;
            place(q, level, base, all, now);
            if (q.order.kind() == Order.Kind.FOLLOW) {
                double depth = q.spots.stream().mapToDouble(Formation.Spot::back).max().orElse(0);
                tails.put(q.order.leader(), new Tail(new Vec3(base.x - q.fx * depth, base.y, base.z - q.fz * depth), q.fx, q.fz));
            }
        });
    }

    /** Lower numbers stand further forward: shields, other close fighters, long weapons, archers, casters. */
    private static int role(Soldier s) {
        return switch (s.fightsAs()) {
            case RANGED -> 3;
            case MAGIC -> 4;
            case MELEE -> s.healsOnly() ? 4 : WeaponProfiles.of(s.getMainHandItem(), s).range() >= Engagement.LONG ? 2 : s.getOffhandItem().getItem() instanceof ShieldItem ? 0 : 1;
        };
    }

    private void place(Squad q, ServerLevel l, Vec3 base, List<Soldier> all, long now) {
        var form = now < q.narrowUntil ? Formation.COLUMN : q.formation;
        var roles = new HashMap<Soldier, Integer>();
        for (var s : all) roles.put(s, role(s));
        all.sort(Comparator.<Soldier>comparingInt(roles::get).thenComparing(s -> s.soldierId));
        var signature = new StringBuilder(form.name());
        for (var s : all) signature.append(s.getId()).append(':').append(roles.get(s)).append(' ');
        boolean again = !signature.toString().equals(q.signature);
        if (again) { q.signature = signature.toString(); assign(q, form, all, roles, base); }
        else if (q.placedAt != null && q.placedAt.distanceToSqr(base) < 0.25 && q.placedX * q.fx + q.placedZ * q.fz > 0.99 && now - q.placedTick < 40) return;
        q.placedAt = base; q.placedX = q.fx; q.placedZ = q.fz; q.placedTick = now;
        int without = 0;
        for (var s : all) {
            var i = q.places.get(s.soldierId);
            var at = i == null ? null : ground(l, base, q.spots.get(i), q);
            if (at == null) { without++; s.leaveRanks(); } else s.takeRank(at, q.fx, q.fz, q.hold);
        }
        if (without * 3 > all.size() && form != Formation.COLUMN) { q.narrowUntil = now + NARROW; place(q, l, base, all, now); }
        else if (form != q.formation && without * 3 <= all.size() && q.narrowUntil - now <= EVERY && !fits(q, l, base, all.size() - shooters(all, roles), shooters(all, roles))) q.narrowUntil = now + NARROW;
    }
    private static int shooters(List<Soldier> all, Map<Soldier, Integer> roles) { return (int) all.stream().filter(s -> roles.get(s) >= 3).count(); }

    private static boolean fits(Squad q, ServerLevel l, Vec3 base, int fighters, int shooters) {
        var spots = q.formation.spots(fighters, shooters);
        return spots.stream().filter(x -> ground(l, base, x, q) == null).count() * 3 <= spots.size();
    }

    /** Everyone to a place in his row, left to left and right to right, so that nobody has to cross the others. */
    private static void assign(Squad q, Formation form, List<Soldier> all, Map<Soldier, Integer> roles, Vec3 base) {
        int back = shooters(all, roles);
        q.spots = form.spots(all.size() - back, back);
        q.places.clear();
        for (int i = 0; i < all.size(); ) {
            int row = q.spots.get(i).row(), end = i;
            while (end < all.size() && q.spots.get(end).row() == row) end++;
            var who = new ArrayList<>(all.subList(i, end));
            who.sort(Comparator.comparingDouble(s -> (s.getX() - base.x) * -q.fz + (s.getZ() - base.z) * q.fx));
            var where = new ArrayList<Integer>();
            for (int k = i; k < end; k++) where.add(k);
            where.sort(Comparator.comparingDouble(k -> q.spots.get(k).right()));
            for (int k = 0; k < who.size(); k++) q.places.put(who.get(k).soldierId, where.get(k));
            i = end;
        }
    }

    /** Solid ground at that spot that the squad can see from its middle, so nobody lines up in the house next door. */
    @Nullable
    private static Vec3 ground(ServerLevel l, Vec3 base, Formation.Spot spot, Squad q) {
        double x = base.x - q.fz * spot.right() - q.fx * spot.back(), z = base.z + q.fx * spot.right() - q.fz * spot.back();
        var near = BlockPos.containing(x, base.y + 0.1, z);
        if (!l.isLoaded(near)) return null;
        int reach = 1 + (int) Math.min(4, (Math.abs(spot.right()) + spot.back()) / 2);
        for (int i = 0; i <= reach * 2; i++) {
            var p = near.above(i % 2 == 0 ? -i / 2 : (i + 1) / 2);
            if (!l.getBlockState(p.below()).isFaceSturdy(l, p.below(), Direction.UP) || !l.getFluidState(p).isEmpty() || !l.noCollision(Bannerhost.SOLDIER.get().getSpawnAABB(x, p.getY(), z))) continue;
            var at = new Vec3(x, p.getY(), z);
            var from = base.add(0, 1.6, 0); var to = at.add(0, 1.6, 0);
            if (from.distanceToSqr(to) > 0.01 && l.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty())).getType() != HitResult.Type.MISS) return null;
            return at;
        }
        return null;
    }

    /** The leader is gone. His squads stand guard where they are, still in formation. */
    void halt(UUID leader) {
        for (var q : host.squads()) {
            if (q.order.kind() != Order.Kind.FOLLOW || !leader.equals(q.order.leader())) continue;
            var all = host.loaded().stream().filter(s -> host.squadOf(s) == q && s.order.equals(q.order)).toList();
            if (all.isEmpty()) continue;
            Command.guard(host, q, all, (float) Math.toDegrees(Math.atan2(-q.fx, q.fz)));
        }
    }
}
