// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.military;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import javax.annotation.Nullable;

import java.util.*;

/**
 * What long service makes of a soldier, whatever his class. Steadiness, not strength: morale is added to his mood,
 * discipline is the share of every loss of morale he shrugs off, cohesion keeps him in the ranks, proficiency is how
 * much quicker and surer he fights. All but morale are shares between 0 and 1.
 */
public record Rank(int schema, int service, float morale, float discipline, float cohesion, float proficiency) {
    public static final Rank NONE = new Rank(1, 0, 0, 0, 0, 0);
    public static final Codec<Rank> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, 1).fieldOf("schema").forGetter(Rank::schema),
            Codec.intRange(1, 1_000_000).fieldOf("service").forGetter(Rank::service),
            StrictField.of(Codec.floatRange(-100, 100), "morale", 0F).forGetter(Rank::morale),
            StrictField.of(Codec.floatRange(0, 0.95F), "discipline", 0F).forGetter(Rank::discipline),
            StrictField.of(Codec.floatRange(0, 2), "cohesion", 0F).forGetter(Rank::cohesion),
            StrictField.of(Codec.floatRange(0, 0.75F), "proficiency", 0F).forGetter(Rank::proficiency)).apply(i, Rank::new));

    /** The highest rank that this much service has earned, or null for an ordinary soldier. */
    @Nullable public static ResourceLocation idFor(int service) {
        ResourceLocation best = null; int most = 0;
        for (var e : JsonRegistry.RANKS.values().entrySet()) if (service >= e.getValue().service && e.getValue().service > most) { best = e.getKey(); most = e.getValue().service; }
        return best;
    }
    public static Rank of(int service) { var id = idFor(service); return id == null ? NONE : JsonRegistry.RANKS.values().get(id); }

    /** "Marksman", "Veteran Marksman", "Elite Marksman". */
    public static Component title(ResourceLocation type, int service) {
        var id = idFor(service); var name = SoldierClass.name(type);
        return id == null ? name : Component.translatableWithFallback("rank." + id.getNamespace() + "." + id.getPath().replace('/', '.'), id.getPath().replace('_', ' ') + " %s", name);
    }

    /** Service of a soldier from before 0.6: what he must have learned to become what he is. Militia was the first class then. */
    public static int past(ResourceLocation type, int experience) {
        var cost = new HashMap<ResourceLocation, Integer>(); cost.put(ClassRegistry.DEFAULT, 0);
        for (int round = 0; round < 16; round++) for (var p : JsonRegistry.PROMOTIONS.values().values()) {
            var c = cost.get(p.from());
            if (c != null && c + p.experience() < cost.getOrDefault(p.to(), Integer.MAX_VALUE)) cost.put(p.to(), c + p.experience());
        }
        return experience + cost.getOrDefault(type, Math.max(0, Math.min(5, ClassRegistry.get(type).tier() - 2)) * 100);
    }
}
