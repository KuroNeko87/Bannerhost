// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.combat;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

/** What an item adds to its bearer, including its enchantments. */
public final class Wielding {
    private Wielding() {}

    public static Multimap<Holder<Attribute>, AttributeModifier> modifiers(ItemStack s, EquipmentSlot slot) {
        var out = HashMultimap.<Holder<Attribute>, AttributeModifier>create();
        if (!s.isEmpty()) s.forEachModifier(slot, out::put);
        return out;
    }
    public static boolean isWeapon(ItemStack s) { return modifiers(s, EquipmentSlot.MAINHAND).containsKey(Attributes.ATTACK_DAMAGE); }
}
