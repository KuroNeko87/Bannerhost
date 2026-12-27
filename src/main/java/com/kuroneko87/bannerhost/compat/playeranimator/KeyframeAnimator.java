// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.compat.playeranimator;

import com.kuroneko87.bannerhost.client.ClientHooks;
import com.kuroneko87.bannerhost.net.Net;
import com.kuroneko87.bannerhost.soldier.Soldier;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.MirrorModifier;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.util.Vec3f;
import dev.kosmx.playerAnim.impl.animation.AnimationApplier;
import net.minecraft.client.model.HumanoidModel;

import java.util.*;
import java.util.function.Function;

/**
 * Plays the keyframe animations made for players on a soldier's model. playerAnimator itself only animates
 * players, so timing, limbs and the held item are applied here. Client only.
 */
public final class KeyframeAnimator implements ClientHooks.Animator {
    private record Playing(KeyframeAnimation data, boolean mirrored, int startedAt, float speed, boolean cast) {}

    private final List<Function<String, KeyframeAnimation>> sources = new ArrayList<>();
    private final Map<Soldier, Playing> playing = new WeakHashMap<>();
    /** Animation ids that were really shown. For the client test. */
    public static final Set<String> SHOWN = new TreeSet<>();
    public static final Set<String> UNKNOWN = new TreeSet<>();

    public KeyframeAnimator(List<Function<String, KeyframeAnimation>> sources) { this.sources.addAll(sources); }

    @Override
    public void start(Soldier s, Net.Animate m) {
        KeyframeAnimation a = null;
        for (var f : sources) if (a == null) a = f.apply(m.animation());
        if (a == null) { UNKNOWN.add(m.animation()); return; }
        // Swings are stretched to the attack's length. Casts and releases keep their own pace.
        float speed = m.kind() == Net.Kind.SWING ? a.endTick / (float) Math.max(1, m.length()) : 1;
        playing.put(s, new Playing(a, m.mirrored(), s.tickCount, speed, m.kind() == Net.Kind.CAST));
        SHOWN.add(m.animation());
    }

    /** The moment to show now, or a negative number when nothing plays. */
    private float moment(Soldier s, Playing p, float partial) {
        float at = Math.max(0, (s.tickCount - p.startedAt + partial) * p.speed);
        if (p.cast) {
            if (s.castInfo().isEmpty() && s.tickCount - p.startedAt > 4) return -1;
            if (at < p.data.endTick) return at;
            if (!p.data.isInfinite) return p.data.endTick - 0.01F; // hold the last pose until the cast ends
            float loop = Math.max(1, p.data.endTick - p.data.returnToTick + 1);
            return p.data.returnToTick + (at - p.data.returnToTick) % loop;
        }
        return at < p.data.stopTick ? at : -1;
    }

    @Override
    public void pose(Soldier s, HumanoidModel<?> model, float partial) {
        var p = playing.get(s);
        if (p == null) return;
        float at = moment(s, p, partial);
        if (at < 0) { playing.remove(s); return; }
        apply(p.data, p.mirrored, at, model);
    }

    @Override
    public void heldItem(Soldier s, boolean left, PoseStack stack, float partial) {
        var p = playing.get(s);
        float at = p == null ? -1 : moment(s, p, partial);
        if (at < 0) return;
        float[] t = item(p.data, p.mirrored, at, left);
        stack.translate(t[0], t[1], t[2]);
        stack.mulPose(Axis.ZP.rotation(t[5]));
        stack.mulPose(Axis.YP.rotation(t[4]));
        stack.mulPose(Axis.XP.rotation(t[3]));
    }

    private static IAnimation source(KeyframeAnimation data, boolean mirrored, float at) {
        IAnimation a = new KeyframeAnimationPlayer(data, (int) at);
        return mirrored ? new ModifierLayer<>(a, new MirrorModifier(true)) : a;
    }

    /** Offset in blocks, then rotation in radians, of the item in one hand. */
    public static float[] item(KeyframeAnimation data, boolean mirrored, float at, boolean left) {
        var a = source(data, mirrored, at);
        String part = left ? "leftItem" : "rightItem";
        var move = a.get3DTransform(part, TransformType.POSITION, at - (int) at, Vec3f.ZERO);
        var turn = a.get3DTransform(part, TransformType.ROTATION, at - (int) at, Vec3f.ZERO);
        return new float[]{move.getX() / 16F, move.getY() / 16F, move.getZ() / 16F, turn.getX(), turn.getY(), turn.getZ()};
    }

    /** Sets the pose for one moment of an animation. Separate so it can be checked without a running game. */
    public static void apply(KeyframeAnimation data, boolean mirrored, float at, HumanoidModel<?> model) {
        var applier = new AnimationApplier(source(data, mirrored, at));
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
