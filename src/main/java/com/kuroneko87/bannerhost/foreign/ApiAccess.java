// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.foreign;

import com.kuroneko87.bannerhost.api.BannerhostApi;
import com.kuroneko87.bannerhost.api.unit.UnitView;
import com.kuroneko87.bannerhost.host.HostStore;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import javax.annotation.Nullable;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

/** What other mods get when they ask for Bannerhost. */
public final class ApiAccess implements BannerhostApi {
    @Nullable private static ForeignUnits units() {
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return null;
        if (!server.isSameThread()) throw new IllegalStateException("Bannerhost's API is for the server thread, not for " + Thread.currentThread().getName() + ". Use server.execute(...)");
        var host = HostStore.get();
        return host == null ? null : host.foreign;
    }

    @Override public Optional<UnitView> unit(LivingEntity e) { Objects.requireNonNull(e); var f = units(); return f == null ? Optional.empty() : Optional.ofNullable(f.unit(e)).map(f::view); }
    @Override public Optional<UnitView> unit(ResourceLocation adapter, UUID person) { var f = units(); return f == null ? Optional.empty() : Optional.ofNullable(f.unit(new Unit.Key(adapter, person))).map(f::view); }
    @Override @Nullable public Component enlist(ServerPlayer owner, LivingEntity e) { Objects.requireNonNull(owner); Objects.requireNonNull(e); var f = units(); return f == null ? Component.translatable("bannerhost.unit.absent") : f.enlist(owner, e); }
    @Override public void dismiss(ResourceLocation adapter, UUID person) { var f = units(); if (f != null) f.dismiss(new Unit.Key(adapter, person)); }
    @Override public void changed(ResourceLocation adapter, UUID person) { var f = units(); if (f != null) f.changed(new Unit.Key(adapter, person)); }
    @Override public com.kuroneko87.bannerhost.api.diplomacy.Relationship relationship(net.minecraft.world.entity.Entity a, net.minecraft.world.entity.Entity b) { units(); return com.kuroneko87.bannerhost.allegiance.Providers.outside(com.kuroneko87.bannerhost.allegiance.Allegiance.stance(a, b)); }
    @Override public Optional<UUID> serves(net.minecraft.world.entity.Entity e) { Objects.requireNonNull(e); units(); return Optional.ofNullable(com.kuroneko87.bannerhost.allegiance.Allegiance.player(e)); }
    @Override public boolean mayHarm(net.minecraft.world.entity.Entity a, net.minecraft.world.entity.Entity b) { units(); return com.kuroneko87.bannerhost.allegiance.Allegiance.mayHarm(a, b); }
    @Override public <T extends PathfinderMob> Walker<T> walker(int priority, double speed, Function<T, Component> hindrance) { return new March<>(priority, speed, Objects.requireNonNull(hindrance)); }
}
