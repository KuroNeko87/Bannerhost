// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.host;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import javax.annotation.Nullable;

import java.util.UUID;

/** FREE has no post. GUARD walks to its position and stays there, so "go to" is the same order with another place. */
public record Order(Kind kind, @Nullable UUID leader, @Nullable String dimension, @Nullable BlockPos pos) {
    public enum Kind { FREE, FOLLOW, GUARD }

    public static final Order FREE = new Order(Kind.FREE, null, null, null);
    public static Order follow(UUID player) { return new Order(Kind.FOLLOW, player, null, null); }
    public static Order guard(String dimension, BlockPos pos) { return new Order(Kind.GUARD, null, dimension, pos.immutable()); }

    public CompoundTag save() {
        var t = new CompoundTag();
        t.putString("Kind", kind.name());
        if (leader != null) t.putUUID("Leader", leader);
        if (dimension != null) t.putString("Dimension", dimension);
        if (pos != null) t.putLong("Pos", pos.asLong());
        return t;
    }

    public static Order load(CompoundTag t) {
        try {
            var k = Kind.valueOf(t.getString("Kind"));
            if (k == Kind.FOLLOW && t.hasUUID("Leader")) return follow(t.getUUID("Leader"));
            if (k == Kind.GUARD && t.contains("Pos")) return guard(t.getString("Dimension"), BlockPos.of(t.getLong("Pos")));
        } catch (IllegalArgumentException ignored) {}
        return FREE;
    }
}
