// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.api.unit;

import net.minecraft.world.entity.LivingEntity;

/**
 * Optional, for units with a courage of their own. Bannerhost tells what happens around them, their mod decides what that does.
 * Without this part a unit never runs, and nobody asks about it.
 */
public interface MoraleMember<T extends LivingEntity> {
    enum Occasion {
        /** It has killed an enemy. */ KILL,
        /** A comrade nearby has. */ KILL_NEARBY,
        /** A comrade fell nearby. */ COMRADE_FELL,
        /** The owner died nearby. */ LEADER_FELL,
        /** The leader calls everybody together. A unit that runs should stop. */ RALLIED,
        /** The battle is won. */ VICTORY
    }

    /** @param change what the occasion means to a soldier of Bannerhost, on a scale from -100 to 100. Packs can change it */
    void occasion(T unit, Occasion what, float change);

    /** Whether it runs from the fight now. Then its squad does not wait for it, and the player sees it as fleeing. */
    default boolean fleeing(T unit) { return false; }
}
