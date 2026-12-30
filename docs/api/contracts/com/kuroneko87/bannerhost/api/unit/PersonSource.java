// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.api.unit;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Optional. For mods in which a person outlives its entity: packed into an item, revived, transformed. The mod is the only
 * authority on who somebody is and which body counts. Bannerhost remembers the person's UUID and asks. It writes nothing
 * into the entity and never decides between two bodies by itself.
 * <p>
 * Without this part the UUID of the entity is the person, and the death of the entity is the death of the person.
 */
public interface PersonSource<T extends LivingEntity> {
    /** Null for somebody without an identity. He cannot be taken in. */
    @Nullable UUID personOf(T unit);

    /** The loaded body in which this person lives now, in any dimension, or null. If there are two, the one that counts. Must not load a chunk. */
    @Nullable T bodyOf(MinecraftServer server, UUID person);

    /**
     * What became of somebody who has no loaded body. Asked when a body leaves the world and when the owner looks at the army.
     * A mod that cannot tell leaves this out. Then the place in the squad is kept, and the player reads "not here".
     *
     * @return UNLOADED, PACKED, AWAITING_REVIVAL, TEMPORARILY_UNAVAILABLE or PERMANENTLY_DEAD
     */
    default UnitState whereabouts(MinecraftServer server, UUID person) { return UnitState.TEMPORARILY_UNAVAILABLE; }
}
