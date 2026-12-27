// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.compat.bettercombat;

import com.kuroneko87.bannerhost.client.ClientHooks;
import com.kuroneko87.bannerhost.net.Net;
import com.kuroneko87.bannerhost.soldier.Soldier;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.MirrorModifier;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.impl.animation.AnimationApplier;
import net.bettercombat.client.animation.AnimationRegistry;
import net.minecraft.client.model.HumanoidModel;

import java.util.Map;
import java.util.WeakHashMap;

/** Poses a soldier's model with the same keyframes Better Combat uses for players. Client only. */
public final class SwingAnimator implements ClientHooks.Animator {
    private record Playing(KeyframeAnimation data, boolean mirrored, int startedAt, float speed) {}
    private final Map<Soldier, Playing> playing = new WeakHashMap<>();

    @Override
    public void start(Soldier s, Net.Swing m) {
        var a = AnimationRegistry.animations.get(m.animation());
        if (a == null) return;
        playing.put(s, new Playing(a, m.offhand(), s.tickCount, a.endTick / (float) Math.max(1, m.length())));
    }

    @Override
    public void pose(Soldier s, HumanoidModel<?> model, float partial) {
        var p = playing.get(s);
        if (p == null) return;
        float at = (s.tickCount - p.startedAt + partial) * p.speed;
        if (at < 0 || at >= p.data.stopTick) { playing.remove(s); return; }
        apply(p.data, p.mirrored, at, model);
    }

    /** Sets the pose for one moment of an animation. Separate so it can be checked without a running game. */
    public static void apply(KeyframeAnimation data, boolean mirrored, float at, HumanoidModel<?> model) {
        IAnimation source = new KeyframeAnimationPlayer(data, (int) at);
        if (mirrored) source = new ModifierLayer<>(source, new MirrorModifier(true));
        var applier = new AnimationApplier(source);
        applier.setTickDelta(at - (int) at);
        applier.updatePart("head", model.head);
        applier.updatePart("torso", model.body);
        applier.updatePart("rightArm", model.rightArm);
        applier.updatePart("leftArm", model.leftArm);
        applier.updatePart("rightLeg", model.rightLeg);
        applier.updatePart("leftLeg", model.leftLeg);
        model.hat.copyFrom(model.head);
    }
}
