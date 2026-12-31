// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.api.unit;

/** Where somebody is, as far as Bannerhost has been told. It never decides this for the units of other mods. */
public enum UnitState {
    /** Has a loaded body. */
    ACTIVE,
    /** Asleep in a chunk. Alive as far as anybody knows. */
    UNLOADED,
    PACKED,
    AWAITING_REVIVAL,
    /** Nobody can say: the mod or its adapter is missing or switched off, or the mod does not know. */
    TEMPORARILY_UNAVAILABLE,
    /** Taken off the roster by the owner. */
    DISMISSED,
    PERMANENTLY_DEAD
}
