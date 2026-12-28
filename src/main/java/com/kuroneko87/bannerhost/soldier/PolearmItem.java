// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.soldier;

import com.kuroneko87.bannerhost.Bannerhost;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;

/** A long weapon whose reach is an ordinary attribute modifier, so it works for players and soldiers alike. */
public class PolearmItem extends SwordItem {
    public PolearmItem(Tier tier, int damage, float speed, double reach, Properties properties) {
        super(tier, properties.attributes(createAttributes(tier, damage, speed).withModifierAdded(Attributes.ENTITY_INTERACTION_RANGE,
                new AttributeModifier(Bannerhost.id("weapon_reach"), reach, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)));
    }
}
