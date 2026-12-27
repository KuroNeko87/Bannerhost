// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.combat;

import com.kuroneko87.bannerhost.Config;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

import java.util.*;

/**
 * Who is fighting whom. Each target has separate places for melee, ranged and magic. Soldiers that find no place
 * look for another target instead of queueing up. Only soldiers are counted, nobody else is restricted.
 */
public final class Engagement {
    private Engagement() {}

    public enum Kind { MELEE, RANGED, MAGIC }

    /** From here on a weapon can strike past a comrade, so its bearer takes half a place. */
    public static final double LONG = 3.25;

    private static final Map<Entity, Set<Soldier>> ATTACKERS = new WeakHashMap<>();
    private record Room(long at, int spots) {}
    private static final Map<Entity, Room> ROOM = new WeakHashMap<>();

    public static void clear() { ATTACKERS.clear(); ROOM.clear(); }

    private static Set<Soldier> current(LivingEntity target) {
        var set = ATTACKERS.get(target);
        if (set == null) return Set.of();
        set.removeIf(s -> !s.isAlive() || s.isRemoved() || s.getTarget() != target);
        return set;
    }

    public static int count(LivingEntity target, Kind kind) { return (int) current(target).stream().filter(s -> s.fightsAs() == kind).count(); }

    /** Places in use. A long weapon uses half of one. */
    private static double used(LivingEntity target, Kind kind, Soldier except) {
        double n = 0;
        for (var s : current(target)) if (s != except && s.fightsAs() == kind) n += weight(s, kind);
        return n;
    }
    private static double weight(Soldier s, Kind kind) { return kind == Kind.MELEE && WeaponProfiles.of(s.getMainHandItem(), s).range() >= LONG ? 0.5 : 1; }

    public static double capacity(LivingEntity target, Kind kind) {
        return switch (kind) {
            case RANGED -> Config.RANGED_LIMIT.get();
            case MAGIC -> Config.CASTER_LIMIT.get();
            case MELEE -> {
                int limit = Config.MELEE_LIMIT.get(), wide = Math.max(0, Math.round(target.getBbWidth()) - 1);
                // Four places need eight open sides. A target in a corridor has room for fewer.
                double open = spots(target) / 8.0;
                yield Math.max(1, (limit + wide * 2) * open);
            }
        };
    }

    public static boolean hasRoom(LivingEntity target, Soldier s) {
        var k = s.fightsAs();
        return used(target, k, s) + weight(s, k) <= capacity(target, k) + 1.0E-6;
    }

    public static void join(LivingEntity target, Soldier s) { ATTACKERS.computeIfAbsent(target, t -> Collections.newSetFromMap(new WeakHashMap<>())).add(s); }

    /** Damage kept when many strike one target at once. */
    public static float crowdFactor(LivingEntity target) {
        double f = Config.CROWD_FALLOFF.get();
        return f <= 0 ? 1 : (float) Math.max(0.25, 1 - f * Math.max(0, current(target).size() - 1));
    }

    /** How many of the eight directions around the target a soldier could stand in. Looked up once a second. */
    private static int spots(LivingEntity target) {
        long now = target.level().getGameTime();
        var r = ROOM.get(target);
        if (r != null && now - r.at < 20) return r.spots;
        int n = 0;
        double d = target.getBbWidth() / 2 + 0.8;
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4, x = target.getX() + Math.cos(a) * d, z = target.getZ() + Math.sin(a) * d;
            for (int up = 1; up >= -1; up--) {
                var box = new AABB(x - 0.3, target.getY() + up, z - 0.3, x + 0.3, target.getY() + up + 1.8, z + 0.3).deflate(0.01);
                if (!target.level().noCollision(null, box)) continue;
                var below = BlockPos.containing(x, target.getY() + up - 0.5, z);
                if (target.level().getBlockState(below).isCollisionShapeFullBlock(target.level(), below) || up == -1) { n++; break; }
            }
        }
        ROOM.put(target, new Room(now, n));
        return n;
    }
}
