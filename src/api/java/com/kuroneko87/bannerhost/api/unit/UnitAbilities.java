// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.api.unit;

import net.minecraft.resources.ResourceLocation;

/** What a unit can do beyond its orders. Each follows from a part its mod has registered. A unit without any of them is a full member of its squad all the same. */
public final class UnitAbilities {
    private UnitAbilities() {}
    /** {@link com.kuroneko87.bannerhost.api.formation.FormationMember} */
    public static final ResourceLocation FORMATION = id("formation");
    /** {@link Combatant} */
    public static final ResourceLocation COMBAT_REPORT = id("combat_report");
    /** {@link PersonSource} */
    public static final ResourceLocation PERSON = id("person");
    /** {@link UnitScreen} */
    public static final ResourceLocation SCREEN = id("screen");
    /** {@link MoraleMember} */
    public static final ResourceLocation MORALE = id("morale");
    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("bannerhost", path); }
}
