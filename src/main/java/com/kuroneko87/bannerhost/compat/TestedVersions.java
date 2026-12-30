// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.compat;

import java.util.List;
import java.util.Map;

/** Versions that passed the server tests. No Minecraft or mod classes here: this is read before the game's classes load. */
public final class TestedVersions {
    private TestedVersions() {}

    private static final Map<String, List<String>> TESTED = Map.of(
            "spell_engine", List.of("1.10.9"),
            "bettercombat", List.of("2.4.0+1.21.1"),
            "bountiful", List.of("8.0.0-beta.2"),
            "curios", List.of("9.6.1+1.21.1"),
            "numismaticoverhaul", List.of("2.0.1"));

    /** The installed version, or the one a test pretends to have. */
    public static String effective(String mod, String installed) { return System.getProperty("bannerhost.pretend." + mod, installed); }

    public static boolean accepts(String mod, String installed) {
        return Boolean.getBoolean("bannerhost.allowUntested") || TESTED.getOrDefault(mod, List.of()).contains(effective(mod, installed));
    }
}
