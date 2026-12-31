// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.api;

import com.kuroneko87.bannerhost.api.diplomacy.Relationship;
import com.kuroneko87.bannerhost.api.order.MilitaryOrder;
import com.kuroneko87.bannerhost.api.order.OrderStatus;
import com.kuroneko87.bannerhost.api.unit.UnitView;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

/**
 * The way in from other mods.
 * <p>
 * <b>Threads:</b> everything here is for the server thread and throws {@link IllegalStateException} anywhere else, also on the client's own thread
 * in singleplayer. From another thread use {@code server.execute(...)}. The exceptions are {@link #get} and {@link #walker}, which may be called anywhere
 * once Bannerhost has been constructed.
 * <p>
 * <b>Repetition:</b> every method may be called again with the same values and then changes nothing more.
 * <p>
 * <b>Without a world:</b> nothing is found and nothing happens.
 */
@ApiStatus.Experimental
public interface BannerhostApi {
    /** Rises by one when a change breaks consumers. {@link #LEVEL} then begins at 1 again. */
    int GENERATION = 1;
    /** Rises by one when something is added. */
    int LEVEL = 2;

    static BannerhostApi get() { if (Holder.api == null) throw new IllegalStateException("Bannerhost has not been constructed yet"); return Holder.api; }

    /** The assignment of this entity, if it is the body that counts. */
    Optional<UnitView> unit(LivingEntity entity);
    /** Also when it is not loaded. */
    Optional<UnitView> unit(ResourceLocation adapter, UUID person);

    /**
     * The same as if this player had taken it in by hand, with the same checks. Whoever is on his roster already stays as he is, squad and order included.
     *
     * @return null if it is on the player's roster now, or the reason why not
     */
    @Nullable Component enlist(ServerPlayer owner, LivingEntity entity);

    /** Takes somebody off the roster, whoever owns him. His order is released. */
    void dismiss(ResourceLocation adapter, UUID person);

    /**
     * A hint that the mod knows something new about somebody: the owner, the body, another task, the whereabouts. Bannerhost looks at once instead
     * of within a second. It takes nothing on trust and asks the adapter.
     */
    void changed(ResourceLocation adapter, UUID person);

    /**
     * What the one is to the other, all providers heard. For units that choose their own targets, so that they spare whom their squad spares.
     * Somebody who acts for another, such as an arrow or a summoned creature, counts as that other.
     */
    Relationship relationship(Entity from, Entity to);
    /**
     * The player on whose side somebody stands: the player himself, whoever owns a soldier or pet, or whose roster a unit is on. Whoever acts for
     * another, such as an arrow, counts as that other. Empty for monsters, wild animals, and soldiers who fight for a faction. The player may be offline.
     *
     * @since 1.2
     */
    Optional<UUID> serves(Entity entity);
    /** Whether a blow of the one against the other is allowed. False for allies, and when somebody has a veto. */
    boolean mayHarm(Entity from, Entity to);

    /**
     * Ready-made walking for mobs with ordinary goals. It follows, keeps posts and takes places in the formation, and
     * leaves fighting to the mob. It puts goals into the mob, so only the mod that owns it should use this, or somebody that mod allows it.
     * It understands FOLLOW and GUARD, runs out by itself like {@link com.kuroneko87.bannerhost.api.order.CommandSeat}, and removes its goals again.
     *
     * @param hindrance why the unit cannot obey at this moment, or null if it can
     */
    <T extends PathfinderMob> Walker<T> walker(int goalPriority, double speed, Function<T, @Nullable Component> hindrance);
    interface Walker<T extends PathfinderMob> {
        OrderStatus offer(T unit, MilitaryOrder order);
        OrderStatus check(T unit, MilitaryOrder order);
        void release(T unit, MilitaryOrder order);
        void place(T unit, Vec3 at, Vec3 facing, boolean hold);
        void leave(T unit);
        /** The mod has another task for it. The next {@link #check} answers REVOKED. */
        void revoke(T unit);
    }

    /** Set by Bannerhost. Not for others. */
    @ApiStatus.Internal final class Holder {
        private Holder() {}
        @Nullable private static BannerhostApi api;
        public static void install(BannerhostApi it) { if (api != null) throw new IllegalStateException("Only Bannerhost itself provides its API"); api = it; }
    }
}
