// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.api.unit;

import com.kuroneko87.bannerhost.api.order.MilitaryOrder;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * What the roster knows about a unit at this moment. A copy, it does not change afterwards.
 *
 * @param unitId   the person
 * @param entityId the body it has or had last. Changes over the life of a person
 * @param adapter  who vouches for it, bannerhost:soldier for Bannerhost's own. Unit ids of different adapters never meet
 * @param squad    1 to 8, or 0 for none
 * @param place    where it was last seen, or null if its owner has not seen it yet
 */
public record UnitView(UUID unitId, @Nullable UUID entityId, ResourceLocation adapter, ResourceLocation entityType, @Nullable UUID owner, Component name, UnitState state,
                       int squad, @Nullable GlobalPos place, float health, float maxHealth, @Nullable MilitaryOrder order) {}
