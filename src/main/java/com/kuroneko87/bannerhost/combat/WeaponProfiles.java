// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.combat;

import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.ai.attributes.Attributes;
import javax.annotation.Nullable;

import java.util.List;

/** Finds the profile for a weapon. An optional module may replace the source; the native one always works. */
public final class WeaponProfiles {
    private WeaponProfiles() {}
    /** Counts only where no weapon mod knows better. */
    public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> TWO_HANDED = net.minecraft.tags.ItemTags.create(com.kuroneko87.bannerhost.Bannerhost.id("two_handed"));

    public interface Source { @Nullable WeaponProfile find(ItemStack stack); }

    @Nullable private static Source source;
    private static final List<WeaponProfile.Swing> NATIVE =
            List.of(new WeaponProfile.Swing(WeaponProfile.Shape.FORWARD_BOX, 0, 1, 0.3, null, List.of()));

    public static void setSource(@Nullable Source s) { source = s; }

    public static WeaponProfile of(ItemStack stack, Soldier soldier) {
        if (source != null) {
            var p = source.find(stack);
            if (p != null) return p;
        }
        return new WeaponProfile("native", soldier.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE), stack.is(TWO_HANDED), null, NATIVE, false, 5);
    }
}
