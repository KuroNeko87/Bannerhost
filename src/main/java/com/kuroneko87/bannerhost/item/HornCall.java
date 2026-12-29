// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.item;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.Config;
import com.kuroneko87.bannerhost.net.Net;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Locale;

/**
 * Every order has a call of its own, so it can be told by ear. Each is one sound event, "bannerhost:horn.rally" and
 * so on, which a resource pack can replace alone. The planned calls for later orders are listed in docs/SOUNDS.md.
 */
public enum HornCall {
    /** One sustained blast. */
    RALLY,
    /** Two short blasts. */
    FOLLOW,
    /** One short, low blast. */
    HOLD,
    /** One short, one long. */
    GO,
    /** Three rapid, ascending blasts. */
    CHARGE,
    /** Two long, descending blasts. */
    RETREAT,
    /** Short, short, long. */
    REGROUP,
    /** A triumphant melody, when a fight is won. */
    VICTORY;

    public final DeferredHolder<SoundEvent, SoundEvent> sound;

    HornCall() {
        var name = "horn." + name().toLowerCase(Locale.ROOT);
        sound = Sounds.ALL.register(name, () -> SoundEvent.createVariableRangeEvent(Bannerhost.id(name)));
    }
    /** Its own class, because an enum's constants are made before its other fields. */
    public static final class Sounds {
        private Sounds() {}
        public static final DeferredRegister<SoundEvent> ALL = DeferredRegister.create(Registries.SOUND_EVENT, Bannerhost.ID);
        public static void register(IEventBus bus) { HornCall.values(); ALL.register(bus); }
    }

    /**
     * Once for one order, however many obey. Everybody within the server's distance hears it, as loud as he likes.
     * The small change of pitch keeps repeated calls from sounding like a machine.
     */
    public void sound(ServerPlayer p) {
        float distance = Config.HORN_AUDIBLE.get();
        var call = new Net.Horn(this, p.getX(), p.getEyeY(), p.getZ(), 0.98F + p.getRandom().nextFloat() * 0.04F, distance);
        PacketDistributor.sendToPlayersNear(p.serverLevel(), null, p.getX(), p.getEyeY(), p.getZ(), distance, call);
    }
}
