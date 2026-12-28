// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.item;

import com.kuroneko87.bannerhost.Bannerhost;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.neoforged.bus.api.IEventBus;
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
    CHARGE;

    public final DeferredHolder<SoundEvent, SoundEvent> sound;

    /** Heard 64 blocks away, further than the soldiers who obey, so other players notice it as well. */
    HornCall() {
        var name = "horn." + name().toLowerCase(Locale.ROOT);
        sound = Sounds.ALL.register(name, () -> SoundEvent.createFixedRangeEvent(Bannerhost.id(name), 64));
    }
    /** Its own class, because an enum's constants are made before its other fields. */
    public static final class Sounds {
        private Sounds() {}
        public static final DeferredRegister<SoundEvent> ALL = DeferredRegister.create(Registries.SOUND_EVENT, Bannerhost.ID);
        public static void register(IEventBus bus) { HornCall.values(); ALL.register(bus); }
    }

    /** The small change of pitch keeps repeated calls from sounding like a machine. */
    public void sound(ServerPlayer p) { p.level().playSound(null, p.blockPosition(), sound.get(), SoundSource.PLAYERS, 1, 0.98F + p.getRandom().nextFloat() * 0.04F); }
}
