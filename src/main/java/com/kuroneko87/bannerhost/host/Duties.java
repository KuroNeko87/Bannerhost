// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.host;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;

import java.util.*;

/**
 * Patrols and garrisons. Everything they need is written with the squad and the orders of its soldiers, so they go on
 * after a restart, and after their chunks were asleep, where they left off. They keep no chunks awake.
 */
final class Duties {
    private Duties() {}
    private static final int EVERY = 20, GIVE_UP = 1800;

    static void tick(MinecraftServer server, HostStore host) {
        if (server.getTickCount() % EVERY != 0) return;
        Map<Squad, List<Member>> men = null;
        for (var q : host.squads()) {
            if (q.duty == Squad.Duty.NONE) continue;
            if (men == null) { men = new HashMap<>(); for (var s : host.members()) { var x = s.isAlive() ? host.squadOf(s) : null; if (x != null) men.computeIfAbsent(x, k -> new ArrayList<>()).add(s); } }
            var all = men.getOrDefault(q, List.of());
            if (q.duty == Squad.Duty.PATROL) patrol(server.getTickCount(), host, q, all); else garrison(server.getTickCount(), host, q, all);
        }
    }

    // ---- patrol ----

    private static void patrol(long now, HostStore host, Squad q, List<Member> all) {
        var level = host.level(q.routeDimension);
        if (level == null || q.route.size() < 2) return;
        var men = all.stream().filter(s -> s.level() == level && !s.afraid() && s.listens()).toList();
        if (men.isEmpty()) { q.legSince = now; return; }
        if (men.stream().anyMatch(Member::occupied)) { q.arrived = 0; q.legSince = now; return; }
        // Whoever was away, or has just joined, marches with the others again.
        for (var s : men) if (!s.order().equals(q.order)) s.command(q.order);
        if (q.legSince == 0) q.legSince = now;
        // Nobody waits for those who have needs of their own or cannot march.
        var marching = men.stream().filter(Member::marches).toList();
        if (marching.isEmpty()) { q.legSince = now; return; }
        long there = marching.stream().filter(s -> s.slot() != null ? s.slot().distanceToSqr(s.position()) < 6 : q.order.pos() != null && q.order.pos().distToCenterSqr(s.position()) < 36).count();
        if (there * 3 >= marching.size() * 2L) { if (q.arrived == 0) q.arrived = now; } else q.arrived = 0;
        if (q.arrived != 0 && now - q.arrived >= Config.PATROL_REST.get() * 20L || now - q.legSince > GIVE_UP) next(now, host, q, level, men);
    }

    /** The next point whose ground is awake. Nobody marches into a chunk that sleeps. */
    static void next(long now, HostStore host, Squad q, ServerLevel level, List<Member> men) {
        q.legSince = now; q.arrived = 0;
        for (int i = 1; i < q.route.size(); i++) {
            int to = (q.leg + i) % q.route.size();
            if (!level.isPositionEntityTicking(q.route.get(to))) continue;
            go(host, q, to, men);
            return;
        }
    }
    static void go(HostStore host, Squad q, int leg, List<Member> men) {
        var from = q.order.pos() != null ? q.order.pos() : q.route.get(q.leg); var to = q.route.get(leg);
        if (!to.equals(from)) q.facing = (float) Math.toDegrees(Math.atan2(from.getX() - to.getX(), to.getZ() - from.getZ()));
        q.leg = leg;
        q.ordered(Order.guard(q.routeDimension, to));
        for (var s : men) s.command(q.order);
        host.changed();
    }

    // ---- garrison ----

