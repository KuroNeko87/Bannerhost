// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.api.*;
import com.kuroneko87.bannerhost.api.formation.FormationMember;
import com.kuroneko87.bannerhost.api.order.*;
import com.kuroneko87.bannerhost.api.unit.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;

import java.util.*;

/** Somebody who needs twice as much room as a soldier, walks with the ready-made walker, and cannot be sent to attack. */
final class Giant implements UnitAdapter<IronGolem>, FormationMember<IronGolem> {
    static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("bannerhost_tests", "giant");
    static UUID owner; private final BannerhostApi.Walker<IronGolem> walk = BannerhostApi.get().walker(0, 1, g -> null);
    static void register(IEventBus bus) { bus.addListener((RegisterUnitsEvent e) -> { var g = new Giant(); e.unit(ID, EntityType.IRON_GOLEM, g).formation(g); }); }
    @Override public boolean eligible(IronGolem g) { return true; }
    @Override public UUID owner(IronGolem g) { return owner; }
    @Override public Set<ResourceLocation> orders(IronGolem g) { return Set.of(MilitaryOrder.FOLLOW, MilitaryOrder.GUARD); }
    @Override public OrderStatus offer(IronGolem g, MilitaryOrder o) { return walk.offer(g, o); }
    @Override public OrderStatus check(IronGolem g, MilitaryOrder o) { return walk.check(g, o); }
    @Override public void release(IronGolem g, MilitaryOrder o, Release y) { walk.release(g, o); }
    @Override public Shape shape(IronGolem g) { return new Shape(Role.MELEE, 3); }
    @Override public void place(IronGolem g, Vec3 at, Vec3 facing, boolean hold) { walk.place(g, at, facing, hold); }
    @Override public void leave(IronGolem g) { walk.leave(g); }
}
