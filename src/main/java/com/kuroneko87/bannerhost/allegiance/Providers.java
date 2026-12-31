// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.allegiance;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.api.diplomacy.AllegianceProvider;
import com.kuroneko87.bannerhost.api.diplomacy.Relationship;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

import javax.annotation.Nullable;
import java.util.*;
import java.util.function.Supplier;

/** Other mods' knowledge of friend and foe. The order in which they load changes nothing: the most peaceful answer counts, and one veto is enough. */
public final class Providers {
    private Providers() {}
    private static final int PATIENCE = 3, FORGIVEN = 1200;

    static final class Entry {
        final ResourceLocation id; final AllegianceProvider provider; private int faults; private long last; private boolean broken;
        Entry(ResourceLocation id, AllegianceProvider provider) { this.id = id; this.provider = provider; }
        <T> T ask(T otherwise, long now, Supplier<T> question) {
            if (broken) return null;
            try { return question.get(); }
            catch (RuntimeException | LinkageError | StackOverflowError e) {
                if (now - last > FORGIVEN) faults = 0;
                last = now;
                if (++faults == 1) Bannerhost.LOG.error("The allegiance provider {} failed", id, e);
                if (faults >= PATIENCE) { broken = true; Bannerhost.LOG.error("The allegiance provider {} is switched off until the next start: {}", id, e.toString()); }
                return otherwise;
            }
        }
        boolean broken() { return broken; }
    }
    private static final Map<ResourceLocation, Entry> ALL = new TreeMap<>(Comparator.comparing(ResourceLocation::toString));
    private static final Map<EntityType<?>, List<Entry>> SPEAK = new HashMap<>();

    public static void register(ResourceLocation id, AllegianceProvider p) {
        Objects.requireNonNull(id, "id"); Objects.requireNonNull(p, "provider");
        if (ALL.putIfAbsent(id, new Entry(id, p)) != null) throw new IllegalStateException("There is an allegiance provider " + id + " already");
    }
    /** With every start of a server everybody gets another chance. */
    public static void start() { SPEAK.clear(); for (var e : ALL.values()) { e.broken = false; e.faults = 0; } if (!ALL.isEmpty()) Bannerhost.LOG.info("Friend or foe is also decided by: {}", ALL.keySet()); }

    private static List<Entry> about(Entity e) { return SPEAK.computeIfAbsent(e.getType(), t -> ALL.values().stream().filter(x -> Boolean.TRUE.equals(x.ask(false, 0, () -> x.provider.speaksFor(t)))).toList()); }
    /** Empty in nearly every game, and then this costs nothing. */
    static List<Entry> about(@Nullable Entity a, @Nullable Entity b) {
        if (ALL.isEmpty() || a == null || b == null || a.level().isClientSide) return List.of();
        var x = about(a); var y = about(b);
        if (x.isEmpty() || x.equals(y)) return y; if (y.isEmpty()) return x;
        var both = new LinkedHashSet<>(x); both.addAll(y); return List.copyOf(both);
    }
    /** The first who knows, in the order of their names. */
    @Nullable static UUID owner(@Nullable Entity e) {
        if (ALL.isEmpty() || e == null || e.level().isClientSide) return null;
        for (var x : about(e)) { var id = x.<UUID>ask(null, e.level().getGameTime(), () -> x.provider.serves(e)); if (id != null) return id; }
        return null;
    }
    /** An error is no opinion. */
    @Nullable static Stance opinion(Entry e, Entity a, Entity b) { var r = e.ask(null, a.level().getGameTime(), () -> e.provider.relationship(a, b)); return r == null ? null : plain(r); }
    /** An error forbids: better one blow too few. */
    static boolean forbids(Entry e, Entity a, Entity b) { return Boolean.TRUE.equals(e.ask(true, a.level().getGameTime(), () -> e.provider.forbidsHarm(a, b))); }

    static Stance plain(Relationship r) { return switch (r) { case ALLY -> Stance.ALLY; case NEUTRAL -> Stance.NEUTRAL; case ENEMY -> Stance.ENEMY; }; }
    public static Relationship outside(Stance s) { return switch (s) { case ALLY -> Relationship.ALLY; case NEUTRAL -> Relationship.NEUTRAL; case ENEMY -> Relationship.ENEMY; }; }
}
