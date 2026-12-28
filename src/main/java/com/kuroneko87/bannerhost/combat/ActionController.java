// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.combat;

import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.ItemAbilities;
import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Owns the soldier's hands. Melee, ranged, spells and support all go through here, so two of them can never
 * run at once. A shield is not an action but a posture held between actions.
 */
public final class ActionController {
    private final Soldier soldier;
    private final List<CombatAction> actions = new ArrayList<>();
    @Nullable private CombatAction current;
    public int interruptions;

    public ActionController(Soldier soldier) { this.soldier = soldier; }

    public void setActions(List<CombatAction> list) {
        stop(true);
        actions.clear();
        actions.addAll(list);
    }

    public List<CombatAction> actions() { return actions; }
    @Nullable public CombatAction current() { return current; }

    public void tick(@Nullable LivingEntity enemy) {
        for (var a : actions) a.passiveTick(soldier);
        if (soldier.isStunned()) { interrupt(CombatAction.Interruption.STUN); lowerShield(); return; }
        if (current != null) {
            if (!current.tick(soldier)) stop(false);
            return;
        }
        CombatAction best = null;
        float bestScore = 0;
        for (var a : actions) {
            float s = a.score(soldier, enemy);
            if (s > bestScore) { bestScore = s; best = a; }
        }
        if (best != null) {
            lowerShield();
            current = best;
            best.begin(soldier, enemy);
        } else if (enemy != null && soldier.distanceToSqr(enemy) < 36) raiseShield();
        else lowerShield();
    }

    public boolean interrupt(CombatAction.Interruption cause) {
        if (current == null || !current.interruptedBy(cause)) return false;
        interruptions++;
        stop(true);
        return true;
    }

    public void stop(boolean interrupted) {
        if (current == null) return;
        var c = current;
        current = null;
        c.end(soldier, interrupted);
    }

    public double preferredDistance() {
        if (current != null) return current.preferredDistance(soldier);
        double d = 0;
        for (var a : actions) d = Math.max(d, a.preferredDistance(soldier));
        return d;
    }

    private void raiseShield() {
        var off = soldier.getOffhandItem();
        if (soldier.isUsingItem() || !off.canPerformAction(ItemAbilities.SHIELD_BLOCK)) return;
        if (WeaponProfiles.of(soldier.getMainHandItem(), soldier).twoHanded()) return;
        soldier.startUsingItem(InteractionHand.OFF_HAND);
    }

    private void lowerShield() { if (soldier.isUsingItem()) soldier.stopUsingItem(); }
}
