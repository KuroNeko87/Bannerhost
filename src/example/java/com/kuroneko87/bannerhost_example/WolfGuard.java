// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost_example;

import com.kuroneko87.bannerhost.api.*;
import com.kuroneko87.bannerhost.api.order.*;
import com.kuroneko87.bannerhost.api.unit.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.animal.Wolf;
import java.util.*;

/** The least a consumer has to write: a tamed animal that keeps its own fighting and lets Bannerhost do the walking. */
final class WolfGuard implements UnitAdapter<Wolf> {
    private final BannerhostApi.Walker<Wolf> walk = BannerhostApi.get().walker(2, 1.1, w -> w.isOrderedToSit() ? Component.literal("sitting") : null);
    @Override public boolean eligible(Wolf w) { return w.isTame() && !w.isBaby(); }
    @Override public UUID owner(Wolf w) { return w.getOwnerUUID(); }
    @Override public Set<net.minecraft.resources.ResourceLocation> orders(Wolf w) { return Set.of(MilitaryOrder.FOLLOW, MilitaryOrder.GUARD); }
    @Override public OrderStatus offer(Wolf w, MilitaryOrder o) { return walk.offer(w, o); }
    @Override public OrderStatus check(Wolf w, MilitaryOrder o) { return walk.check(w, o); }
    @Override public void release(Wolf w, MilitaryOrder o, Release why) { walk.release(w, o); }
}
