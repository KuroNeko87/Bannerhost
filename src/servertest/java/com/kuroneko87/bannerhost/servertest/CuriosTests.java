// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.*;

/** On its own, because it only loads with Curios. */
final class CuriosTests {
    static ItemStack ring() { var x = new ItemStack(Items.GOLD_NUGGET); top.theillusivec4.curios.api.CuriosApi.addModifier(x, Attributes.MAX_HEALTH, com.kuroneko87.bannerhost.Bannerhost.id("test_ring"), 6, AttributeModifier.Operation.ADD_VALUE, "ring"); return x; }
}
