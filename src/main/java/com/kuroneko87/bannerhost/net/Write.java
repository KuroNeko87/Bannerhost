// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.net;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.world.item.ItemStack;
import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

/** Short names for what the menus send. */
public final class Write {
    private Write() {}
    public static void text(RegistryFriendlyByteBuf b, Component c) { ComponentSerialization.TRUSTED_STREAM_CODEC.encode(b, c); }
    public static Component text(RegistryFriendlyByteBuf b) { return ComponentSerialization.TRUSTED_STREAM_CODEC.decode(b); }
    public static void maybe(RegistryFriendlyByteBuf b, @Nullable Component c) { b.writeBoolean(c != null); if (c != null) text(b, c); }
    @Nullable public static Component maybe(RegistryFriendlyByteBuf b) { return b.readBoolean() ? text(b) : null; }
    public static void item(RegistryFriendlyByteBuf b, ItemStack s) { ItemStack.OPTIONAL_STREAM_CODEC.encode(b, s); }
    public static ItemStack item(RegistryFriendlyByteBuf b) { return ItemStack.OPTIONAL_STREAM_CODEC.decode(b); }
    public static <T> void list(RegistryFriendlyByteBuf b, List<T> all, BiConsumer<RegistryFriendlyByteBuf, T> one) { b.writeVarInt(all.size()); for (var x : all) one.accept(b, x); }
    public static <T> List<T> list(RegistryFriendlyByteBuf b, Function<RegistryFriendlyByteBuf, T> one) { int n = b.readVarInt(); var out = new ArrayList<T>(); for (int i = 0; i < n; i++) out.add(one.apply(b)); return out; }
}
