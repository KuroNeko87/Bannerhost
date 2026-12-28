// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.client;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.compat.CompatManager;
import com.kuroneko87.bannerhost.net.Net;
import com.kuroneko87.bannerhost.soldier.Soldier;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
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

    @SubscribeEvent
    public static void setup(net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent e) { e.enqueueWork(() -> {
        net.minecraft.client.gui.screens.MenuScreens.register(Bannerhost.SOLDIER_MENU.get(), SoldierScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(Bannerhost.BOARD_MENU.get(), BoardScreen::new);
    }); }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) { e.registerEntityRenderer(Bannerhost.SOLDIER.get(), SoldierRenderer::new); }
}
