// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.api.event;

import com.kuroneko87.bannerhost.api.order.MilitaryOrder;
import com.kuroneko87.bannerhost.api.unit.Release;
import com.kuroneko87.bannerhost.api.unit.UnitView;
import net.neoforged.bus.api.Event;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

/**
 * What has happened to units of other mods, on NeoForge's own event bus. Always afterwards, in the next tick of the server, on its thread.
 * Nothing can be prevented here: a mod does that in its adapter. The view shows how it was when it happened.
 */
public abstract class UnitEvent extends Event {
    private final UnitView unit;
    @ApiStatus.Internal protected UnitEvent(UnitView unit) { this.unit = unit; }
    public UnitView unit() { return unit; }

    /** Somebody has been taken in. Not when he merely wakes up again. */
    public static final class Joined extends UnitEvent { @ApiStatus.Internal public Joined(UnitView u) { super(u); } }

    /** An assignment is over. */
    public static final class Left extends UnitEvent {
        private final Release why;
        @ApiStatus.Internal public Left(UnitView u, Release why) { super(u); this.why = why; }
        /** {@link Release#DISCHARGED}, also after a death, or {@link Release#NEW_OWNER} */
        public Release why() { return why; }
    }

    /** He has another order, or none any more. Not when the same one is only given anew. */
    public static final class OrderChanged extends UnitEvent {
        @Nullable private final MilitaryOrder before;
        @ApiStatus.Internal public OrderChanged(UnitView u, @Nullable MilitaryOrder before) { super(u); this.before = before; }
        @Nullable public MilitaryOrder before() { return before; }
        @Nullable public MilitaryOrder now() { return unit().commanded() ? unit().order() : null; }
    }
}
