// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.api.order;

import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * What one unit is asked to do. Squad orders such as patrol, garrison, regroup, retreat and flank never arrive here.
 * Bannerhost breaks them down into these three.
 *
 * @param id     a new one each time an order is offered, also if it is the same order again. Whoever means an order names this
 * @param kind   {@link #FOLLOW}, {@link #GUARD} or {@link #ATTACK}. Later versions may add more. A unit is only offered the kinds its adapter names
 * @param issuer the player who gave it, or null if Bannerhost gave it by itself, such as the next leg of a patrol
 * @param leader whom to follow. Only for FOLLOW
 * @param post   where to go and stay. Only for GUARD
 * @param target whom to attack, by entity id. Only for ATTACK
 */
public record MilitaryOrder(UUID id, ResourceLocation kind, Urgency urgency, @Nullable UUID issuer, @Nullable UUID leader, @Nullable GlobalPos post, @Nullable UUID target) {
    public static final ResourceLocation FOLLOW = id("follow"), GUARD = id("guard"), ATTACK = id("attack");

    public enum Urgency {
        /** Part of a duty. The unit may finish what it is doing first. */
        ROUTINE,
        /** A player's order. */
        COMMAND,
        /** Retreat and regroup: leave the fight, go now. */
        AT_ONCE
    }
    /** The same order, to be offered anew. */
    public MilitaryOrder again() { return new MilitaryOrder(UUID.randomUUID(), kind, urgency, issuer, leader, post, target); }
    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("bannerhost", path); }
}
