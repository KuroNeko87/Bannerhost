// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.compat.bettercombat;

import com.kuroneko87.bannerhost.combat.WeaponProfile;
import com.kuroneko87.bannerhost.combat.WeaponProfiles;
import com.kuroneko87.bannerhost.compat.CompatModule;
import net.bettercombat.BetterCombat;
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
        BetterCombat.config.getUpswingMultiplier();
        WeaponProfiles.setSource(BetterCombatModule::profile);
        return Set.of("weapon_profiles");
    }

    @Nullable
    private static WeaponProfile profile(ItemStack stack) {
        if (stack.isEmpty()) return null;
        WeaponAttributes a = WeaponRegistry.getAttributes(stack);
        if (a == null || a.attacks() == null || a.attacks().length == 0) return null;
        double windup = BetterCombat.config.getUpswingMultiplier();
        var swings = Arrays.stream(a.attacks()).map(k -> new WeaponProfile.Swing(
                WeaponProfile.Shape.valueOf(k.hitbox().name()), k.angle(), k.damageMultiplier(), k.upswing() * windup, k.animation(),
                k.conditions() == null ? List.<String>of() : Arrays.stream(k.conditions()).filter(java.util.Objects::nonNull).map(Enum::name).toList())).toList();
        return new WeaponProfile("bettercombat", a.attackRange(), a.isTwoHanded(), a.category(), swings,
                BetterCombat.config.allow_fast_attacks, BetterCombat.config.attack_interval_cap);
    }
}
