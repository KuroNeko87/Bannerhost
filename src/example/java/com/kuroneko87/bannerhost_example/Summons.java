// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost_example;

import com.kuroneko87.bannerhost.api.BannerhostApi;
import com.kuroneko87.bannerhost.api.order.*;
import com.kuroneko87.bannerhost.api.unit.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.SnowGolem;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/** Creatures of a spell: in the army at once, never saved with it, and forgotten when they melt. */
public final class Summons implements UnitAdapter<SnowGolem> {
    private static final Map<SnowGolem, UUID> SUMMONERS = new WeakHashMap<>();
    private final BannerhostApi.Walker<SnowGolem> walk = BannerhostApi.get().walker(0, 1.2, g -> null);

    /** The spell. */
    @Nullable public static SnowGolem summon(ServerPlayer by) {
        var g = EntityType.SNOW_GOLEM.create(by.serverLevel()); if (g == null) return null;
        g.moveTo(by.position()); SUMMONERS.put(g, by.getUUID()); by.serverLevel().addFreshEntity(g);
        BannerhostApi.get().enlist(by, g); // the answer would say why not
        return g;
    }
    @Override public Enlistment enlistment() { return Enlistment.TEMPORARY; }
    @Override public boolean eligible(SnowGolem g) { return SUMMONERS.containsKey(g); }
    @Override public UUID owner(SnowGolem g) { return SUMMONERS.get(g); }
    @Override public Set<ResourceLocation> orders(SnowGolem g) { return Set.of(MilitaryOrder.FOLLOW, MilitaryOrder.GUARD); }
    @Override public OrderStatus offer(SnowGolem g, MilitaryOrder o) { return walk.offer(g, o); }
    @Override public OrderStatus check(SnowGolem g, MilitaryOrder o) { return walk.check(g, o); }
    @Override public void release(SnowGolem g, MilitaryOrder o, Release why) { walk.release(g, o); }
}
