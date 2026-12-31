// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.combat;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;

import java.lang.ref.WeakReference;
import java.util.*;

/**
 * Where a soldier waits who sees an enemy but finds no free place at it. By default that is a ring around the
 * enemy: close behind the first line for hand to hand fighters, further back for archers and casters. From there a
 * freed place is taken at once. A formation can later supply its own places, see Soldier.standby.
 */
public final class Standby {
    private Standby() {}

    /** Decides where one soldier waits. Null means "no better place than here". */
    @FunctionalInterface
    public interface Positions { @Nullable BlockPos place(Soldier s, LivingEntity enemy); }

    private static final int SIDES = 12, PER_TICK = 6;
    /** Which soldier has which side of which enemy. Both weakly: a soldier knows his enemy, so an entry that held him would hold its own key and stay for ever. */
    private static final Map<Entity, Map<Integer, WeakReference<Soldier>>> TAKEN = new WeakHashMap<>();
    private static long tick; private static int used;

    public static void clear() { TAKEN.clear(); }

    /** At most a few new places per tick for the whole server, so that a large battle does not search for hundreds at once. */
    public static boolean mayPlan(Level l) {
        long now = l.getGameTime();
        if (now != tick) { tick = now; used = 0; }
        return used++ < PER_TICK;
    }

    public static final Positions RING = (s, enemy) -> {
        var sides = TAKEN.computeIfAbsent(enemy, e -> new HashMap<>());
        sides.values().removeIf(w -> { var x = w.get(); return x == null || x == s || !x.isAlive() || x.waitingFor() != enemy; });
        boolean close = s.fightsAs() == Engagement.Kind.MELEE;
        double inner = enemy.getBbWidth() / 2 + (close ? 3 : 8);
        int mine = (int) Math.round(Math.atan2(s.getZ() - enemy.getZ(), s.getX() - enemy.getX()) / (Math.PI * 2) * SIDES);
        for (int row = 0; row < 2; row++) for (int k = 0; k < SIDES; k++) {
            // nearest sides first, alternating left and right
            int side = Math.floorMod(mine + (k % 2 == 0 ? k / 2 : -(k + 1) / 2), SIDES), slot = (close ? 0 : 100) + row * SIDES + side;
            if (sides.containsKey(slot)) continue;
            double a = side * Math.PI * 2 / SIDES, r = inner + row * 1.8;
            var at = stand(enemy.level(), BlockPos.containing(enemy.getX() + Math.cos(a) * r, enemy.getY() + 0.1, enemy.getZ() + Math.sin(a) * r));
            if (at == null || !s.mayGo(Vec3.atBottomCenterOf(at)) || !close && !sees(s, at, enemy)) continue;
            sides.put(slot, new WeakReference<>(s));
            return at;
        }
        return null;
    };

    @Nullable
    private static BlockPos stand(Level l, BlockPos near) {
        for (int up : new int[]{0, 1, -1, 2, -2}) {
            var p = near.above(up);
            if (l.isLoaded(p) && l.getBlockState(p.below()).isFaceSturdy(l, p.below(), Direction.UP) && l.getFluidState(p).isEmpty() && l.noCollision(Bannerhost.SOLDIER.get().getSpawnAABB(p.getX() + 0.5, p.getY(), p.getZ() + 0.5))) return p;
        }
        return null;
    }
    private static boolean sees(Soldier s, BlockPos from, LivingEntity enemy) {
        return s.level().clip(new net.minecraft.world.level.ClipContext(Vec3.atBottomCenterOf(from).add(0, 1.6, 0), enemy.getEyePosition(), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, s)).getType() == net.minecraft.world.phys.HitResult.Type.MISS;
    }
}
