// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.client;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.compat.CompatManager;
import com.kuroneko87.bannerhost.net.Net;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import javax.annotation.Nullable;

/** Client only. The vanilla arm swing remains the fallback whenever no animator is present. */
@Mod.EventBusSubscriber(modid = Bannerhost.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClientHooks {
    private ClientHooks() {}

    public interface Animator {
        void start(Soldier soldier, Net.Swing swing);
        void pose(Soldier soldier, HumanoidModel<?> model, float partial);
    }

    @Nullable private static Animator animator;
    private static boolean looked;

    @Nullable
    public static Animator animator() {
        if (!looked) {
            looked = true;
            if (CompatManager.has("weapon_profiles")) try {
                animator = (Animator) Class.forName("com.kuroneko87.bannerhost.compat.bettercombat.SwingAnimator").getDeclaredConstructor().newInstance();
            } catch (Exception | LinkageError e) {
                Bannerhost.LOG.warn("Weapon animations are off, using the plain arm swing: {}", e.toString());
            }
        }
        return animator;
    }

    public static void swing(Net.Swing m) {
        var level = Minecraft.getInstance().level;
        if (level != null && animator() != null && level.getEntity(m.entity()) instanceof Soldier s) animator().start(s, m);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) { e.registerEntityRenderer(Bannerhost.SOLDIER.get(), SoldierRenderer::new); }
}
