// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.client.mixin;

import com.kuroneko87.bannerhost.client.ClientHooks;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Outlines whoever listens to the horn, whatever mod he comes from. Without this only Bannerhost's soldiers are outlined, nothing else depends on it. */
@Mixin(Minecraft.class)
abstract class OutlineMixin {
    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
    private void bannerhost$listens(Entity e, CallbackInfoReturnable<Boolean> c) { if (ClientHooks.isMarked(e.getId())) c.setReturnValue(true); }
}
