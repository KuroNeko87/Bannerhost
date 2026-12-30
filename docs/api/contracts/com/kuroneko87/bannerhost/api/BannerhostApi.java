// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.api;

import com.kuroneko87.bannerhost.api.order.MilitaryOrder;
import com.kuroneko87.bannerhost.api.order.OrderStatus;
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
    Optional<UnitView> unit(ResourceLocation adapter, UUID person);

    /** The same as if this player had taken it in by hand, with the same checks. @return null if it worked, or the reason */
    @Nullable Component enlist(ServerPlayer owner, LivingEntity entity);

    /** A hint that the mod knows something new about somebody: the owner, the body, the whereabouts. Only saves the wait for the next look. */
    void changed(ResourceLocation adapter, UUID person);

    /**
     * Ready-made walking for mobs with ordinary goals. It follows, keeps posts and takes places in the formation, and
     * leaves fighting to the mob. It puts goals into the mob, so only the mod that owns it should use this, or somebody that mod allows it.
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
