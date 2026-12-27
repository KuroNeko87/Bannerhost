// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.compat.playeranimator;

import com.kuroneko87.bannerhost.client.ClientHooks;
import com.kuroneko87.bannerhost.compat.CompatManager;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;

import java.util.ArrayList;
import java.util.function.Function;
import java.util.function.Supplier;

/** Builds the animator from whichever animation libraries are active. Each source is its own class, so neither needs the other. */
public final class Animators implements Supplier<ClientHooks.Animator> {
    @Override
    public ClientHooks.Animator get() {
        var sources = new ArrayList<Function<String, KeyframeAnimation>>();
        if (CompatManager.has("weapon_profiles")) sources.add(new BetterCombatSource());
        if (CompatManager.has("spell_casting")) sources.add(new SpellEngineSource());
        return new KeyframeAnimator(sources);
    }

    private static final class BetterCombatSource implements Function<String, KeyframeAnimation> {
        @Override public KeyframeAnimation apply(String id) { return net.bettercombat.client.animation.AnimationRegistry.animations.get(id); }
    }

    private static final class SpellEngineSource implements Function<String, KeyframeAnimation> {
        @Override public KeyframeAnimation apply(String id) { return net.spell_engine.client.animation.AnimationRegistry.get(id); }
    }
}
