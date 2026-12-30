// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.api.unit;

/** Why somebody is not accepted as the unit whose ticket he carries. */
public enum Refusal {
    /** The unit is in the world already. */
    DUPLICATE,
    /** The ticket is older than the unit's last change of body, so this is a used or copied contract. */
    STALE,
    /** The unit's last known body may still be asleep in a chunk that is not loaded. Asked again once that is known. */
    UNCERTAIN,
    PERMANENTLY_DEAD,
    /** Its owner let it go. He can take it in again by hand. */
    DISMISSED,
    /** It belongs to nobody, or its mod does not call it military now. */
    NOT_ELIGIBLE
}
