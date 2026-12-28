// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.client;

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
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.IKeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import javax.annotation.Nullable;

import java.util.function.Supplier;

/** Client only. The vanilla arm swing remains the fallback whenever no animator is present. */
@Mod.EventBusSubscriber(modid = Bannerhost.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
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

    private static final java.util.Set<Integer> MARKED = new java.util.HashSet<>();
    public static void marked(int[] ids) { MARKED.clear(); for (int i : ids) MARKED.add(i); }

    /** Works only while the horn is in hand, so it does not get in the way of the same key elsewhere. */
    private static final IKeyConflictContext HORN = new IKeyConflictContext() {
        @Override public boolean isActive() { var m = Minecraft.getInstance(); return m.screen == null && m.player != null && Command.holdsHorn(m.player); }
        @Override public boolean conflicts(IKeyConflictContext other) { return other == this; }
    };
    static final KeyMapping COMMAND = new KeyMapping("key.bannerhost.command", HORN, InputConstants.Type.KEYSYM, InputConstants.KEY_G, "itemGroup.bannerhost");
    @SubscribeEvent public static void keys(RegisterKeyMappingsEvent e) { e.register(COMMAND); }

    @Mod.EventBusSubscriber(modid = Bannerhost.ID, value = Dist.CLIENT)
    public static final class InGame {
        private InGame() {}
        @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e) { if (e.phase == TickEvent.Phase.END) while (COMMAND.consumeClick()) if (HORN.isActive()) Net.CHANNEL.sendToServer(new Net.OpenCommand()); }
        @SubscribeEvent public static void left(ClientPlayerNetworkEvent.LoggingOut e) { MARKED.clear(); }
    }

    @SubscribeEvent
    public static void setup(net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent e) { e.enqueueWork(() -> {
        net.minecraft.client.gui.screens.MenuScreens.register(Bannerhost.SOLDIER_MENU.get(), SoldierScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(Bannerhost.COMMAND_MENU.get(), CommandScreen::new);
        Soldier.marked = s -> MARKED.contains(s.getId());
        net.minecraft.client.gui.screens.MenuScreens.register(Bannerhost.BOARD_MENU.get(), BoardScreen::new);
    }); }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) { e.registerEntityRenderer(Bannerhost.SOLDIER.get(), SoldierRenderer::new); }
}
