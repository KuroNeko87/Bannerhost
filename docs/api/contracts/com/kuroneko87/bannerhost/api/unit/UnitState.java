// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.api.unit;

public enum UnitState {
    /** Its body is loaded. */
    ACTIVE,
    /** Its body is asleep in a chunk. Alive as far as anybody knows. */
    UNLOADED,
    PACKED,
    AWAITING_REVIVAL,
    /** Nobody can say where it is: its mod or adapter is missing or switched off, its body disappeared without a word, or its mod says so. Everything known about it is kept. */
    TEMPORARILY_UNAVAILABLE,
    DISMISSED,
    PERMANENTLY_DEAD;

    /** Has no body, but a place in the squad that waits for it. */
    public boolean suspended() { return this == PACKED || this == AWAITING_REVIVAL || this == TEMPORARILY_UNAVAILABLE; }
}
