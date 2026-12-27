// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.soldier;

import net.minecraft.util.RandomSource;

/** Common medieval given names. */
public final class Names {
    private Names() {}
    private static final String[] ALL = ("Adam Aldric Alice Alys Amice Anselm Arnold Avice Baldwin Bartholomew Beatrice Benedict Bertram Cecily Clement Constance Drogo Edith Edmund Eleanor Elias Emma Eustace "
            + "Fulk Geoffrey Gerard Gilbert Godfrey Guy Hamon Hawise Henry Hugh Isabel Isolde Ivo Joan Jocelyn Juliana Lambert Lucia Mabel Margery Martin Matilda Miles Nicholas Odo Osbert Petronilla Philip Ralph "
            + "Reynold Richard Robert Roger Rohese Sabina Sibyl Simon Stephen Sybil Thomas Walter Warin William Wymond").split(" ");
    public static String pick(RandomSource r) { return ALL[r.nextInt(ALL.length)]; }
}
