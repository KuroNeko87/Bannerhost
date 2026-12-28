// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.client;

import com.kuroneko87.bannerhost.ClientConfig;
import com.kuroneko87.bannerhost.net.Net;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.sounds.SoundSource;

/** Whatever file the resource packs give for this call, fading out over the distance the server has set. */
public final class HornSound extends AbstractSoundInstance {
    private final int distance;

    public HornSound(Net.Horn h) {
        super(h.call().sound.get(), SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
        x = h.x(); y = h.y(); z = h.z(); pitch = h.pitch(); distance = Math.max(1, Math.round(h.distance()));
        volume = ClientConfig.HORN_VOLUME.get().floatValue();
    }

    @Override
    public WeighedSoundEvents resolve(SoundManager m) {
        var all = super.resolve(m);
        if (sound != SoundManager.EMPTY_SOUND && sound != SoundManager.INTENTIONALLY_EMPTY_SOUND)
            sound = new Sound(sound.getLocation(), sound.getVolume(), sound.getPitch(), sound.getWeight(), sound.getType(), sound.shouldStream(), sound.shouldPreload(), distance);
        return all;
    }
}
