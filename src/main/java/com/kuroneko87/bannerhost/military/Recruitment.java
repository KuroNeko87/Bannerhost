// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.military;

import com.kuroneko87.bannerhost.economy.Cost;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/** Who a banner calls and for what price. A recruit brings no equipment. */
public record Recruitment(int schema, ResourceLocation type, List<Cost> costs) {
    public static final Codec<Recruitment> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, 1).fieldOf("schema").forGetter(Recruitment::schema),
            ResourceLocation.CODEC.fieldOf("class").forGetter(Recruitment::type),
            StrictField.of(Cost.CODEC.listOf(), "costs", List.of()).forGetter(Recruitment::costs)).apply(i, Recruitment::new));
}
