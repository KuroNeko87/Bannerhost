// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.api.unit;

import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Optional. For mods in which the same person can get a new entity: packed into an item, revived, transformed.
 * Without this part the entity's own id is the identity, and the death of the entity is the death of the unit.
 */
public interface PersistentIdentity<T extends LivingEntity> {
    /** Null if it never had one. */
    @Nullable UnitTicket read(T unit);

    /** Keep this one from now on, in place of any earlier one. Null means forget it. */
    void write(T unit, @Nullable UnitTicket ticket);

    /**
     * This entity claims to be somebody it may not be. It stays in the world and stays the mod's, but is not under command.
     * The mod may leave it at that, tell the owner, or forget the ticket and so make it a new person.
     */
    default void refused(T unit, Refusal why) {}
}
