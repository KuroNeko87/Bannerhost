// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.foreign;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.Config;
import com.kuroneko87.bannerhost.api.RegisterUnitsEvent;
import com.kuroneko87.bannerhost.api.formation.FormationMember;
import com.kuroneko87.bannerhost.api.unit.*;
import com.kuroneko87.bannerhost.military.UnitProfile;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.fml.ModLoader;

import javax.annotation.Nullable;
import java.util.*;
import java.util.function.Supplier;

/** What other mods have registered. The same for every world. */
public final class Adapters {
    private Adapters() {}

    /** After this many errors in a row, with less than a minute between them, an adapter is off until the next start of the server. */
    static final int PATIENCE = 3, FORGIVEN = 1200;

    public static final class Adapter<T extends LivingEntity> implements RegisterUnitsEvent.Registration<T> {
        public final ResourceLocation id; public final EntityType<T> type; public final UnitAdapter<T> unit;
        @Nullable PersonSource<T> person; @Nullable FormationMember<T> formation; @Nullable Combatant<T> combat; @Nullable UnitScreen<T> screen; @Nullable MoraleMember<T> morale;
        private int faults, errors; private long lastFault; private boolean broken;

        Adapter(ResourceLocation id, EntityType<T> type, UnitAdapter<T> unit) { this.id = id; this.type = type; this.unit = unit; }
        @Override public Adapter<T> person(PersonSource<T> p) { person = p; return this; }
        @Override public Adapter<T> formation(FormationMember<T> p) { formation = p; return this; }
        @Override public Adapter<T> combat(Combatant<T> p) { combat = p; return this; }

        @Override public Adapter<T> screen(UnitScreen<T> p) { screen = p; return this; }
        @Override public Adapter<T> morale(MoraleMember<T> p) { morale = p; return this; }

        public boolean broken() { return broken; }
        void reset() { faults = 0; lastFault = 0; broken = false; }

        /** A mistake in somebody else's code must not cost the server its life. */
        <R> R ask(R otherwise, long now, Supplier<R> question) {
            try { return question.get(); }
            catch (RuntimeException | LinkageError | StackOverflowError e) {
                if (now - lastFault > FORGIVEN) faults = 0;
                lastFault = now; errors++;
                if (++faults == 1) Bannerhost.LOG.error("The unit adapter {} failed", id, e);
                else if (faults < PATIENCE) Bannerhost.LOG.error("The unit adapter {} failed again: {}", id, e.toString());
                else if (!broken) { broken = true; Bannerhost.LOG.error("The unit adapter {} is switched off until the next start. Its units keep their places in their squads. Last error: {}", id, e.toString()); }
                return otherwise;
            }
        }
        /** All there have been, to see whether one question went wrong. */
        int errors() { return errors; }
        /** For giving back after an error, when another error changes nothing any more. */
        void quietly(Runnable r) { try { r.run(); } catch (RuntimeException | LinkageError | StackOverflowError e) { Bannerhost.LOG.debug("The unit adapter {} failed while giving back", id, e); } }
        Set<ResourceLocation> parts() {
            var s = new LinkedHashSet<ResourceLocation>();
            if (person != null) s.add(UnitAbilities.PERSON); if (formation != null) s.add(UnitAbilities.FORMATION); if (combat != null) s.add(UnitAbilities.COMBAT_REPORT); if (screen != null) s.add(UnitAbilities.SCREEN); if (morale != null) s.add(UnitAbilities.MORALE);
            return s;
        }
    }

    private static final Map<ResourceLocation, Adapter<?>> ALL = new TreeMap<>(Comparator.comparing(ResourceLocation::toString));

    /** During common setup. */
    public static void collect() {
        ModLoader.postEvent(new RegisterUnitsEvent(new RegisterUnitsEvent.Receiver() {
            @Override public <T extends LivingEntity> RegisterUnitsEvent.Registration<T> unit(ResourceLocation id, EntityType<T> type, UnitAdapter<T> adapter) { return register(id, type, adapter); }
            @Override public void allegiance(ResourceLocation id, com.kuroneko87.bannerhost.api.diplomacy.AllegianceProvider provider) { com.kuroneko87.bannerhost.allegiance.Providers.register(id, provider); }
        }));
        if (!ALL.isEmpty()) Bannerhost.LOG.info("Units of other mods: {}", ALL.keySet());
    }
    static <T extends LivingEntity> Adapter<T> register(ResourceLocation id, EntityType<T> type, UnitAdapter<T> adapter) {
        Objects.requireNonNull(id, "id"); Objects.requireNonNull(type, "type"); Objects.requireNonNull(adapter, "adapter");
        if (id.getNamespace().equals(Bannerhost.ID)) throw new IllegalStateException("The namespace " + Bannerhost.ID + " is for Bannerhost's own soldiers: " + id);
        if (type == Bannerhost.SOLDIER.get()) throw new IllegalStateException(id + " cannot take over Bannerhost's soldiers");
        var a = new Adapter<>(id, type, adapter);
        if (ALL.putIfAbsent(id, a) != null) throw new IllegalStateException("There is a unit adapter " + id + " already");
        return a;
    }
    public static Collection<Adapter<?>> all() { return Collections.unmodifiableCollection(ALL.values()); }

    /** Those in use now, by entity type. The order does not depend on which mod loads first. */
    static Map<EntityType<?>, Adapter<?>> inUse() {
        var out = new HashMap<EntityType<?>, Adapter<?>>(); var off = Config.ADAPTERS_OFF.get();
        for (var a : ALL.values()) if (!off.contains(a.id.toString()) && UnitProfile.of(a.id).stream().allMatch(UnitProfile::enabled)) out.putIfAbsent(a.type, a);
        out.values().removeIf(Adapter::broken); // it still has its type: nobody else takes over because of an error
        return out;
    }
}
