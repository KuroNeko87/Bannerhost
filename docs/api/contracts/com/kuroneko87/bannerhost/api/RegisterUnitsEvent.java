// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.api;

import com.kuroneko87.bannerhost.api.diplomacy.AllegianceProvider;
import com.kuroneko87.bannerhost.api.formation.FormationMember;
import com.kuroneko87.bannerhost.api.unit.Combatant;
import com.kuroneko87.bannerhost.api.unit.PersistentIdentity;
import com.kuroneko87.bannerhost.api.unit.UnitAdapter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

/** Fired once on the mod event bus after registration, on the main thread. */
public abstract class RegisterUnitsEvent extends Event implements IModBusEvent {
    /**
     * @param id names the adapter in settings, in saved worlds and in diagnostics. It must never change
     * @throws IllegalStateException if the id is taken. If two adapters want the same type, the settings decide, otherwise the smaller id
     */
    public abstract <T extends LivingEntity> Registration<T> unit(ResourceLocation id, EntityType<T> type, UnitAdapter<? super T> adapter);

    public abstract void allegiance(ResourceLocation id, AllegianceProvider provider);

    /** What a unit can do beyond taking orders. Leave out what it cannot. */
    public interface Registration<T extends LivingEntity> {
        Registration<T> identity(PersistentIdentity<? super T> part);
        Registration<T> formation(FormationMember<? super T> part);
        Registration<T> combat(Combatant<? super T> part);
    }
}
