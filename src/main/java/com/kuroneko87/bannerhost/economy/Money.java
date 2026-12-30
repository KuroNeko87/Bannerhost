// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.economy;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import javax.annotation.Nullable;

import java.util.Map;

/** A currency mod whose players have money that is no item. Its coins count as well, by their value. */
public interface Money {
    long of(Player p);
    void set(Player p, long amount);
    Map<ResourceLocation, Integer> coins();
    Component describe(long amount);

    /** The one that is installed, or null. */
    final class Mod { private Mod() {} @Nullable static Money installed; public static void use(@Nullable Money m) { installed = m; } }
    @Nullable static Money installed() { return Mod.installed; }
}
