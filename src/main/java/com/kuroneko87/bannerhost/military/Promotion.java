// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.military;

import com.kuroneko87.bannerhost.economy.Cost;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/** A branch from one class to another. Its own file, so a pack can add branches to classes it did not make. */
public record Promotion(int schema, ResourceLocation from, ResourceLocation to, int experience, List<Cost> costs) {
    public static final Codec<Promotion> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, 1).fieldOf("schema").forGetter(Promotion::schema),
            ResourceLocation.CODEC.fieldOf("from").forGetter(Promotion::from),
            ResourceLocation.CODEC.fieldOf("to").forGetter(Promotion::to),
            StrictField.of(Codec.intRange(0, 1_000_000), "experience", 100).forGetter(Promotion::experience),
            StrictField.of(Cost.CODEC.listOf(), "costs", List.of()).forGetter(Promotion::costs)).apply(i, Promotion::new));
}
