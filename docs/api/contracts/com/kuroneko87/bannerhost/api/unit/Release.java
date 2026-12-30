// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.api.unit;

/** Why Bannerhost gives command back. */
public enum Release {
    /** The order ended without another. Still in the squad. */
    NO_ORDER,
    /** Taken off the roster by the owner. */
    DISCHARGED,
    /** Belongs to somebody else now. */
    NEW_OWNER,
    /** Another body of the same person counts. */
    NOT_THE_ONE,
    /** Switched off, or the server is stopping. */
    SHUT_DOWN
}
