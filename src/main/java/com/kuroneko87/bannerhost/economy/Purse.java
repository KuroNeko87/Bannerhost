// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.economy;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * A working copy of what a player can pay with. All costs of one purchase draw from the same copy, so two costs
 * can never count the same coin. Nothing touches the player until commit.
 */
public final class Purse {
    private final List<ItemStack> items = new ArrayList<>();
    /** Change that found no room. Handed over after the purchase. */
    private final List<ItemStack> surplus = new ArrayList<>();
    public int levels;
    /** Money that is no item, from a currency mod. */
    private long money;

    public static Purse of(Player p) {
        var x = new Purse();
        for (var s : p.getInventory().items) x.items.add(s.copy());
        for (var s : p.getInventory().offhand) x.items.add(s.copy());
        x.levels = p.experienceLevel;
        if (Money.installed() != null) x.money = Money.installed().of(p);
        return x;
    }

    public List<ItemStack> items() { return items; }

    public int count(Predicate<ItemStack> what) { return items.stream().filter(s -> !s.isEmpty() && what.test(s)).mapToInt(ItemStack::getCount).sum(); }

    /** All or nothing. */
    public boolean take(Predicate<ItemStack> what, int amount) {
        if (count(what) < amount) return false;
        for (int i = items.size() - 1; i >= 0 && amount > 0; i--) { // hotbar last
            var s = items.get(i);
            if (s.isEmpty() || !what.test(s)) continue;
            int n = Math.min(amount, s.getCount());
            s.shrink(n); amount -= n;
        }
        return true;
    }

    /** Money first, then coins, with change in coins. All or nothing. */
    public boolean pay(long price) {
        var mod = Money.installed();
        if (mod == null || price > 1_000_000) return false;
        if (money >= price) { money -= price; return true; }
        if (!new Cost.Coins((int) (price - money), mod.coins()).takeCoins(this)) return false;
        money = 0;
        return true;
    }

    public void give(ItemStack stack) {
        stack = stack.copy();
        for (var s : items) {
            if (stack.isEmpty()) return;
            if (!s.isEmpty() && ItemStack.isSameItemSameComponents(s, stack)) { int n = Math.min(stack.getCount(), s.getMaxStackSize() - s.getCount()); if (n > 0) { s.grow(n); stack.shrink(n); } }
        }
        for (int i = 0; i < 36 && !stack.isEmpty(); i++) if (items.get(i).isEmpty()) items.set(i, stack.split(stack.getMaxStackSize()));
        if (!stack.isEmpty()) surplus.add(stack);
    }

    public void commit(Player p) {
        var inv = p.getInventory();
        for (int i = 0; i < items.size(); i++) {
            var slot = i < inv.items.size() ? inv.items : inv.offhand;
            int at = i < inv.items.size() ? i : i - inv.items.size();
            var s = items.get(i);
            if (!ItemStack.matches(slot.get(at), s)) slot.set(at, s.isEmpty() ? ItemStack.EMPTY : s.copy());
        }
        if (levels != p.experienceLevel) p.giveExperienceLevels(levels - p.experienceLevel);
        if (Money.installed() != null && Money.installed().of(p) != money) Money.installed().set(p, money);
        inv.setChanged();
        for (var s : surplus) if (!p.getInventory().add(s.copy())) p.drop(s.copy(), false);
        surplus.clear();
    }
}
