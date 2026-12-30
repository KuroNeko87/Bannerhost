// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.compat;

import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Further places for equipment, from a mod like Curios. The mod keeps, saves and applies what is in them. */
public interface Trinkets {
    int MOST = 9;
    /** One name for each place, in order. */
    List<String> places(Soldier s);
    ItemStack get(Soldier s, int place);
    void set(Soldier s, int place, ItemStack stack);
    boolean fits(Soldier s, int place, ItemStack stack);
}
