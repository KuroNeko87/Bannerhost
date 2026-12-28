// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.host;

import com.kuroneko87.bannerhost.Bannerhost;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.TickEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.*;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Bannerhost.ID)
public final class HostEvents {
    private HostEvents() {}

    @SubscribeEvent public static void open(ServerAboutToStartEvent e) { HostStore.open(e.getServer()); }
    @SubscribeEvent(priority = EventPriority.HIGHEST) public static void started(ServerStartedEvent e) { if (HostStore.get() != null) HostStore.get().recover(); }
    @SubscribeEvent public static void stopped(ServerStoppedEvent e) { HostStore.close(); }
    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent e) { if (e.phase == TickEvent.Phase.END && HostStore.get() != null) HostStore.get().tick(); }
    @SubscribeEvent public static void saved(LevelEvent.Save e) { if (e.getLevel() instanceof ServerLevel l && HostStore.get() != null) HostStore.get().worldSaved(l); }
    @SubscribeEvent public static void playerSaved(PlayerEvent.SaveToFile e) { if (HostStore.get() != null) HostStore.get().playerSaved(e.getEntity().getUUID()); }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void died(LivingDeathEvent e) { if (e.getEntity() instanceof Player p && !p.level().isClientSide && HostStore.get() != null) HostStore.get().leaderDied(p.getUUID()); }
    @SubscribeEvent public static void left(PlayerEvent.PlayerLoggedOutEvent e) { if (HostStore.get() != null) HostStore.get().leaderLeft(e.getEntity().getUUID()); }
}
