// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.host;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** Neighbouring places, so that a group does not fight over one block. */
public final class Places {
    private Places() {}
    public static BlockPos around(Level level, BlockPos to, int i) {
        int ring = (int) Math.ceil((Math.sqrt(i + 1) - 1) / 2);
        if (ring == 0) return to;
        int side = ring * 2, k = i - (side - 1) * (side - 1), leg = k / side, step = k % side - ring + 1;
        var at = switch (leg) { case 0 -> to.offset(ring, 0, step); case 1 -> to.offset(-step, 0, ring); case 2 -> to.offset(-ring, 0, -step); default -> to.offset(step, 0, -ring); };
        for (int y = 2; y >= -3; y--) { var b = at.above(y); if (level.getBlockState(b).getCollisionShape(level, b).isEmpty() && !level.getBlockState(b.below()).getCollisionShape(level, b.below()).isEmpty()) return b; }
        return at;
    }
}
