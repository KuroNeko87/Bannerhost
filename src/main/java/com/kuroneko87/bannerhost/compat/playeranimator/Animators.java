// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.compat.playeranimator;

import com.kuroneko87.bannerhost.client.ClientHooks;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.function.Supplier;

public final class Animators implements Supplier<ClientHooks.Animator> {
    /** Better Combat and Spell Engine both keep their animations in playerAnimator's own registry. */
    @Override
    public ClientHooks.Animator get() {
        return new KeyframeAnimator(List.of(id -> {
            var key = ResourceLocation.tryParse(id);
            return key != null && PlayerAnimationRegistry.getAnimation(key) instanceof KeyframeAnimation a ? a : null;
        }));
    }
}
