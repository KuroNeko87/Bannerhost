// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.combat;

import javax.annotation.Nullable;

import java.util.List;

/**
 * How a weapon is swung. Exactly one source decides reach: a profile that carries its own range ignores the
 * reach attribute, and a profile without one uses the attribute. Adding both would count reach twice.
 */
public record WeaponProfile(String source, double range, boolean twoHanded, @Nullable String category, List<Swing> swings,
                            boolean ignoreInvulnerability, int minInterval) {
    public enum Shape { FORWARD_BOX, VERTICAL_PLANE, HORIZONTAL_PLANE }

    public record Swing(Shape shape, double angle, double damage, double windup, @Nullable String animation, List<String> conditions) {}
}
