// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.monster;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.host.HostStore;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Spider;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import javax.annotation.Nullable;

import java.util.EnumSet;

/**
 * Looks for the nearest soldier as rarely as the monster looks for players, and only through the short list of
 * loaded soldiers. Without soldiers nearby it costs next to nothing.
 */
public final class SoldierTargetGoal extends TargetGoal {
    private static boolean warned;

    private final TargetingConditions conditions;
    private final int interval;
    @Nullable private Soldier found;
    private boolean broken;

    SoldierTargetGoal(Mob mob, @Nullable NearestAttackableTargetGoal<?> own) {
        super(mob, own == null || read(own, "mustSee", true), own != null && read(own, "mustReach", false));
        TargetingConditions same = own == null ? null : read(own, "targetConditions", null);
        conditions = same != null ? same : TargetingConditions.forCombat().range(getFollowDistance());
        interval = own == null ? reducedTickDelay(10) : read(own, "randomInterval", reducedTickDelay(10));
        setFlags(EnumSet.of(Flag.TARGET));
    }

    /** Reads a field of the monster's own goal by its SRG name. Failing that, the ordinary value is good enough. */
    static <T> T read(NearestAttackableTargetGoal<?> g, String field, @Nullable T otherwise) {
        try {
            var owner = field.equals("mustSee") || field.equals("mustReach") ? TargetGoal.class : NearestAttackableTargetGoal.class;
            var f = ObfuscationReflectionHelper.findField(owner, field);
            @SuppressWarnings("unchecked") T v = (T) f.get(g);
            return v;
        } catch (ReflectiveOperationException | RuntimeException e) {
            if (!warned) { warned = true; Bannerhost.LOG.warn("Cannot read a monster's target goal: {}", e.toString()); }
            return otherwise;
        }
    }

    @Override
    public boolean canUse() {
        found = null;
        var host = HostStore.get();
        if (broken || host == null || host.loaded().isEmpty()) return false;
        if (interval > 0 && mob.getRandom().nextInt(interval) != 0) return false;
        if (!MonsterTargeting.allows(mob)) return false;
        if (mob instanceof Spider && mob.getLightLevelDependentMagicValue() >= 0.5F) return false; // the spider's own rule for players
        double range = getFollowDistance(), best = range * range;
        for (var s : host.loaded()) {
            if (s.level() != mob.level()) continue;
            double d = s.distanceToSqr(mob);
            if (d >= best || !fits(s)) continue;
            best = d; found = s;
        }
        return found != null;
    }

    private boolean fits(Soldier s) {
        try { return canAttack(s, conditions); }
        catch (ClassCastException e) { broken = true; return false; } // the monster's own condition can only judge players
    }

    @Override public boolean canContinueToUse() { return MonsterTargeting.allows(mob) && super.canContinueToUse(); }

    @Override public void start() { mob.setTarget(found); super.start(); }

    @Nullable public LivingEntity found() { return found; }
}
