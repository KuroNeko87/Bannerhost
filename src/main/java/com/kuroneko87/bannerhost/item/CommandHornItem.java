// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.item;

import com.kuroneko87.bannerhost.host.Command;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.function.ToIntFunction;

/**
 * Orders for the selected soldiers, or for everybody in earshot when nobody is selected. In the air "follow",
 * sneaking "guard here", on a block "go there", while looking at an enemy "attack". On a soldier it picks him.
 */
public final class CommandHornItem extends Item {
    public CommandHornItem(Properties p) { super(p); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player who, InteractionHand hand) {
        var stack = who.getItemInHand(hand);
        if (who instanceof ServerPlayer p) {
            if (p.isSecondaryUseActive()) sound(p, "guard", Command::guard);
            else { var e = Command.enemy(p); if (e != null) sound(p, "attack", x -> Command.attack(x, e)); else sound(p, "follow", Command::follow); }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        if (c.getPlayer() == null || c.getPlayer().isSecondaryUseActive()) return InteractionResult.PASS;
        if (c.getPlayer() instanceof ServerPlayer p) goTo(p, c.getClickedPos().relative(c.getClickedFace()));
        return InteractionResult.sidedSuccess(c.getLevel().isClientSide);
    }

    public static void goTo(ServerPlayer p, BlockPos to) { sound(p, "go", x -> Command.go(x, to)); }

    public static void retreat(ServerPlayer p) { sound(p, Command.toRally(p) ? "retreat_rally" : "retreat", Command::retreat); }

    /** One order with its signal and an answer. */
    public static void sound(ServerPlayer p, String what, ToIntFunction<ServerPlayer> order) {
        var horn = p.getMainHandItem().getItem() instanceof CommandHornItem i ? i : p.getOffhandItem().getItem();
        if (!(horn instanceof CommandHornItem) || p.getCooldowns().isOnCooldown(horn)) return;
        p.getCooldowns().addCooldown(horn, 10);
        int n = order.applyAsInt(p);
        if (n > 0) com.kuroneko87.bannerhost.deed.Deeds.ordered(p, what);
        if (n > 0) (switch (what) { case "guard", "garrison" -> HornCall.HOLD; case "attack", "flank" -> HornCall.CHARGE; case "go", "patrol" -> HornCall.GO; case "retreat", "retreat_rally" -> HornCall.RETREAT; case "regroup" -> HornCall.REGROUP; default -> HornCall.FOLLOW; }).sound(p); // no call for an order that nobody takes
        p.displayClientMessage(n == 0 ? Component.translatable("bannerhost.horn.nobody") : Component.translatable("bannerhost.horn." + what, n), true);
    }

    @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
        for (int i = 1; i <= 5; i++) out.add(Component.translatable("item.bannerhost.command_horn.hint" + i).withStyle(net.minecraft.ChatFormatting.GRAY));
        out.add(Component.translatable("item.bannerhost.command_horn.hint6", Component.keybind("key.bannerhost.command")).withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
