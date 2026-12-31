// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.foreign;

import com.kuroneko87.bannerhost.api.BannerhostApi;
import com.kuroneko87.bannerhost.api.order.CommandSeat;
import com.kuroneko87.bannerhost.api.order.MilitaryOrder;
import com.kuroneko87.bannerhost.api.order.OrderStatus;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.Map;
import java.util.function.Function;

/** The ready-made walker. One goal in the mob for as long as it has an order, and nothing afterwards. */
final class March<T extends PathfinderMob> implements BannerhostApi.Walker<T> {
    private final int priority; private final double speed; private final Function<T, Component> hindrance;
    /** By identity: entities count as equal when their number is, also those of another world. */
    private final Map<T, Way> ways = new com.google.common.collect.MapMaker().weakKeys().makeMap();
    March(int priority, double speed, Function<T, Component> hindrance) { this.priority = priority; this.speed = speed; this.hindrance = hindrance; }

    @Override public OrderStatus offer(T m, MilitaryOrder o) {
        boolean follow = o.kind().equals(MilitaryOrder.FOLLOW) && o.leader() != null, guard = o.kind().equals(MilitaryOrder.GUARD) && o.post() != null;
        if (!follow && !guard) return OrderStatus.rejected(Component.translatable("bannerhost.unit.cannot"));
        var w = ways.get(m);
        if (w == null) { w = new Way(m, hindrance, speed); ways.put(m, w); m.goalSelector.addGoal(priority, w); }
        w.seat.take(o, now(m)); w.slot = null;
        if (o.urgency() == MilitaryOrder.Urgency.AT_ONCE) m.setTarget(null);
        return state(m);
    }
    @Override public OrderStatus check(T m, MilitaryOrder o) { var w = ways.get(m); return w != null && w.seat.renew(o, now(m)) ? state(m) : OrderStatus.revoked(Component.translatable("bannerhost.unit.other_task")); }
    private OrderStatus state(T m) { var why = hindrance.apply(m); return why == null ? OrderStatus.ACTIVE : OrderStatus.suspended(why); }
    @Override public void release(T m, MilitaryOrder o) { var w = ways.get(m); if (w != null && w.seat.leave(o)) end(m); }
    @Override public void revoke(T m) { if (ways.containsKey(m)) end(m); }
    private void end(T m) { var w = ways.remove(m); w.seat.clear(); m.goalSelector.removeGoal(w); }
    @Override public void place(T m, Vec3 at, Vec3 facing, boolean hold) { var w = ways.get(m); if (w != null) w.slot = at; }
    @Override public void leave(T m) { var w = ways.get(m); if (w != null) w.slot = null; }
    private static long now(PathfinderMob m) { return m.level().getGameTime(); }

    /** Holds no strong reference from the walker to the mob: the map forgets a mob that nobody else knows. */
    private static final class Way extends Goal {
        private final java.lang.ref.WeakReference<PathfinderMob> mob; private final Function<PathfinderMob, Component> hindrance; private final double speed;
        final CommandSeat seat = new CommandSeat(); @Nullable Vec3 slot; private int again;
        @SuppressWarnings("unchecked") Way(PathfinderMob m, Function<? extends PathfinderMob, Component> hindrance, double speed) { mob = new java.lang.ref.WeakReference<>(m); this.hindrance = (Function<PathfinderMob, Component>) hindrance; this.speed = speed; setFlags(EnumSet.of(Flag.MOVE)); }

        /** Holds the mob also where it has arrived, or its own goals would lead it away again. Fighting is its own affair, unless it has been called away. */
        @Override public boolean canUse() {
            var m = mob.get(); var o = m == null ? null : seat.order(now(m));
            return o != null && (m.getTarget() == null || o.urgency() == MilitaryOrder.Urgency.AT_ONCE) && hindrance.apply(m) == null;
        }
        @Nullable private Vec3 to() {
            var m = mob.get(); var o = m == null ? null : seat.order(now(m)); if (o == null) return null;
            if (slot != null) return m.position().distanceToSqr(slot) > 1 ? slot : null;
            if (o.post() != null) return o.post().dimension() == m.level().dimension() && o.post().pos().distToCenterSqr(m.position()) > 4 ? Vec3.atBottomCenterOf(o.post().pos()) : null;
            var leader = o.leader() == null ? null : m.level().getPlayerByUUID(o.leader());
            return leader != null && !leader.isSpectator() && m.distanceToSqr(leader) > 16 ? leader.position() : null;
        }
        @Override public void start() { again = 0; }
        @Override public void stop() { var m = mob.get(); if (m != null) m.getNavigation().stop(); }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void tick() {
            var m = mob.get(); var to = m == null ? null : to(); if (m == null) return;
            if (to == null) { if (!m.getNavigation().isDone()) m.getNavigation().stop(); return; }
            // Path finding is content with the neighbouring block, all the more for wide mobs. The last steps go straight.
            if (slot != null && Math.abs(to.y - m.getY()) < 1 && m.position().distanceToSqr(to) < (m.getNavigation().isDone() && again < 5 ? 16 : 6)) { m.getNavigation().stop(); m.getMoveControl().setWantedPosition(to.x, to.y, to.z, speed); again = 0; }
            else if (--again <= 0) { again = 5; m.getNavigation().moveTo(to.x, to.y, to.z, speed); }
        }
    }
}
