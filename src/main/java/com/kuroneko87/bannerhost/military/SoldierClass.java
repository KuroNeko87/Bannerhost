// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.military;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/** A military class as read from data. Attributes are bonuses on top of real equipment, not fixed statistics. */
public record SoldierClass(int schema, List<String> requiredMods, List<String> requiredCapabilities, Optional<ResourceLocation> fallback,
                           Map<ResourceLocation, Double> attributes, List<SpellUse> spells, String castCost) {
    public static final Codec<SoldierClass> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, 1).fieldOf("schema").forGetter(SoldierClass::schema),
            StrictField.of(Codec.STRING.listOf(), "required_mods", List.of()).forGetter(SoldierClass::requiredMods),
            StrictField.of(Codec.STRING.listOf(), "required_capabilities", List.of()).forGetter(SoldierClass::requiredCapabilities),
            StrictField.of(ResourceLocation.CODEC.xmap(Optional::of, Optional::get), "fallback", Optional.<ResourceLocation>empty()).forGetter(SoldierClass::fallback),
            StrictField.of(Codec.unboundedMap(ResourceLocation.CODEC, Codec.DOUBLE), "attributes", Map.of()).forGetter(SoldierClass::attributes),
            StrictField.of(SpellUse.CODEC.listOf(), "spells", List.of()).forGetter(SoldierClass::spells),
            StrictField.of(StrictField.oneOf("free", "soldier", "squad"), "cast_cost", "free").forGetter(SoldierClass::castCost)
    ).apply(i, SoldierClass::new));

    public record SpellUse(ResourceLocation id, String use, float allyHealthBelow, int minWounded, float priority) {
        public static final Codec<SpellUse> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("id").forGetter(SpellUse::id),
                StrictField.oneOf("attack", "heal").fieldOf("use").forGetter(SpellUse::use),
                StrictField.of(Codec.floatRange(0, 1), "ally_health_below", 0.75F).forGetter(SpellUse::allyHealthBelow),
                StrictField.of(Codec.intRange(1, 64), "min_wounded", 1).forGetter(SpellUse::minWounded),
                StrictField.of(Codec.FLOAT, "priority", 5F).forGetter(SpellUse::priority)
        ).apply(i, SpellUse::new));
    }
}
