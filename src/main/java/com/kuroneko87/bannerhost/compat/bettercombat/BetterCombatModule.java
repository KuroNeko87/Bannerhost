// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.compat.bettercombat;

import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.bettercombat.logic.PlayerAttackHelper;
import com.kuroneko87.bannerhost.combat.Wielding;
import com.kuroneko87.bannerhost.combat.WeaponProfile;
import com.kuroneko87.bannerhost.combat.WeaponProfiles;
import com.kuroneko87.bannerhost.compat.CompatModule;
import net.bettercombat.BetterCombatMod;
import net.bettercombat.api.WeaponAttributes;
import net.bettercombat.logic.WeaponRegistry;
import net.minecraft.world.item.ItemStack;
import javax.annotation.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

/** Reads weapon definitions from Better Combat. It never calls its attack code, which only works for players. */
public final class BetterCombatModule implements CompatModule {
    @Override
    public Set<String> start() throws Exception {
        WeaponRegistry.class.getMethod("getAttributes", ItemStack.class);
        BetterCombatMod.getConfig().getUpswingMultiplier();
        WeaponProfiles.setSource(BetterCombatModule::profile);
        return Set.of("weapon_profiles");
    }

    /** As for a player: reach that the weapon states itself counts, otherwise what Better Combat gives it. */
    private static double reach(ItemStack stack, WeaponAttributes a) {
        double own = Wielding.modifiers(stack, EquipmentSlot.MAINHAND).get(Attributes.ENTITY_INTERACTION_RANGE).stream().filter(m -> m.operation() == AttributeModifier.Operation.ADD_VALUE).mapToDouble(AttributeModifier::amount).sum();
        return own != 0 ? HAND + own : PlayerAttackHelper.combineAttackRange(a, HAND);
    }
    private static final double HAND = 3;

    @Nullable
    private static WeaponProfile profile(ItemStack stack) {
        if (stack.isEmpty()) return null;
        WeaponAttributes a = WeaponRegistry.getAttributes(stack);
        if (a == null || a.attacks() == null || a.attacks().length == 0) return null;
        double windup = BetterCombatMod.getConfig().getUpswingMultiplier();
        var swings = Arrays.stream(a.attacks()).map(k -> new WeaponProfile.Swing(
                WeaponProfile.Shape.valueOf(k.hitbox().name()), k.angle(), k.damageMultiplier(), k.upswing() * windup, k.animation(),
                k.conditions() == null ? List.<String>of() : Arrays.stream(k.conditions()).filter(java.util.Objects::nonNull).map(Enum::name).toList())).toList();
        return new WeaponProfile("bettercombat", reach(stack, a), a.isTwoHanded(), a.category(), swings,
                BetterCombatMod.getConfig().allow_fast_attacks, BetterCombatMod.getConfig().attack_interval_cap);
    }
}
