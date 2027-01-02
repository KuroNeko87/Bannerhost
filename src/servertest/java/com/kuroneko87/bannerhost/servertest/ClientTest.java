// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.client.ClientHooks;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;

/** Opens the prepared world, takes the pictures and closes the game. Only with one of the client modes in -Dbannerhost.test. */
@net.neoforged.fml.common.EventBusSubscriber(modid = "bannerhost_tests", value = Dist.CLIENT)
public final class ClientTest {
    private static final boolean ON = (ServerTests.BY_FILE || System.getProperty("bannerhost.test") != null) && ServerTests.CLIENT_MODES.contains(ServerTests.mode());
    private static int title, ending; private static boolean opened; private static Class<?> lastScreen;

    @SubscribeEvent
    public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e) {
        if (!ON) return;
        var mc = Minecraft.getInstance();
        Screen s = mc.screen;
        if (s != null && s.getClass() != lastScreen) { lastScreen = s.getClass(); System.out.println("[BHTEST] SCREEN " + lastScreen.getName() + " '" + s.getTitle().getString() + "'"); }
        if (ClientScenes.eyes == null) ClientScenes.eyes = new RealEyes();
        // Not at launch: some mods are only ready once the game has ticked behind a screen of its own.
        // Any screen will do, because menu mods put their own in place of the title.
        if (!opened && !ServerTests.WORLD.isEmpty() && mc.level == null && s != null && mc.getOverlay() == null && ++title > 100) {
            opened = true;
            mc.createWorldOpenFlows().openWorld(ServerTests.WORLD, () -> {});
            return;
        }
        if (mc.level == null) return;
        mc.options.hideGui = true; mc.options.pauseOnLostFocus = false;
        for (Runnable r; (r = ClientScenes.CLIENT.poll()) != null; ) try { r.run(); } catch (RuntimeException x) { x.printStackTrace(); } // a failed picture must not end the game
        if (ClientScenes.finished && ++ending > 40) mc.stop();
    }

    @net.neoforged.fml.common.EventBusSubscriber(modid = "bannerhost_tests", value = Dist.CLIENT, bus = net.neoforged.fml.common.EventBusSubscriber.Bus.MOD)
    public static final class Renderers {
        @SubscribeEvent public static void add(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers e) { e.registerEntityRenderer(TestMonsters.DUMMY.get(), c -> new net.minecraft.client.renderer.entity.HumanoidMobRenderer<TestMonsters.Dummy, net.minecraft.client.model.HumanoidModel<TestMonsters.Dummy>>(c, new net.minecraft.client.model.HumanoidModel<>(c.bakeLayer(net.minecraft.client.model.geom.ModelLayers.ZOMBIE)), 0.5F) {
            @Override public net.minecraft.resources.ResourceLocation getTextureLocation(TestMonsters.Dummy d) { return net.minecraft.resources.ResourceLocation.parse("textures/entity/zombie/zombie.png"); }
        }); }
    }

    static ClientScenes.Eyes eyes() { return new RealEyes(); }
    private static final class RealEyes implements ClientScenes.Eyes {
        @Override public void picture(String name) { var mc = Minecraft.getInstance(); Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), c -> {}); }
        @Override public boolean beaming(int entity) { return Minecraft.getInstance().level.getEntity(entity) instanceof Soldier s && SpellEyes.beaming(s); }
        @Override public boolean animator() { return ClientHooks.animator() != null; }
        @Override public String shown() { return AnimatorEyes.shown(); }
        @Override public String screen() { var s = Minecraft.getInstance().screen; return s == null ? "none" : s.getClass().getName() + (s instanceof com.kuroneko87.bannerhost.client.SoldierScreen x ? ", " + x.getMenu().className().getString() : ""); }
        @Override public void press(int button) { var mc = Minecraft.getInstance(); if (mc.player != null && mc.gameMode != null) mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId, button); }
        @Override public void click(int x, int y) { if (Minecraft.getInstance().screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> s) { s.mouseClicked(s.getGuiLeft() + x, s.getGuiTop() + y, 0); s.mouseReleased(s.getGuiLeft() + x, s.getGuiTop() + y, 0); } }
        @Override public void type(String t) { var s = Minecraft.getInstance().screen; if (s != null) for (char c : t.toCharArray()) s.charTyped(c, 0); }
        @Override public void advancements(int scroll) {
            var mc = Minecraft.getInstance(); var all = mc.player.connection.getAdvancements();
            if (!(mc.screen instanceof net.minecraft.client.gui.screens.advancements.AdvancementsScreen)) { mc.setScreen(new net.minecraft.client.gui.screens.advancements.AdvancementsScreen(all) { @Override public boolean isPauseScreen() { return false; } }); all.setSelectedTab(all.get(com.kuroneko87.bannerhost.Bannerhost.id("root")), true); }
            if (scroll != 0) mc.screen.mouseScrolled(0, 0, 0, scroll);
        }
        @Override public void wide() { var mc = Minecraft.getInstance(); mc.getWindow().setWindowed(1920, 1080); mc.options.renderDistance().set(12); mc.options.fov().set(55); mc.options.graphicsMode().set(net.minecraft.client.GraphicsStatus.FANCY); mc.levelRenderer.allChanged(); }
        @Override public void openSquads() { net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.kuroneko87.bannerhost.net.Net.OpenCommand()); }
        @Override public String horn(com.kuroneko87.bannerhost.item.HornCall c) {
            var mc = Minecraft.getInstance(); var h = new com.kuroneko87.bannerhost.client.HornSound(new com.kuroneko87.bannerhost.net.Net.Horn(c, 0, 0, 0, 1, 48)); h.resolve(mc.getSoundManager());
            return h.getSound().getPath() + (mc.getResourceManager().getResource(h.getSound().getPath()).isPresent() ? "" : " missing") + " " + h.getSound().getAttenuationDistance();
        }
        @Override public String unknown() { return AnimatorEyes.unknown(); }
    }
    /** Separate classes, so a game without the optional mods never loads them. */
    private static final class SpellEyes { static boolean beaming(Soldier s) { return ((Object) s) instanceof net.spell_engine.internals.casting.SpellCaster.Entity c && c.isBeaming(); } }
    private static final class AnimatorEyes {
        static String shown() { return com.kuroneko87.bannerhost.compat.playeranimator.KeyframeAnimator.SHOWN.toString(); }
        static String unknown() { return com.kuroneko87.bannerhost.compat.playeranimator.KeyframeAnimator.UNKNOWN.toString(); }
    }
}
