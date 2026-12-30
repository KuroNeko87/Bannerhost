// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.api.unit;

import com.kuroneko87.bannerhost.api.order.MilitaryOrder;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.UUID;

/**
 * An assignment as the roster knows it at this moment. A copy, it does not change afterwards.
 *
 * @param person    for life. Persons of different adapters never meet
 * @param entity    the body it has or had last
 * @param adapter   who vouches for it, bannerhost:soldier for Bannerhost's own
 * @param owner     at the time it was taken in. If the mod names another one, the assignment ends
 * @param squad     1 to 8, or 0 for none
 * @param commanded whether Bannerhost holds command now. False without an order, and after the mod took command back
 * @param reason    why it does not obey at the moment, for the player to read
 * @param abilities the kinds of orders it understands, and {@link UnitAbilities}
 */
public record UnitView(UUID person, @Nullable UUID entity, ResourceLocation adapter, ResourceLocation entityType, UUID owner, Component name, UnitState state, int squad,
                       @Nullable GlobalPos place, float health, float maxHealth, @Nullable MilitaryOrder order, boolean commanded, @Nullable Component reason, Set<ResourceLocation> abilities) {}
