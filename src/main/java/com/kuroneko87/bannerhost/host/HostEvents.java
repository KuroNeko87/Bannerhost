// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.host;

import com.kuroneko87.bannerhost.Bannerhost;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.*;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;

@net.neoforged.fml.common.EventBusSubscriber(modid = Bannerhost.ID)
public final class HostEvents {
    private HostEvents() {}

    @SubscribeEvent public static void open(ServerAboutToStartEvent e) { HostStore.open(e.getServer()); }
    @SubscribeEvent(priority = EventPriority.HIGHEST) public static void started(ServerStartedEvent e) { if (HostStore.get() != null) HostStore.get().recover(); }
    /** The horn on somebody else's soldier takes him in, or picks him if he is in already. Only for his owner, so nobody else's click changes its meaning. */
    @SubscribeEvent public static void horn(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.EntityInteract e) {
        var host = HostStore.get();
        if (host == null || !(e.getEntity() instanceof net.minecraft.server.level.ServerPlayer p) || !(e.getItemStack().getItem() instanceof com.kuroneko87.bannerhost.item.CommandHornItem horn) || p.isSecondaryUseActive() || !(e.getTarget() instanceof net.minecraft.world.entity.LivingEntity x) || !host.foreign.owns(p, x)) return;
        // The same click arrives a second time as "use the horn".
        if (!p.getCooldowns().isOnCooldown(horn)) {
            p.getCooldowns().addCooldown(horn, 10);
            var u = host.foreign.unit(x);
            if (u != null && u.here() != null) { boolean now = Command.pick(p, u.here()); p.displayClientMessage(net.minecraft.network.chat.Component.translatable(now ? "bannerhost.horn.picked" : "bannerhost.horn.unpicked", x.getName(), Command.picked(p)), true); }
            else { var why = host.foreign.enlist(p, x); p.displayClientMessage(why == null ? net.minecraft.network.chat.Component.translatable("bannerhost.unit.taken_in", x.getName()) : net.minecraft.network.chat.Component.translatable("bannerhost.unit.not_taken_in", x.getName(), why), true); }
        }
        e.setCanceled(true); e.setCancellationResult(net.minecraft.world.InteractionResult.CONSUME);
    }
    @SubscribeEvent(priority = EventPriority.HIGHEST) public static void stopping(net.neoforged.neoforge.event.server.ServerStoppingEvent e) { if (HostStore.get() != null) HostStore.get().foreign.stop(); }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void joined(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent e) { if (!e.getLevel().isClientSide && HostStore.get() != null) HostStore.get().foreign.joined(e.getEntity()); }
    @SubscribeEvent public static void gone(net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent e) { if (!e.getLevel().isClientSide && HostStore.get() != null) HostStore.get().foreign.left(e.getEntity()); }
    @SubscribeEvent public static void stopped(ServerStoppedEvent e) { HostStore.close(); }
    @SubscribeEvent public static void tick(ServerTickEvent.Post e) { if (HostStore.get() != null) HostStore.get().tick(); }
    @SubscribeEvent public static void saved(LevelEvent.Save e) { if (e.getLevel() instanceof ServerLevel l && HostStore.get() != null) HostStore.get().worldSaved(l); }
    @SubscribeEvent public static void playerSaved(PlayerEvent.SaveToFile e) { if (HostStore.get() != null) HostStore.get().playerSaved(e.getEntity().getUUID()); }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void died(LivingDeathEvent e) { if (e.getEntity() instanceof Player p && !p.level().isClientSide && HostStore.get() != null) HostStore.get().leaderDied(p.getUUID()); }
    @SubscribeEvent public static void left(PlayerEvent.PlayerLoggedOutEvent e) { if (HostStore.get() != null) HostStore.get().leaderLeft(e.getEntity().getUUID()); }
}
