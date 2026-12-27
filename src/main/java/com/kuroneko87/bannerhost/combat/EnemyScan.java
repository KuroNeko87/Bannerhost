// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.combat;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.*;

/** Neighbours share one search. A search covers a 16 block cube and its surroundings and is reused for half a second. */
public final class EnemyScan {
    private EnemyScan() {}
    private record Cell(Level level, int x, int y, int z) {}
    private record Found(long at, List<LivingEntity> all) {}
    private static final Map<Cell, Found> CELLS = new HashMap<>();
    private static long swept;

    public static void clear() { CELLS.clear(); }

    public static List<LivingEntity> around(LivingEntity who, double range) {
        var level = who.level();
        long now = level.getGameTime();
        if (now - swept > 200 || now < swept) { swept = now; CELLS.values().removeIf(f -> now - f.at > 20 || f.at > now); }
        var c = new Cell(level, who.getBlockX() >> 4, who.getBlockY() >> 4, who.getBlockZ() >> 4);
        var f = CELLS.get(c);
        if (f == null || now - f.at >= 10 || now < f.at) {
            var box = new AABB(c.x << 4, c.y << 4, c.z << 4, (c.x << 4) + 16, (c.y << 4) + 16, (c.z << 4) + 16).inflate(range, range / 2, range);
            CELLS.put(c, f = new Found(now, level.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive)));
        }
        return f.all;
    }
}
