// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.api;

import com.kuroneko87.bannerhost.api.order.MilitaryOrder;
import com.kuroneko87.bannerhost.api.order.OrderStatus;
import com.kuroneko87.bannerhost.api.unit.Refusal;
import com.kuroneko87.bannerhost.api.unit.Suspension;
import com.kuroneko87.bannerhost.api.unit.UnitTicket;
import com.kuroneko87.bannerhost.api.unit.UnitView;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

/** The way in from other mods. Server thread only. */
public interface BannerhostApi {
    /** Raised by one when something is added. A change that breaks consumers raises {@link #GENERATION}. */
    int LEVEL = 1, GENERATION = 1;

    static BannerhostApi get() { return Holder.api; }

    Optional<UnitView> unit(LivingEntity entity);
    /** Also when it is not loaded. */
    Optional<UnitView> unit(ResourceLocation adapter, UUID unitId);

    /** The same as if this player had taken it in by hand, with the same checks. @return null if it worked, or the reason */
    @Nullable Component enlist(ServerPlayer owner, LivingEntity entity);

    /** Something changed that Bannerhost would only notice later: the owner, the name, or whether it is eligible. */
    void changed(LivingEntity entity);

    /**
     * The person is about to lose its body and may get another later. Call this <b>before</b> writing it into an item or a
     * list, because the entity gets the ticket that has to be written there. All earlier tickets become worthless.
     * If the entity is still alive in the next tick, the matter was called off and the unit goes on as before.
     *
     * @return the ticket, or null if the entity is not on the roster. Then there is nothing to do
     */
    @Nullable UnitTicket suspend(LivingEntity entity, Suspension why);

    /** Whether somebody with this ticket would be accepted now, so that a contract is not used up in vain. Changes nothing. @return null for yes */
    @Nullable Refusal examine(ResourceLocation adapter, UnitTicket ticket);

    /** A suspended unit will never come back: its contract burned, or nobody can revive it any more. */
    void lost(ResourceLocation adapter, UUID unitId);

    /**
     * Ready-made walking for mobs with ordinary goals. It follows, keeps posts and takes places in the formation, and
     * leaves fighting to the mob. Delegate to it from an adapter, or do without it.
     *
     * @param hindrance why the unit cannot obey at this moment, or null if it can
     */
    <T extends PathfinderMob> Walker<T> walker(int goalPriority, double speed, Function<T, @Nullable Component> hindrance);
    interface Walker<T extends PathfinderMob> {
        OrderStatus offer(T unit, MilitaryOrder order);
        OrderStatus check(T unit, MilitaryOrder order);
        void place(T unit, Vec3 at, Vec3 facing, boolean hold);
        void leave(T unit);
        void release(T unit);
    }

    /** Set by Bannerhost. Not for others. */
    final class Holder { private Holder() {} static BannerhostApi api; }
}
