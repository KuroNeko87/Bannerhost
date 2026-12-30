// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.api.unit;

/** What the removal of an entity means for a unit that was not suspended before. Never asked for sleeping chunks and journeys. */
public enum Fate {
    PERMANENTLY_DEAD,
    /** Bannerhost keeps its place, see {@link UnitState#TEMPORARILY_UNAVAILABLE}. */
    UNKNOWN,
    /** Leaves no trace. */
    FORGOTTEN
}
