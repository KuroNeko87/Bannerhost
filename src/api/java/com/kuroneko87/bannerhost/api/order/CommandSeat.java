// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.api.order;

import org.jetbrains.annotations.Nullable;

/**
 * A place for one order, for mods to keep in their unit. It settles what is easy to get wrong:
 * <ul>
 * <li>An old message never touches a newer order, because every question names the order it means.</li>
 * <li>Everything may be called twice.</li>
 * <li>Command runs out by itself. If nobody has asked about the order for {@link #LEASE} ticks, it is over, whatever went wrong.</li>
 * </ul>
 * Using it is not required, but whoever does not has to see to these three things himself. Do not save it with the unit.
 * Server thread only. Times are {@code level.getGameTime()}.
 */
public final class CommandSeat {
    /** Bannerhost asks once a second. */
    public static final int LEASE = 100;
    @Nullable private MilitaryOrder order;
    private long asked;

    /** For {@code offer}: this order from now on, in place of any other. */
    public void take(MilitaryOrder o, long now) { order = o; asked = now; }

    /** For {@code check}. @return whether it is still this order. If not, answer {@link OrderStatus.State#REVOKED} */
    public boolean renew(MilitaryOrder o, long now) {
        if (!holds(o, now)) return false;
        asked = now;
        return true;
    }

    /** For {@code release}. @return whether it was this order. If not, nothing has changed */
    public boolean leave(MilitaryOrder o) {
        if (order == null || !order.id().equals(o.id())) return false;
        order = null;
        return true;
    }

    /** The mod has another task for the unit. Bannerhost hears about it when it asks next. */
    public void clear() { order = null; }

    /** What to do now, for the unit's own goals. Null without an order, or if it has run out. */
    @Nullable public MilitaryOrder order(long now) {
        if (order != null && now - asked > LEASE) order = null;
        return order;
    }
    private boolean holds(MilitaryOrder o, long now) { var x = order(now); return x != null && x.id().equals(o.id()); }
}
