// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.item;

import com.kuroneko87.bannerhost.Config;
import com.kuroneko87.bannerhost.host.HostStore;
import com.kuroneko87.bannerhost.host.Order;
import com.kuroneko87.bannerhost.host.Places;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;

import java.util.Comparator;
import java.util.List;

/** Names the place where a player's soldiers gather. New recruits from nearby boards go there too. Is not used up. */
public final class MusterBannerItem extends Item {
    public MusterBannerItem(Properties p) { super(p); }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        var host = HostStore.get();
        if (!(c.getPlayer() instanceof ServerPlayer p) || host == null) return InteractionResult.sidedSuccess(c.getLevel().isClientSide);
        if (p.getCooldowns().isOnCooldown(this)) return InteractionResult.FAIL;
        p.getCooldowns().addCooldown(this, 10);
        if (p.isSecondaryUseActive()) { host.rally(p.getUUID(), null); p.displayClientMessage(Component.translatable("bannerhost.rally.cleared"), true); return InteractionResult.CONSUME; }
        var level = p.serverLevel(); var to = c.getClickedPos().relative(c.getClickedFace()); var d = level.dimension().location().toString();
        host.rally(p.getUUID(), Order.guard(d, to));
        double r = Config.RALLY_RANGE.get(); var center = Vec3.atCenterOf(to);
        var called = host.loaded().stream().filter(s -> s.level() == level && s.isAlive() && s.distanceToSqr(center) <= r * r && p.getUUID().equals(s.standing.owner)).sorted(Comparator.comparingInt(Entity::getId)).toList();
        int i = 0;
        for (Soldier s : called) s.command(Order.guard(d, Places.around(level, to, i++)));
        level.playSound(null, to, SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 1, 0.8F);
        p.displayClientMessage(Component.translatable("bannerhost.rally.set", called.size()), true);
        return InteractionResult.CONSUME;
    }

    @Override public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> out, TooltipFlag f) { for (int i = 1; i <= 2; i++) out.add(Component.translatable("item.bannerhost.muster_banner.hint" + i).withStyle(net.minecraft.ChatFormatting.GRAY)); }
}
