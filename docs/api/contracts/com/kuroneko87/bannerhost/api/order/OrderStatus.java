// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.api.order;

import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * The unit's answer to an order, and later how far it is.
 *
 * @param reason shown to the player when the order is suspended, rejected or has failed. Required for these three
 */
public record OrderStatus(State state, @Nullable Component reason) {
    public enum State {
        /** Accepted, on it. An order to guard or follow stays in this state for as long as it is given. */
        ACTIVE,
        /** Accepted, but something of the unit's own comes first, such as eating. It goes on by itself afterwards. */
        SUSPENDED,
        /** An attack is over because its target is dead. */
        DONE,
        /** Not accepted. The unit keeps the order it had. */
        REJECTED,
        /** Accepted, but no longer possible. */
        FAILED
    }
    public static final OrderStatus ACTIVE = new OrderStatus(State.ACTIVE, null), DONE = new OrderStatus(State.DONE, null);
    public static OrderStatus suspended(Component reason) { return new OrderStatus(State.SUSPENDED, reason); }
    public static OrderStatus rejected(Component reason) { return new OrderStatus(State.REJECTED, reason); }
    public static OrderStatus failed(Component reason) { return new OrderStatus(State.FAILED, reason); }

    public OrderStatus { if (reason == null && state != State.ACTIVE && state != State.DONE) throw new IllegalArgumentException(state + " needs a reason"); }
}
