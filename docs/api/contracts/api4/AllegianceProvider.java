// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.api.diplomacy;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * Knows factions, teams or treaties that Bannerhost does not. Called often during fights, so it should only look things up.
 * Bannerhost remembers no answers for longer than a tick.
 */
public interface AllegianceProvider {
    /** Whether this provider ever has an opinion about such entities. Asked once for each type. */
    boolean speaksFor(EntityType<?> type);

    /** Null means no opinion. At least one of the two is of a type this provider speaks for. Need not be the same both ways. */
    @Nullable Relationship relationship(Entity from, Entity to);

    /** A veto, for example inside a protected claim. There is no way to give a permission here. */
    default boolean forbidsHarm(Entity from, Entity to) { return false; }
}
