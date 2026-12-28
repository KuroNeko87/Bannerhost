// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.compat.bountiful.mixin;

import com.kuroneko87.bannerhost.compat.bountiful.BountyCredit;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Bountiful counts every death near a player as his kill. This leaves out deaths that only soldiers caused.
 * Listed by OptionalMixins only when a tested version is installed. Contains no Bountiful code.
 */
@Mixin(targets = "io.ejekta.bountiful.forge.BountifulModForge", remap = false)
public abstract class BountifulKillMixin {
    @Inject(method = "onEntityKilled", at = @At("HEAD"), cancellable = true, remap = false)
    private void bannerhost$soldiersOnly(LivingDeathEvent e, CallbackInfo ci) { if (BountyCredit.withheld(e)) ci.cancel(); }
}
