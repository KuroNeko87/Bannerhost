// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.client.ClientHooks;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Opens the prepared world, takes the pictures and closes the game. Only with -Dbannerhost.test=client. */
@Mod.EventBusSubscriber(modid = "bannerhost_tests", value = Dist.CLIENT)
public final class ClientTest {
    private static final boolean ON = "client".equals(System.getProperty("bannerhost.test"));
    private static int title, ending; private static boolean opened; private static Class<?> lastScreen;

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (!ON || e.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        Screen s = mc.screen;
        if (s != null && s.getClass() != lastScreen) { lastScreen = s.getClass(); System.out.println("[BHTEST] SCREEN " + lastScreen.getName() + " '" + s.getTitle().getString() + "'"); }
        if (!opened && s instanceof TitleScreen && mc.getOverlay() == null && ++title > 40) {
            opened = true;
            ClientScenes.eyes = new RealEyes();
            mc.createWorldOpenFlows().loadLevel(s, "bhtest");
            return;
        }
        if (mc.level == null) return;
        mc.options.hideGui = true;
        for (Runnable r; (r = ClientScenes.CLIENT.poll()) != null; ) r.run();
        if (ClientScenes.finished && ++ending > 40) mc.stop();
    }

    private static final class RealEyes implements ClientScenes.Eyes {
        @Override public void picture(String name) { var mc = Minecraft.getInstance(); Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), c -> {}); }
        @Override public boolean beaming(int entity) { return Minecraft.getInstance().level.getEntity(entity) instanceof Soldier s && SpellEyes.beaming(s); }
        @Override public boolean animator() { return ClientHooks.animator() != null; }
        @Override public String shown() { return AnimatorEyes.shown(); }
        @Override public String screen() { var s = Minecraft.getInstance().screen; return s == null ? "none" : s.getClass().getName() + (s instanceof com.kuroneko87.bannerhost.client.SoldierScreen x ? ", " + x.getMenu().className().getString() : ""); }
        @Override public void press(int button) { var mc = Minecraft.getInstance(); if (mc.player != null && mc.gameMode != null) mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId, button); }
        @Override public String unknown() { return AnimatorEyes.unknown(); }
    }
    /** Separate classes, so a game without the optional mods never loads them. */
    private static final class SpellEyes { static boolean beaming(Soldier s) { return ((Object) s) instanceof net.spell_engine.internals.casting.SpellCaster.Entity c && c.isBeaming(); } }
    private static final class AnimatorEyes {
        static String shown() { return com.kuroneko87.bannerhost.compat.playeranimator.KeyframeAnimator.SHOWN.toString(); }
        static String unknown() { return com.kuroneko87.bannerhost.compat.playeranimator.KeyframeAnimator.UNKNOWN.toString(); }
    }
}
