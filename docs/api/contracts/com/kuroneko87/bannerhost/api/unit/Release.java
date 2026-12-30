// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.api.unit;

/** Why Bannerhost lets go of a unit. */
public enum Release {
    /** It has no order any more but stays in the roster. */
    NO_ORDER,
    /** Its owner took it off the roster. */
    DISCHARGED,
    /** It belongs to somebody else now. */
    NEW_OWNER,
    /** The settings no longer allow it, or the server is stopping. */
    SHUT_DOWN
}
