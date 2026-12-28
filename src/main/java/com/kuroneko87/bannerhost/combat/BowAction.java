// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.combat;

import com.kuroneko87.bannerhost.allegiance.Allegiance;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import javax.annotation.Nullable;

/** Minimal bow use, enough to prove ranged and melee share the controller safely. */
public final class BowAction implements CombatAction {
    private int age;
    private long readyAt;
    @Nullable private LivingEntity enemy;

    @Override public String id() { return "bow"; }

    @Override public float score(Soldier s, @Nullable LivingEntity e) {
        if (e == null || !(s.getMainHandItem().getItem() instanceof BowItem) || s.level().getGameTime() < readyAt) return 0;
        return s.distanceToSqr(e) < 20 * 20 && s.hasLineOfSight(e) && laneClear(s, e) ? 8 : 0;
    }

    @Override public void begin(Soldier s, @Nullable LivingEntity e) { enemy = e; age = 0; s.startUsingItem(InteractionHand.MAIN_HAND); }

    @Override public boolean tick(Soldier s) {
        if (enemy == null || !enemy.isAlive()) return false;
        MeleeAction.face(s, enemy);
        if (++age < 20) return true;
        ItemStack bow = s.getMainHandItem();
        var ammo = new ItemStack(Items.ARROW);
        AbstractArrow arrow = ProjectileUtil.getMobArrow(s, ammo, 1, bow);
        if (bow.getItem() instanceof BowItem b) arrow = b.customArrow(arrow, ammo, bow);
        double dx = enemy.getX() - s.getX(), dz = enemy.getZ() - s.getZ(), dy = enemy.getY(0.33) - arrow.getY();
        arrow.shoot(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.2, dz, 1.6F, 2);
        s.level().addFreshEntity(arrow);
        bow.hurtAndBreak(1, s, EquipmentSlot.MAINHAND);
        return false;
    }

    @Override public void end(Soldier s, boolean interrupted) { s.stopUsingItem(); readyAt = s.level().getGameTime() + (interrupted ? 10 : 20); enemy = null; }
    @Override public boolean interruptedBy(Interruption cause) { return true; }
    @Override public double preferredDistance(Soldier s) { return s.getMainHandItem().getItem() instanceof BowItem ? 14 : 0; }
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
