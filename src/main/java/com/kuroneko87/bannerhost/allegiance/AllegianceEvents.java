// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.allegiance;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Safety net behind the individual combat paths, so a mod we never heard of still cannot cause friendly fire. */
@Mod.EventBusSubscriber(modid = Bannerhost.ID)
public final class AllegianceEvents {
    private AllegianceEvents() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(LivingAttackEvent e) {
        var attacker = e.getSource().getEntity();
        if (attacker == null || e.getEntity().level().isClientSide || !Allegiance.concerns(attacker, e.getEntity())) return;
        // A player may always strike a neutral soldier on purpose. The soldier then remembers it.
        if (Allegiance.principal(attacker) instanceof Player && Allegiance.stance(attacker, e.getEntity()) != Stance.ALLY) return;
        if (!Allegiance.mayHarm(attacker, e.getEntity())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        if (e.getEntity() instanceof Soldier s && !s.level().isClientSide) s.onHurtBy(Allegiance.principal(e.getSource().getEntity()), e.getAmount());
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent e) {
        if (e.getNewTarget() != null && Allegiance.concerns(e.getEntity(), e.getNewTarget())
                && Allegiance.stance(e.getEntity(), e.getNewTarget()) == Stance.ALLY) e.setCanceled(true);
    }

    /** Arrows and spell projectiles fly past allies instead of stopping in them. */
    @SubscribeEvent
    public static void onProjectile(ProjectileImpactEvent e) {
        if (e.getRayTraceResult() instanceof EntityHitResult hit && Allegiance.concerns(e.getProjectile(), hit.getEntity())
                && e.getProjectile().getOwner() != null && e.getProjectile().getOwner() != hit.getEntity()
                && Allegiance.stance(e.getProjectile(), hit.getEntity()) == Stance.ALLY) e.setCanceled(true);
    }
}
