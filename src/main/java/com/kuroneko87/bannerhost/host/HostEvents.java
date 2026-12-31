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
