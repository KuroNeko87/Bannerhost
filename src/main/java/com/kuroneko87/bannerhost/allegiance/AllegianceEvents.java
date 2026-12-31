// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.allegiance;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.Config;
import com.kuroneko87.bannerhost.combat.Engagement;
import com.kuroneko87.bannerhost.combat.MeleeAction;
import com.kuroneko87.bannerhost.military.ClassRegistry;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import javax.annotation.Nullable;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;

/** Safety net behind the individual combat paths, so a mod we never heard of still cannot cause friendly fire. */
@net.neoforged.fml.common.EventBusSubscriber(modid = Bannerhost.ID)
public final class AllegianceEvents {
    private AllegianceEvents() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(LivingIncomingDamageEvent e) {
        var attacker = e.getSource().getEntity();
        if (attacker == null || e.getEntity().level().isClientSide || !Allegiance.concerns(attacker, e.getEntity())) return;
        // A player may always strike a neutral soldier on purpose. The soldier then remembers it.
        if (Allegiance.principal(attacker) instanceof Player && Allegiance.stance(attacker, e.getEntity()) != Stance.ALLY && !Allegiance.vetoed(attacker, e.getEntity())) return;
        if (!Allegiance.mayHarm(attacker, e.getEntity())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onHurt(LivingIncomingDamageEvent e) {
        if (e.getEntity().level().isClientSide) return;
        if (e.getEntity() instanceof Soldier s) {
            if (e.getSource().is(DamageTypeTags.IS_PROJECTILE)) e.setAmount(e.getAmount() * ClassRegistry.get(s.activeClass()).projectileDamage());
            s.onHurtBy(Allegiance.principal(e.getSource().getEntity()), e.getAmount());
        }
        if (Allegiance.principal(e.getSource().getEntity()) instanceof Soldier) {
            float f = Engagement.crowdFactor(e.getEntity());
            if (e.getEntity().getType().is(BOSSES)) f *= Config.BOSS_DAMAGE.get().floatValue();
            if (f != 1) e.setAmount(e.getAmount() * f);
        }
    }

    public static final TagKey<EntityType<?>> BOSSES = TagKey.create(Registries.ENTITY_TYPE, Bannerhost.id("bosses"));

    /** Damage that really landed on an enemy is what soldiers learn from. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent.Post e) {
        if (e.getNewDamage() > 0 && !e.getSource().is(MeleeAction.THROUGH_ARMOR) && Allegiance.principal(e.getSource().getEntity()) instanceof Soldier s && Allegiance.stance(s, e.getEntity()) == Stance.ENEMY)
            s.learnFrom(e.getEntity(), Math.max(0, ClassRegistry.get(s.activeClass()).experiencePerHit() + s.morale.learning()));
    }

    /** The owner of the soldier that made this kill, when online. */
    @Nullable private static ServerPlayer owner(DamageSource source) {
        return Allegiance.principal(source.getEntity()) instanceof Soldier s && s.standing.owner != null && s.getServer() != null ? s.getServer().getPlayerList().getPlayer(s.standing.owner) : null;
    }

    /** Totems and other last rescues come first. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onFallen(LivingDeathEvent e) { com.kuroneko87.bannerhost.host.Battles.died(e.getEntity(), Allegiance.principal(e.getSource().getEntity()) instanceof Soldier s ? s : null); }

    /** By default the owner gets nothing from a soldier's kill, and only ordinary loot drops. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDeath(LivingDeathEvent e) {
        if (e.getEntity().level().isClientSide) return;
        var p = owner(e.getSource());
        if (p == null || e.getEntity() instanceof Player) return;
        if (Config.PLAYER_LOOT.get()) e.getEntity().setLastHurtByPlayer(p);
        if (Config.OWNER_EXPERIENCE.get() && e.getEntity() instanceof Mob m) p.giveExperiencePoints(m.getExperienceReward(p.serverLevel(), p));
        if (Config.KILL_CREDIT.get()) { CriteriaTriggers.PLAYER_KILLED_ENTITY.trigger(p, e.getEntity(), e.getSource()); p.awardStat(Stats.ENTITY_KILLED.get(e.getEntity().getType())); }
    }

    /** Player-only loot switches on experience orbs as well. That is a separate setting, already paid out above. */
    @SubscribeEvent
    public static void onExperience(LivingExperienceDropEvent e) {
        if (Config.PLAYER_LOOT.get() && e.getEntity().getLastDamageSource() != null && owner(e.getEntity().getLastDamageSource()) != null) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent e) {
        if (e.getNewAboutToBeSetTarget() != null && Allegiance.concerns(e.getEntity(), e.getNewAboutToBeSetTarget())
                && Allegiance.stance(e.getEntity(), e.getNewAboutToBeSetTarget()) == Stance.ALLY) e.setCanceled(true);
        else if (e.getNewAboutToBeSetTarget() != null && e.getEntity() instanceof Soldier && Allegiance.vetoed(e.getEntity(), e.getNewAboutToBeSetTarget())) e.setCanceled(true);
    }

    /** Arrows and spell projectiles fly past allies instead of stopping in them. */
    @SubscribeEvent
    public static void onProjectile(ProjectileImpactEvent e) {
        if (e.getRayTraceResult() instanceof EntityHitResult hit && Allegiance.concerns(e.getProjectile(), hit.getEntity())
                && e.getProjectile().getOwner() != null && e.getProjectile().getOwner() != hit.getEntity()
                && Allegiance.stance(e.getProjectile(), hit.getEntity()) == Stance.ALLY) e.setCanceled(true);
    }
}
