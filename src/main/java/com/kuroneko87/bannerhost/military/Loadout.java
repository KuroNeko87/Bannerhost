// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.military;

import com.kuroneko87.bannerhost.economy.Cost;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

/** Equipment sold as a set to soldiers of certain classes. This is the only way Bannerhost creates equipment, and it is always paid. */
public record Loadout(int schema, List<ResourceLocation> classes, List<ResourceLocation> items, List<Cost> costs) {
    public static final Codec<Loadout> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, 1).fieldOf("schema").forGetter(Loadout::schema),
            ResourceLocation.CODEC.listOf().fieldOf("classes").forGetter(Loadout::classes),
            ResourceLocation.CODEC.listOf().fieldOf("items").forGetter(Loadout::items),
            Cost.CODEC.listOf().fieldOf("costs").forGetter(Loadout::costs)).apply(i, Loadout::new));

    /** A set with an item from an absent mod is not offered at all, rather than sold incomplete. */
    public boolean available() { return !costs.isEmpty() && items.stream().allMatch(ForgeRegistries.ITEMS::containsKey); }
    public List<ItemStack> stacks() { return items.stream().map(id -> new ItemStack(ForgeRegistries.ITEMS.getValue(id))).toList(); }
}
