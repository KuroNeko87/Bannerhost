// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.api.unit;

/** How units of one kind come under Bannerhost's command. The server's settings may be stricter, never looser. */
public enum Enlistment {
    /** As soon as an owned unit is loaded. */
    AUTOMATIC,
    /** When its owner takes it in with the command horn. */
    BY_HAND,
    /** By hand or by the mod that made it, and forgotten when it leaves the world. For summoned creatures. Never saved. */
    TEMPORARY
}
