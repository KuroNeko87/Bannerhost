// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.api.unit;

import com.kuroneko87.bannerhost.api.order.MilitaryOrder;
import com.kuroneko87.bannerhost.api.order.OrderStatus;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.UUID;

/**
 * Lets Bannerhost command entities of another mod. The entity keeps its class, its AI, its inventory, its owner and its life.
 * An adapter speaks to its mod through that mod's own interface. It is written by that mod, or by a separate mod that knows both.
 * <p>
 * All methods are called on the server thread. One adapter object serves all entities of its type, so it holds no state of single units.
 *
 * @param <T> the entity class
 */
public interface UnitAdapter<T extends LivingEntity> {
    /** Whether this one is military at present. False for a worker that shares its class with soldiers. While false, it is left alone but keeps its place. */
    boolean eligible(T unit);

    /** The mod is the only authority on this. Null for nobody. */
    @Nullable UUID owner(T unit);

    /**
     * Whether the mod lets this player give orders now. Asked at every order, and never remembered. Bannerhost's own rules are asked as well,
     * and both have to agree: lending a squad gives nobody a right that the mod refuses.
     *
     * @param lent whether the owner has lent this player the squad. A mod that knows no such thing ignores it
     */
    default boolean mayCommand(T unit, ServerPlayer player, boolean lent) { return player.getUUID().equals(owner(unit)); }

    default Enlistment enlistment() { return Enlistment.BY_HAND; }

    /** The orders this one understands now. It is never offered another. May differ from unit to unit, a medic need not attack. */
    default Set<ResourceLocation> orders(T unit) { return Set.of(MilitaryOrder.FOLLOW, MilitaryOrder.GUARD, MilitaryOrder.ATTACK); }

    /**
     * Bannerhost asks for command and says what for. Rights, range and allegiance have been checked. With ACTIVE or SUSPENDED the mod hands
     * command over until {@link #release} or until it takes it back. With REJECTED nothing changes.
     * Do not save the order. It is offered again when the unit is loaded.
     */
    OrderStatus offer(T unit, MilitaryOrder order);

    /**
     * How it is going. Asked about once a second while Bannerhost holds command. This is also where the mod takes command back: it answers
     * REVOKED if the unit has got another task in the meantime, or if it does not know this order any more.
     */
    OrderStatus check(T unit, MilitaryOrder order);

    /** Bannerhost gives command back. From now on the unit lives as if there were no Bannerhost. Must not leave it standing around. */
    void release(T unit, Release why);
}
