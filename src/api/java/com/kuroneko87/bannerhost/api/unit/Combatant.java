// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.api.unit;

import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** Optional. Lets patrols wait for a fight to end and lets a flank attack start at the right moment. Bannerhost only reads. */
public interface Combatant<T extends LivingEntity> {
    /** Whom it fights now. */
    @Nullable LivingEntity target(T unit);
}
