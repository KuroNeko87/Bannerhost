// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Settings of one player's own game. */
public final class ClientConfig {
    private ClientConfig() {}

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue HORN_VOLUME;

    static {
        var b = new ModConfigSpec.Builder();
        b.push("sound");
        HORN_VOLUME = b.comment("Loudness of horn calls, 0 for silence. The game's volume for players applies on top.").defineInRange("horn_volume", 1.0, 0, 1);
        b.pop();
        SPEC = b.build();
    }
}
