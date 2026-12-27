// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.item;

import com.kuroneko87.bannerhost.Config;
import com.kuroneko87.bannerhost.host.Order;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import javax.annotation.Nullable;

import java.util.List;
import java.util.function.Function;

/** Orders for every soldier in earshot: in the air "follow", sneaking "guard here", on a block "go there". */
public final class CommandHornItem extends Item {
    public CommandHornItem(Properties p) { super(p); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player who, InteractionHand hand) {
        var stack = who.getItemInHand(hand);
        if (who instanceof ServerPlayer p) {
            if (p.isSecondaryUseActive()) sound(p, "guard", s -> Order.guard(level.dimension().location().toString(), s.blockPosition()));
            else sound(p, "follow", s -> Order.follow(p.getUUID()));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        if (c.getPlayer() == null || c.getPlayer().isSecondaryUseActive()) return InteractionResult.PASS;
        if (c.getPlayer() instanceof ServerPlayer p) goTo(p, c.getClickedPos().relative(c.getClickedFace()));
        return InteractionResult.sidedSuccess(c.getLevel().isClientSide);
    }

    /** Neighbouring places, so a group does not fight over one block. */
    private static void goTo(ServerPlayer p, BlockPos to) {
        int[] n = {0};
        sound(p, "go", s -> {
            int i = n[0]++, ring = (int) Math.ceil((Math.sqrt(i + 1) - 1) / 2);
            if (ring == 0) return Order.guard(p.level().dimension().location().toString(), to);
            int side = ring * 2, k = i - (side - 1) * (side - 1), leg = k / side, step = k % side - ring + 1;
            var at = switch (leg) { case 0 -> to.offset(ring, 0, step); case 1 -> to.offset(-step, 0, ring); case 2 -> to.offset(-ring, 0, -step); default -> to.offset(step, 0, -ring); };
            var level = p.level();
            for (int y = 2; y >= -3; y--) { var b = at.above(y); if (level.getBlockState(b).getCollisionShape(level, b).isEmpty() && !level.getBlockState(b.below()).getCollisionShape(level, b.below()).isEmpty()) { at = b; break; } }
            return Order.guard(level.dimension().location().toString(), at);
        });
    }

    private static void sound(ServerPlayer p, String what, Function<Soldier, Order> order) {
        var horn = p.getMainHandItem().getItem() instanceof CommandHornItem i ? i : p.getOffhandItem().getItem();
        if (p.getCooldowns().isOnCooldown(horn)) return;
        p.getCooldowns().addCooldown(horn, 10);
        double r = Config.HORN_RANGE.get();
        var heard = p.level().getEntitiesOfClass(Soldier.class, p.getBoundingBox().inflate(r), s -> s.isAlive() && s.distanceToSqr(p) <= r * r && s.standing.mayCommand(p.getUUID()));
        heard.sort(java.util.Comparator.comparingInt(net.minecraft.world.entity.Entity::getId));
        for (var s : heard) s.command(order.apply(s));
        p.level().playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), SoundSource.PLAYERS, 2, what.equals("guard") ? 0.8F : 1.1F);
        p.displayClientMessage(Component.translatable("bannerhost.horn." + what, heard.size()), true);
    }

    @Override public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> out, TooltipFlag f) { for (int i = 1; i <= 3; i++) out.add(Component.translatable("item.bannerhost.command_horn.hint" + i).withStyle(net.minecraft.ChatFormatting.GRAY)); }
}
