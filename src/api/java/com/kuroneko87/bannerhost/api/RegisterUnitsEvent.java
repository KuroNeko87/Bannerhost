// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.api;

import com.kuroneko87.bannerhost.api.formation.FormationMember;
import com.kuroneko87.bannerhost.api.unit.Combatant;
import com.kuroneko87.bannerhost.api.unit.PersonSource;
import com.kuroneko87.bannerhost.api.unit.UnitAdapter;
import com.kuroneko87.bannerhost.api.unit.MoraleMember;
import com.kuroneko87.bannerhost.api.unit.UnitScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.Event;
import com.kuroneko87.bannerhost.api.diplomacy.AllegianceProvider;
import net.neoforged.fml.event.IModBusEvent;
import org.jetbrains.annotations.ApiStatus;

/** Fired once on the mod event bus during common setup, on the main thread, after all registries are complete. */
public final class RegisterUnitsEvent extends Event implements IModBusEvent {
    private final Receiver to;
    /** For Bannerhost only. */
    @ApiStatus.Internal public RegisterUnitsEvent(Receiver to) { this.to = to; }

    /**
     * @param id names the adapter in settings, in saved worlds and in the log. It must never change
     * @throws IllegalStateException if the id is taken. Two adapters may want the same type: then the one with the smaller id is used, unless the
     *                               settings switch it off
     */
    public <T extends LivingEntity> Registration<T> unit(ResourceLocation id, EntityType<T> type, UnitAdapter<T> adapter) { return to.unit(id, type, adapter); }

    /** Knowledge of friend and foe, also from mods without any units. All providers are asked, and the most peaceful answer counts. The id must be free. */
    public void allegiance(ResourceLocation id, AllegianceProvider provider) { to.allegiance(id, provider); }

    /** What a unit can do beyond taking orders. Leave out what it cannot. */
    public interface Registration<T extends LivingEntity> {
        Registration<T> person(PersonSource<T> part);
        Registration<T> formation(FormationMember<T> part);
        Registration<T> combat(Combatant<T> part);
        Registration<T> screen(UnitScreen<T> part);
        Registration<T> morale(MoraleMember<T> part);
    }

    @ApiStatus.Internal public interface Receiver { <T extends LivingEntity> Registration<T> unit(ResourceLocation id, EntityType<T> type, UnitAdapter<T> adapter); void allegiance(ResourceLocation id, AllegianceProvider provider); }
}
