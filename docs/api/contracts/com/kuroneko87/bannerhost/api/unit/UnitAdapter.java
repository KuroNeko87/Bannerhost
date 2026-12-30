// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.api.unit;

import com.kuroneko87.bannerhost.api.order.MilitaryOrder;
import com.kuroneko87.bannerhost.api.order.OrderStatus;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.UUID;

/**
 * Lets Bannerhost command entities of another mod. The entity keeps its class, its AI, its inventory and its owner.
 * All methods are called on the server thread. One adapter object serves all entities of its type, so it holds no state of single units.
 *
 * @param <T> the entity class
 */
public interface UnitAdapter<T extends LivingEntity> {
    /** Whether this one is military at all. False for a worker that shares its class with soldiers. Asked when it is loaded and when it is taken in. */
    boolean eligible(T unit);

    /** The mod that owns the entity is the only authority on this. Null for nobody. */
    @Nullable UUID owner(T unit);

    /** @param lent whether the owner has given this player command of the unit's squad */
    default boolean mayCommand(T unit, UUID player, boolean lent) { return lent || player.equals(owner(unit)); }

    default Enlistment enlistment() { return Enlistment.BY_HAND; }

    /** The orders it understands. It is never offered another. */
    default Set<ResourceLocation> orders() { return Set.of(MilitaryOrder.FOLLOW, MilitaryOrder.GUARD, MilitaryOrder.ATTACK); }

    /**
     * A new order, already checked for rights, range and allegiance. An accepted order replaces the one before.
     * It is offered again when the unit is loaded, so do not save it.
     */
    OrderStatus offer(T unit, MilitaryOrder order);

    /** How it is going. Asked about once a second while the unit has an order. */
    OrderStatus check(T unit, MilitaryOrder order);

    /** From now on the unit lives as if there were no Bannerhost. Must not fail and must not leave it standing around. */
    void release(T unit, Release why);

    /** The entity was removed for good, and nobody called {@link com.kuroneko87.bannerhost.api.BannerhostApi#suspend} before. */
    default Fate fate(T unit, Entity.RemovalReason why) { return why == Entity.RemovalReason.KILLED ? Fate.PERMANENTLY_DEAD : Fate.FORGOTTEN; }
}
