// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.api.unit;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

/** Optional. What the player reads about a unit on the army screen, and the way to the mod's own screen for it. */
public interface UnitScreen<T extends LivingEntity> {
    /** Short lines, at most {@link #LINES}, such as a level or wages. Asked once a second for each player who has the army screen open. */
    default List<Component> lines(T unit) { return List.of(); }
    int LINES = 3;

    /** Whether this player gets a button that opens the mod's own screen. Asked again before {@link #open}. */
    default boolean opensFor(T unit, ServerPlayer player) { return false; }

    /** The button was pressed. The unit is at most 48 blocks away. The mod checks its own rights once more. */
    default void open(T unit, ServerPlayer player) {}
}
