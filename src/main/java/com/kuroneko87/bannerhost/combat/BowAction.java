// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.combat;

import com.kuroneko87.bannerhost.allegiance.Allegiance;
import com.kuroneko87.bannerhost.military.ClassRegistry;
import com.kuroneko87.bannerhost.military.SoldierClass;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.component.ChargedProjectiles;
import javax.annotation.Nullable;

/** Shooting with bows and crossbows. A bow is drawn and shot, a crossbow is loaded, aimed and shot: slower, flatter and harder. Arrows are free. */
public final class BowAction implements CombatAction {
    /** Blocks per tick. Damage is corrected for them, so range can be set without making a class stronger. */
    private static final double BOW_SPEED = 1.6, CROSSBOW_SPEED = 2.5;
    private static final double CROSSBOW_DAMAGE = 1.5;
    private static final int AIM = 8;

    private int age, draw;
    private long readyAt;
    private boolean loaded;
    @Nullable private LivingEntity enemy;
    /** Shots so far, for tests. */
    public int shots;

    @Override public String id() { return "bow"; }

    public static boolean shoots(ItemStack s) { return s.getItem() instanceof BowItem || s.getItem() instanceof CrossbowItem; }
    public static SoldierClass.Ranged skill(Soldier s) { return ClassRegistry.get(s.activeClass()).ranged(); }

    @Override public float score(Soldier s, @Nullable LivingEntity e) {
        if (e == null || !shoots(s.getMainHandItem()) || s.level().getGameTime() < readyAt) return 0;
        double r = skill(s).range();
        return s.distanceToSqr(e) < r * r && s.hasLineOfSight(e) && laneClear(s, e) ? 8 : 0;
    }

    @Override public void begin(Soldier s, @Nullable LivingEntity e) {
        enemy = e; age = 0; loaded = false;
        var weapon = s.getMainHandItem();
        draw = Math.max(1, Math.round((weapon.getItem() instanceof CrossbowItem ? CrossbowItem.getChargeDuration(weapon, s) : 20) * skill(s).drawTime() * (1 - s.rank().proficiency())));
        s.startUsingItem(InteractionHand.MAIN_HAND);
    }

    @Override public boolean tick(Soldier s) {
        var weapon = s.getMainHandItem();
        if (enemy == null || !enemy.isAlive() || !shoots(weapon)) return false;
        MeleeAction.face(s, enemy);
        age++;
        if (weapon.getItem() instanceof CrossbowItem) {
            if (age == draw) {
                s.stopUsingItem(); loaded = true;
                weapon.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(new ItemStack(Items.ARROW)));
                s.playSound(SoundEvents.CROSSBOW_LOADING_END.value(), 0.6F, 1);
            }
            if (age < draw + AIM) return true;
        } else if (age < draw) return true;
        // Somebody may have stepped into the way while he was aiming.
        if (laneClear(s, enemy)) shoot(s, weapon, enemy);
        return false;
    }

    private void shoot(Soldier s, ItemStack weapon, LivingEntity e) {
        var skill = skill(s); boolean crossbow = weapon.getItem() instanceof CrossbowItem;
        var ammo = new ItemStack(Items.ARROW);
        AbstractArrow arrow = ProjectileUtil.getMobArrow(s, ammo, 1, weapon);
        if (weapon.getItem() instanceof ProjectileWeaponItem b) arrow = b.customArrow(arrow, ammo, weapon);
        double speed = (crossbow ? CROSSBOW_SPEED : BOW_SPEED) * Math.max(1, Math.sqrt(skill.range() / 20));
        double dx = e.getX() - s.getX(), dz = e.getZ() - s.getZ(), flat = Math.sqrt(dx * dx + dz * dz);
        var aim = aim(flat, e.getY(0.4) - arrow.getY(), speed);
        // Minecraft multiplies damage by the speed at the hit. This takes it out again, so only skill and weapon count.
        double factor = skill.damage() * (crossbow ? CROSSBOW_DAMAGE : 1) * BOW_SPEED / aim.speed(), damage = arrow.getBaseDamage() * factor;
        arrow.setBaseDamage(damage);
        arrow.shoot(dx, aim.high(), dz, (float) speed, skill.spread() * (1 - s.rank().proficiency()));
        s.level().addFreshEntity(arrow);
        // Weapon Leveling puts the value of the weapon in its place at this moment. The skill counts all the same.
        if (Math.abs(arrow.getBaseDamage() - damage) > 0.001) arrow.setBaseDamage(arrow.getBaseDamage() * factor);
        s.playSound(crossbow ? SoundEvents.CROSSBOW_SHOOT : SoundEvents.ARROW_SHOOT, 1, 1 / (s.getRandom().nextFloat() * 0.4F + 0.8F));
        weapon.hurtAndBreak(1, s, EquipmentSlot.MAINHAND);
        shots++;
    }

    private record Aim(double high, double speed) {}
    /** How high to aim at that distance so that the arrow comes down on the target, and how fast it is there. Follows the arrow's own movement. */
    private static Aim aim(double flat, double up, double speed) {
        double high = up, arrives = speed;
        if (flat < 1) return new Aim(high, speed);
        for (int i = 0; i < 5; i++) {
            double l = Math.sqrt(flat * flat + high * high), vx = speed * flat / l, vy = speed * high / l, x = 0, y = 0, before = 0;
            for (int k = 0; k < 100 && x < flat; k++) { before = y; x += vx; y += vy; vx *= 0.99; vy = vy * 0.99 - 0.05; }
            double last = vx / 0.99, there = before + (y - before) * Math.min(1, Math.max(0, 1 - (x - flat) / last));
            arrives = Math.sqrt(vx * vx + vy * vy);
            high = Math.min(flat, high + up - there);
        }
        return new Aim(high, Math.max(0.5, arrives));
    }

    @Override public void end(Soldier s, boolean interrupted) {
        s.stopUsingItem();
        if (loaded) s.getMainHandItem().remove(DataComponents.CHARGED_PROJECTILES);
        loaded = false;
        readyAt = s.level().getGameTime() + (interrupted ? 10 : 20); enemy = null;
    }
    @Override public boolean interruptedBy(Interruption cause) { return true; }
    @Override public double preferredDistance(Soldier s) { return shoots(s.getMainHandItem()) ? skill(s).range() * 0.7 : 0; }
    @Override public boolean rooted() { return true; }

    /** No ally between the archer and the target. */
    public static boolean laneClear(Soldier s, LivingEntity e) {
        var from = s.getEyePosition();
        var to = e.getBoundingBox().getCenter();
        for (var o : s.level().getEntitiesOfClass(LivingEntity.class, s.getBoundingBox().expandTowards(to.subtract(from)).inflate(1)))
            if (o != s && o != e && Allegiance.mayHelp(s, o) && o.getBoundingBox().inflate(0.3).clip(from, to).isPresent()) return false;
        return true;
    }
}