    private static void garrison(long now, HostStore host, Squad q, List<Member> all) {
        var o = q.order;
        var level = o.kind() == Order.Kind.GUARD ? host.level(o.dimension()) : null;
        if (level == null) { q.duty = Squad.Duty.NONE; host.changed(); return; }
        var men = all.stream().filter(s -> s.level() == level && !s.afraid() && s.listens()).toList();
        if (men.isEmpty() || !level.isPositionEntityTicking(o.pos())) return;
        List<BlockPos> posts = null;
        var taken = new HashSet<BlockPos>(); int size = 0;
        for (var e : host.roster()) if (e.alive() && e.squad == q.number && q.owner.equals(e.standing.owner)) { size++; if (posted(q, e.order)) taken.add(e.order.pos()); }
        for (var u : host.foreign.units()) if (u.serves() && u.squad == q.number && q.owner.equals(u.owner)) { size++; if (posted(q, u.order())) taken.add(u.order().pos()); }
        for (var s : men) {
            if (posted(q, s.order()) || s.occupied()) continue;
            if (posts == null) posts = posts(level, o.pos(), size, men.stream().max(Comparator.comparingDouble(Member::room)).orElseThrow());
            var free = posts.stream().filter(p -> !taken.contains(p)).min(Comparator.comparingDouble(p -> p.distToCenterSqr(s.position()))).orElse(null);
            if (free == null) free = Places.around(level, o.pos(), taken.size());
            taken.add(free);
            s.command(Order.guard(o.dimension(), free));
        }
        // From time to time two of them change places, so that they do not take root.
        int every = Config.GARRISON_ROUNDS.get() * 20;
        if (every == 0) return;
        if (q.rounds == 0) q.rounds = now + every;
        if (now < q.rounds) return;
        q.rounds = now + every / 2 + level.random.nextInt(every);
        var idle = new ArrayList<>(men.stream().filter(s -> !s.occupied() && s.marches() && posted(q, s.order())).toList());
        if (idle.size() < 2) return;
        Collections.shuffle(idle, new Random(level.random.nextLong()));
        var a = idle.get(0); var b = idle.get(1); var post = a.order();
        a.command(b.order()); b.command(post);
    }
    private static boolean posted(Squad q, Order o) {
        double r = Config.GARRISON_RADIUS.get() + 3;
        return o.kind() == Order.Kind.GUARD && !o.equals(q.order) && o.dimension().equals(q.order.dimension()) && o.pos().distSqr(q.order.pos()) <= r * r;
    }

    /** Places all around the middle, further apart outside, each on solid ground at any height a wall or a cellar may have. */
    static List<BlockPos> posts(ServerLevel level, BlockPos middle, int n) { return posts(level, middle, n, null); }
    /** @param widest whoever needs the most room among them, or null for soldiers alone */
    private static List<BlockPos> posts(ServerLevel level, BlockPos middle, int n, @Nullable Member widest) {
        double apart = widest == null ? 4 : Math.max(4, Math.pow(widest.room() + 0.5, 2));
        var out = new ArrayList<BlockPos>(); double r = Config.GARRISON_RADIUS.get();
        for (int i = 0; i < n * 4 && out.size() < n; i++) {
            int k = i % Math.max(1, n); double d = Math.min(3, r) + Math.max(0, r - 3) * Math.sqrt((k + 0.5) / Math.max(1, n)), w = k * 2.39996 + i / Math.max(1, n) * 0.7;
            var at = ground(level, middle.offset((int) Math.round(Math.cos(w) * d), 0, (int) Math.round(Math.sin(w) * d)), widest);
            if (at != null && out.stream().allMatch(p -> p.distSqr(at) >= apart)) out.add(at);
        }
        return out;
    }
    @Nullable private static BlockPos ground(ServerLevel l, BlockPos near, @Nullable Member who) {
        if (!l.isLoaded(near)) return null;
        for (int i = 0; i <= 10; i++) {
            var p = near.above(i % 2 == 0 ? -i / 2 : (i + 1) / 2);
            if (l.getBlockState(p.below()).isFaceSturdy(l, p.below(), Direction.UP) && l.getFluidState(p).isEmpty() && l.noCollision(who == null ? Bannerhost.SOLDIER.get().getSpawnAABB(p.getX() + 0.5, p.getY(), p.getZ() + 0.5) : who.box(Vec3.atBottomCenterOf(p)))) return p.immutable();
        }
        return null;
    }
}
