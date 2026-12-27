// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.combat;

import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.world.entity.LivingEntity;
import javax.annotation.Nullable;

/** One thing a soldier can do in a fight. The controller runs at most one at a time. */
public interface CombatAction {
    String id();

    /** Zero or less means "not now". The highest score wins. */
    float score(Soldier soldier, @Nullable LivingEntity enemy);

    void begin(Soldier soldier, @Nullable LivingEntity enemy);

    /** @return false when finished */
    boolean tick(Soldier soldier);

    /** Always called exactly once after begin. */
    void end(Soldier soldier, boolean interrupted);

    boolean interruptedBy(Interruption cause);

    /** Distance the soldier should fight from when it favours this action. */
    double preferredDistance(Soldier soldier);

    /** True when the soldier should stand still while performing it. */
    default boolean rooted() { return false; }

    /** Called every tick, running or not. For cooldowns. */
    default void passiveTick(Soldier soldier) {}

    enum Interruption { HEAVY_HIT, STUN, ORDER, TARGET_LOST }
}
