// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.api.diplomacy;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Knows factions, teams or treaties that Bannerhost does not. Called often during fights, so it should only look things up.
 * Bannerhost remembers no answers for longer than a tick.
 */
public interface AllegianceProvider {
    /** Whether this provider ever has an opinion about such entities. Asked once for each type. */
    boolean speaksFor(EntityType<?> type);

    /** Null means no opinion. At least one of the two is of a type this provider speaks for. Need not be the same both ways. */
    @Nullable Relationship relationship(Entity from, Entity to);

    /**
     * Whose people such an entity belongs to, if a player's. It then stands on his side in everything, treaties and wars between players included, and
     * {@link #relationship} is only needed for what goes beyond that. Asked for types this provider speaks for, except players, Bannerhost's own soldiers, units on a
     * roster, and pets that say so themselves. Gives nobody the right to command it.
     *
     * @since 1.2
     */
    default @Nullable UUID serves(Entity entity) { return null; }

    /** A veto, for example inside a protected claim. There is no way to give a permission here. */
    default boolean forbidsHarm(Entity from, Entity to) { return false; }
}
