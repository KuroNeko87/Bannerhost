// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.military;

import com.kuroneko87.bannerhost.economy.Cost;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.List;

/** One kind of person who looks for service: class, what he brings, how long he has served, and what he costs with it. */
public record Recruitment(int schema, ResourceLocation type, List<Cost> costs, List<ResourceLocation> equipment, int service, List<ResourceLocation> basicEquipment) {
    public static final Codec<Recruitment> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, 1).fieldOf("schema").forGetter(Recruitment::schema),
            ResourceLocation.CODEC.fieldOf("class").forGetter(Recruitment::type),
            StrictField.of(Cost.CODEC.listOf(), "costs", List.of()).forGetter(Recruitment::costs),
            StrictField.of(ResourceLocation.CODEC.listOf(), "equipment", List.of()).forGetter(Recruitment::equipment),
            StrictField.of(Codec.intRange(0, 1_000_000), "service", 0).forGetter(Recruitment::service),
            StrictField.of(ResourceLocation.CODEC.listOf(), "basic_equipment", List.of()).forGetter(Recruitment::basicEquipment)).apply(i, Recruitment::new));

    /** What he brings under the settings of this world. A file without "basic_equipment" means the same either way. */
    public List<ResourceLocation> brings() { return com.kuroneko87.bannerhost.Config.SELL_EQUIPMENT.get() || basicEquipment.isEmpty() ? equipment : basicEquipment; }

    /** Not offered at all without the mods that the class or the equipment needs. */
    public boolean available() { return ClassRegistry.available(type) && brings().stream().allMatch(BuiltInRegistries.ITEM::containsKey); }
    public List<ItemStack> stacks() { return brings().stream().map(id -> new ItemStack(BuiltInRegistries.ITEM.get(id))).toList(); }
}
