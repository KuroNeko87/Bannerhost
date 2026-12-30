// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.compat.numismatic;

import com.kuroneko87.bannerhost.compat.CompatModule;
import com.kuroneko87.bannerhost.economy.Money;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import tallestred.numismaticoverhaul.cap.CurrencyHolder;

import java.util.Map;
import java.util.Set;

/** Pays from the purse of Numismatic Overhaul. The purse is saved with the player, like the inventory, so a crash treats both alike. */
public final class NumismaticModule implements CompatModule, Money {
    private static final Map<ResourceLocation, Integer> COINS = Map.of(id("bronze_coin"), 1, id("silver_coin"), 100, id("gold_coin"), 10_000);
    private static ResourceLocation id(String s) { return ResourceLocation.fromNamespaceAndPath("numismaticoverhaul", s); }

    @Override
    public Set<String> start() throws Exception {
        CurrencyHolder.class.getMethod("getValue", Player.class);
        CurrencyHolder.class.getMethod("setValue", Player.class, long.class);
        Mod.use(this);
        return Set.of("money");
    }
    @Override public long of(Player p) { return CurrencyHolder.getValue(p); }
    @Override public void set(Player p, long amount) { CurrencyHolder.setValue(p, amount); }
    @Override public Map<ResourceLocation, Integer> coins() { return COINS; }
    @Override public Component describe(long n) {
        var out = Component.empty(); long[] v = {n / 10_000, n / 100 % 100, n % 100}; String[] k = {"gold", "silver", "bronze"};
        for (int i = 0; i < 3; i++) if (v[i] > 0) { if (!out.getSiblings().isEmpty()) out.append(" "); out.append(Component.translatable("bannerhost.money." + k[i], v[i])); }
        return out;
    }
}
