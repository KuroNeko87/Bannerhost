// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.client;

import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.compat.CompatManager;
import com.kuroneko87.bannerhost.net.Net;
import com.kuroneko87.bannerhost.soldier.Soldier;
import com.kuroneko87.bannerhost.host.Command;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.IKeyConflictContext;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import javax.annotation.Nullable;

import java.util.function.Supplier;

/** Client only. The vanilla arm swing remains the fallback whenever no animator is present. */
@EventBusSubscriber(modid = Bannerhost.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class ClientHooks {
    private ClientHooks() {}

    public interface Animator {
        void start(Soldier soldier, Net.Animate message);
        void pose(Soldier soldier, HumanoidModel<?> model, float partial);
        /** Moves and turns the item in one hand. */
        void heldItem(Soldier soldier, boolean left, PoseStack stack, float partial);
    }

    @Nullable private static Animator animator;
    private static boolean looked;

    @Nullable
    @SuppressWarnings("unchecked")
    public static Animator animator() {
        if (!looked) {
            looked = true;
            if (ModList.get().isLoaded("playeranimator") && (CompatManager.has("weapon_profiles") || CompatManager.has("spell_casting"))) try {
                animator = ((Supplier<Animator>) Class.forName("com.kuroneko87.bannerhost.compat.playeranimator.Animators").getDeclaredConstructor().newInstance()).get();
            } catch (Exception | LinkageError e) {
                Bannerhost.LOG.warn("Weapon and spell animations are off, using the plain arm swing: {}", e.toString());
            }
        }
        return animator;
    }

    public static void animate(Net.Animate m) {
        var level = Minecraft.getInstance().level;
        if (level != null && animator() != null && level.getEntity(m.entity()) instanceof Soldier s) animator().start(s, m);
    }

    public static void horn(Net.Horn h) { Minecraft.getInstance().getSoundManager().play(new HornSound(h)); }

    private static final java.util.Set<Integer> MARKED = new java.util.HashSet<>();
    public static boolean isMarked(int id) { return MARKED.contains(id); }
    public static void marked(int[] ids) { MARKED.clear(); for (int i : ids) MARKED.add(i); }

    /** Works only while the horn is in hand, so it does not get in the way of the same key elsewhere. */
    private static final IKeyConflictContext HORN = new IKeyConflictContext() {
        @Override public boolean isActive() { var m = Minecraft.getInstance(); return m.screen == null && m.player != null && Command.holdsHorn(m.player); }
        @Override public boolean conflicts(IKeyConflictContext other) { return other == this; }
    };
    static final KeyMapping COMMAND = new KeyMapping("key.bannerhost.command", HORN, InputConstants.Type.KEYSYM, InputConstants.KEY_G, "itemGroup.bannerhost");
    /** Free until the player chooses a key. The squad screen has a button for it. */
    static final KeyMapping ARMY = new KeyMapping("key.bannerhost.army", net.neoforged.neoforge.client.settings.KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), "itemGroup.bannerhost");
    /** Alt and the number of the squad, with the horn in hand. */
    static final KeyMapping[] SQUADS = new KeyMapping[com.kuroneko87.bannerhost.host.Squad.MOST];
    static { for (int i = 0; i < SQUADS.length; i++) SQUADS[i] = new KeyMapping("key.bannerhost.squad" + (i + 1), HORN, net.neoforged.neoforge.client.settings.KeyModifier.ALT, InputConstants.Type.KEYSYM, InputConstants.KEY_1 + i, "itemGroup.bannerhost"); }
    @SubscribeEvent public static void keys(RegisterKeyMappingsEvent e) { e.register(COMMAND); e.register(ARMY); for (var k : SQUADS) e.register(k); }

    @net.neoforged.fml.common.EventBusSubscriber(modid = Bannerhost.ID, value = Dist.CLIENT)
    public static final class InGame {
        private InGame() {}
        @SubscribeEvent public static void tick(ClientTickEvent.Post e) { while (COMMAND.consumeClick()) if (HORN.isActive()) net.neoforged.neoforge.network.PacketDistributor.sendToServer(new Net.OpenCommand());
            while (ARMY.consumeClick()) net.neoforged.neoforge.network.PacketDistributor.sendToServer(new Net.OpenArmy());
            for (int i = 0; i < SQUADS.length; i++) while (SQUADS[i].consumeClick()) if (HORN.isActive()) net.neoforged.neoforge.network.PacketDistributor.sendToServer(new Net.Quick(i + 1));
        }
        @SubscribeEvent public static void left(ClientPlayerNetworkEvent.LoggingOut e) { MARKED.clear(); }
    }

    /** Bannerhost's settings can be changed from the list of mods. */
    @SubscribeEvent
    public static void setup(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent e) {
        ModList.get().getModContainerById(Bannerhost.ID).ifPresent(m -> m.registerExtensionPoint(net.neoforged.neoforge.client.gui.IConfigScreenFactory.class, net.neoforged.neoforge.client.gui.ConfigurationScreen::new));
    }

    @SubscribeEvent
    public static void screens(RegisterMenuScreensEvent e) {
        e.register(Bannerhost.SOLDIER_MENU.get(), SoldierScreen::new);
        e.register(Bannerhost.COMMAND_MENU.get(), CommandScreen::new);
        e.register(Bannerhost.ARMY_MENU.get(), ArmyScreen::new);
        e.register(Bannerhost.BOARD_MENU.get(), BoardScreen::new);
        Soldier.marked = s -> MARKED.contains(s.getId());
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) { e.registerEntityRenderer(Bannerhost.SOLDIER.get(), SoldierRenderer::new); }
}
