// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.api.unit;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;

import java.util.UUID;

/**
 * Who a unit is, apart from the entity that is its body at the moment. The mod that owns the unit saves it with the
 * person's other data, so that it goes along into an item, a list of the fallen or a new entity.
 *
 * @param unitId      stays the same for the whole life of the person. Bannerhost makes one up, or the mod brings its own
 * @param incarnation rises each time the person leaves its body. Only the newest is valid, which is how a copied item is found out
 */
public record UnitTicket(UUID unitId, int incarnation) {
    public static final Codec<UnitTicket> CODEC = RecordCodecBuilder.create(i -> i.group(
            UUIDUtil.CODEC.fieldOf("unit").forGetter(UnitTicket::unitId),
            Codec.intRange(0, Integer.MAX_VALUE).fieldOf("incarnation").forGetter(UnitTicket::incarnation)).apply(i, UnitTicket::new));
}
