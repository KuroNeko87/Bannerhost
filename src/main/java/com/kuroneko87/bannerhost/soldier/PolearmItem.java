// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.soldier;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraftforge.common.ForgeMod;

import java.util.UUID;

/** A long weapon whose reach is an ordinary attribute modifier, so it works for players and soldiers alike. */
public class PolearmItem extends SwordItem {
    private static final UUID REACH = UUID.fromString("0f3f0c1a-5b1c-4d1e-9f0e-5b7a7d1c2e11");
    private final double reach;

    public PolearmItem(Tier tier, int damage, float speed, double reach, Properties properties) {
        super(tier, damage, speed, properties);
        this.reach = reach;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        var base = super.getAttributeModifiers(slot, stack);
        if (slot != EquipmentSlot.MAINHAND) return base;
        return ImmutableMultimap.<Attribute, AttributeModifier>builder().putAll(base)
                .put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(REACH, "Weapon reach", reach, AttributeModifier.Operation.ADDITION))
                .build();
    }
}
