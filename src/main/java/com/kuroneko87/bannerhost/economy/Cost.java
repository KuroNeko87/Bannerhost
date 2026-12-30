// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.economy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.*;

/** One part of a price. Other currencies add their own type here; the purchase itself stays the same. */
public interface Cost {
    String type();
    /** Takes the price from the working copy, or returns false and leaves it as it was. */
    boolean take(Purse purse);
    Component describe();

    Map<String, MapCodec<? extends Cost>> TYPES = new HashMap<>(Map.of("items", Items.CODEC, "coins", Coins.CODEC, "levels", Levels.CODEC, "numismatic", Numismatic.CODEC));

    Codec<Cost> CODEC = Codec.STRING.partialDispatch("type", c -> DataResult.success(c.type()),
            t -> TYPES.containsKey(t) ? DataResult.success(TYPES.get(t)) : DataResult.error(() -> "unknown cost type '" + t + "'"));

    /** Any mix of matching items. "#" starts a tag. */
    record Items(String item, int count) implements Cost {
        static final MapCodec<Items> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.STRING.fieldOf("item").forGetter(Items::item), Codec.intRange(1, 6400).fieldOf("count").forGetter(Items::count)).apply(i, Items::new));
        @Override public String type() { return "items"; }
        @Override public boolean take(Purse p) { return p.take(s -> ItemMatch.test(item, s), count); }
        @Override public Component describe() { return Component.literal(count + "x ").append(ItemMatch.name(item)); }
    }

    /** Coins of different value. Pays with the smallest first and gives change. */
    record Coins(int price, Map<ResourceLocation, Integer> values) implements Cost {
        static final MapCodec<Coins> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.intRange(1, 1_000_000).fieldOf("price").forGetter(Coins::price),
                Codec.unboundedMap(ResourceLocation.CODEC, Codec.intRange(1, 1_000_000)).fieldOf("values").forGetter(Coins::values)).apply(i, Coins::new));
        @Override public String type() { return "coins"; }

        private List<Map.Entry<Item, Integer>> known() {
            return values.entrySet().stream().filter(e -> BuiltInRegistries.ITEM.containsKey(e.getKey()))
                    .map(e -> Map.entry(BuiltInRegistries.ITEM.get(e.getKey()), e.getValue())).sorted(Map.Entry.comparingByValue()).toList();
        }

        /** What the same price is in the money of a currency mod. 0 when there is none, or the setting forbids it. */
        private long inMoney() { return Money.installed() == null ? 0 : (long) price * com.kuroneko87.bannerhost.Config.MONEY_RATE.get(); }

        /** Money first, because that is what the currency mod is for. Then the coins of the price itself. */
        @Override public boolean take(Purse p) { long m = inMoney(); return m > 0 && p.pay(m) || takeCoins(p); }

        boolean takeCoins(Purse p) {
            var coins = known();
            long have = 0;
            for (var c : coins) have += (long) p.count(s -> s.is(c.getKey())) * c.getValue();
            if (coins.isEmpty() || have < price) return false;
            // Taking everything small first can overpay, but never by more than change can cover with the smallest coin of value 1.
            var used = new int[coins.size()];
            long paid = 0;
            for (int k = 0; k < used.length && paid < price; k++) {
                var item = coins.get(k).getKey();
                int v = coins.get(k).getValue(), n = p.count(s -> s.is(item));
                used[k] = (int) Math.min(n, (price - paid + v - 1) / v);
                paid += (long) used[k] * v;
            }
            long change = paid - price;
            // Hand back what was taken needlessly, then make change from the largest coin down.
            for (int k = used.length - 1; k >= 0; k--) { int v = coins.get(k).getValue(); int back = (int) Math.min(used[k], change / v); used[k] -= back; change -= (long) back * v; }
            var give = new ArrayList<ItemStack>();
            for (int k = used.length - 1; k >= 0 && change > 0; k--) { int v = coins.get(k).getValue(); int n = (int) (change / v); if (n > 0) { give.add(new ItemStack(coins.get(k).getKey(), n)); change -= (long) n * v; } }
            if (change > 0) return false; // no coin small enough to give exact change
            for (int k = 0; k < used.length; k++) { var item = coins.get(k).getKey(); if (used[k] > 0 && !p.take(s -> s.is(item), used[k])) throw new IllegalStateException("counted coins vanished"); }
            give.forEach(p::give);
            return true;
        }

        @Override public Component describe() {
            long m = inMoney();
            return m > 0 ? Component.translatable("bannerhost.cost.or", Money.installed().describe(m), inCoins()) : inCoins();
        }
        private Component inCoins() {
            var c = known();
            if (c.isEmpty()) return Component.literal(price + " ?");
            MutableComponent out = Component.empty(); int left = price;
            for (int k = c.size() - 1; k >= 0; k--) { int n = left / c.get(k).getValue(); if (n == 0) continue; left -= n * c.get(k).getValue(); if (!out.getSiblings().isEmpty()) out.append(", "); out.append(Component.literal(n + "x ").append(c.get(k).getKey().getDescription())); }
            return out;
        }
    }

    /** Money of Numismatic Overhaul, counted in bronze. Without the mod nobody can pay it, so give such a file another price or a condition. */
    record Numismatic(int bronze) implements Cost {
        static final MapCodec<Numismatic> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Codec.intRange(1, 1_000_000).fieldOf("bronze").forGetter(Numismatic::bronze)).apply(i, Numismatic::new));
        @Override public String type() { return "numismatic"; }
        @Override public boolean take(Purse p) { return p.pay(bronze); }
        @Override public Component describe() { return Money.installed() == null ? Component.literal(bronze + " ?") : Money.installed().describe(bronze); }
    }

    record Levels(int levels) implements Cost {
        static final MapCodec<Levels> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Codec.intRange(1, 1000).fieldOf("levels").forGetter(Levels::levels)).apply(i, Levels::new));
        @Override public String type() { return "levels"; }
        @Override public boolean take(Purse p) { if (p.levels < levels) return false; p.levels -= levels; return true; }
        @Override public Component describe() { return Component.translatable("bannerhost.cost.levels", levels); }
    }

    /** "namespace:item" or "#namespace:tag". Unknown names match nothing, so data for absent mods is harmless. */
    final class ItemMatch {
        private ItemMatch() {}
        public static boolean test(String what, ItemStack s) {
            if (s.isEmpty()) return false;
            if (what.startsWith("#")) { var id = ResourceLocation.tryParse(what.substring(1)); if (id == null) return false; var tag = TagKey.create(Registries.ITEM, id); return s.is(tag) || kind(tag, s); }
            var key = BuiltInRegistries.ITEM.getKey(s.getItem());
            return key != null && key.toString().equals(what);
        }
        /**
         * One wrong entry from any mod or datapack makes Minecraft drop a whole tag, and nothing in the game is a sword
         * any more. If not even the plainest one is, the kind of item decides.
         */
        private static boolean kind(TagKey<Item> tag, ItemStack s) {
            var i = s.getItem();
            return switch (tag.location().toString()) {
                case "minecraft:swords" -> i instanceof net.minecraft.world.item.SwordItem && !new ItemStack(net.minecraft.world.item.Items.IRON_SWORD).is(tag);
                case "minecraft:axes" -> i instanceof net.minecraft.world.item.AxeItem && !new ItemStack(net.minecraft.world.item.Items.IRON_AXE).is(tag);
                default -> false;
            };
        }
        public static Component name(String what) {
            var id = ResourceLocation.tryParse(what.startsWith("#") ? what.substring(1) : what);
            if (id == null) return Component.literal(what);
            if (what.startsWith("#")) return Component.translatableWithFallback("tag.item." + id.getNamespace() + "." + id.getPath().replace('/', '.'), id.getPath().replace('_', ' ').replace('/', ' '));
            var item = BuiltInRegistries.ITEM.get(id);
            return item == null ? Component.literal(what) : item.getDescription();
        }
    }
}
