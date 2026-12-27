// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.item;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.economy.Market;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import javax.annotation.Nullable;

import java.util.List;

/** Planted to call one recruit. A pack can make variants with the "Recruitment" tag. */
public final class MusterBannerItem extends Item {
    public MusterBannerItem(Properties p) { super(p); }

    private static ResourceLocation recruitment(ItemStack s) {
        var id = s.hasTag() ? ResourceLocation.tryParse(s.getTag().getString("Recruitment")) : null;
        return id == null || id.getPath().isEmpty() ? Bannerhost.id("militia") : id;
    }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        if (!(c.getPlayer() instanceof ServerPlayer p)) return InteractionResult.sidedSuccess(c.getLevel().isClientSide);
        var at = c.getClickedPos().relative(c.getClickedFace());
        if (!p.mayUseItemAt(at, c.getClickedFace(), c.getItemInHand()) || !p.serverLevel().mayInteract(p, at)) return InteractionResult.FAIL;
        var why = Market.recruit(p, recruitment(c.getItemInHand()), at, () -> { if (!p.getAbilities().instabuild) p.getItemInHand(c.getHand()).shrink(1); });
        if (why != null) { p.displayClientMessage(why, true); return InteractionResult.FAIL; }
        p.serverLevel().playSound(null, at, SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 1, 0.8F);
        return InteractionResult.CONSUME;
    }

    @Override public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> out, TooltipFlag f) { out.add(Component.translatable("item.bannerhost.muster_banner.hint").withStyle(net.minecraft.ChatFormatting.GRAY)); }
}
