// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.soldier;

import net.minecraft.util.RandomSource;

import java.util.List;

/** Common medieval given names, and the faces that go with them. */
public final class Names {
    private Names() {}
    /** Skins soldier_0 to soldier_15. Even numbers are men, odd ones women. */
    public static final int LOOKS = 16;

    private static final List<String> MEN = List.of(("Adam Aldric Anselm Arnold Baldwin Bartholomew Benedict Bertram Clement Drogo Edmund Elias Eustace Fulk Geoffrey Gerard Gilbert Godfrey Guy Hamon Henry Hugh Ivo Jocelyn "
            + "Lambert Martin Miles Nicholas Odo Osbert Philip Ralph Reynold Richard Robert Roger Simon Stephen Thomas Walter Warin William Wymond").split(" "));
    private static final List<String> WOMEN = List.of(("Alice Alys Amice Avice Beatrice Cecily Constance Edith Eleanor Emma Hawise Isabel Isolde Joan Juliana Lucia Mabel Margery Matilda Petronilla Rohese Sabina Sibyl Sybil").split(" "));

    public static int look(RandomSource r) { return r.nextInt(LOOKS); }
    public static String pick(RandomSource r, int look) { var all = look % 2 == 0 ? MEN : WOMEN; return all.get(r.nextInt(all.size())); }
    /** For a soldier who has a name but no look yet. */
    public static int lookFor(String name, int seed) { int pair = Math.floorMod(seed, LOOKS / 2) * 2; return WOMEN.contains(name) ? pair + 1 : MEN.contains(name) ? pair : Math.floorMod(seed, LOOKS); }
}
