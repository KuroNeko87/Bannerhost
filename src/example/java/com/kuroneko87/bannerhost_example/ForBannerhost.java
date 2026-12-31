// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost_example;

import com.kuroneko87.bannerhost.api.RegisterUnitsEvent;
import com.kuroneko87.bannerhost.api.order.*;
import com.kuroneko87.bannerhost.api.unit.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.neoforged.bus.api.IEventBus;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/** Everything between the two mods. */
public final class ForBannerhost implements UnitAdapter<Mercenary>, PersonSource<Mercenary> {
    public static final ResourceLocation MERCENARY = ResourceLocation.fromNamespaceAndPath(ExampleMod.ID, "mercenary"), WOLF = ResourceLocation.fromNamespaceAndPath(ExampleMod.ID, "wolf");
    static void register(IEventBus bus) {
        bus.addListener((RegisterUnitsEvent e) -> { var a = new ForBannerhost(); e.unit(MERCENARY, Mercenary.TYPE.get(), a).person(a); e.unit(WOLF, EntityType.WOLF, new WolfGuard()); });
    }

    /** Players whom this mod itself lets command somebody of this owner, such as a team. */
    public static final Set<List<UUID>> TEAMS = new HashSet<>();
    /** The orders from Bannerhost. Never saved with the mercenary. Weak, so that nobody is kept in memory by it. */
    private static final Map<Mercenary, CommandSeat> SEATS = new WeakHashMap<>();
    private static CommandSeat seat(Mercenary m) { return SEATS.computeIfAbsent(m, x -> new CommandSeat()); }
    private static long now(Mercenary m) { return m.level().getGameTime(); }
    /** What he does for Bannerhost now, or null. */
    @Nullable public static MilitaryOrder order(Mercenary m) { return m.errand == null ? null : seat(m).order(now(m)); }
    /** How often he has been offered something. */
    public static int offers;

    @Override public boolean eligible(Mercenary m) { return m.owner != null && !m.civilian; }
    @Override public UUID owner(Mercenary m) { return m.owner; }
    @Override public boolean mayCommand(Mercenary m, ServerPlayer p, boolean lent) { return m.owner != null && (p.getUUID().equals(m.owner) || TEAMS.contains(List.of(m.owner, p.getUUID()))); }
    @Override public Set<ResourceLocation> orders(Mercenary m) { return m.medic ? Set.of(MilitaryOrder.GUARD) : Set.of(MilitaryOrder.GUARD, MilitaryOrder.ATTACK); }

    @Override public OrderStatus offer(Mercenary m, MilitaryOrder o) {
        offers++; LivingEntity foe = null;
        if (o.kind().equals(MilitaryOrder.ATTACK)) {
            foe = ((ServerLevel) m.level()).getEntity(o.target()) instanceof LivingEntity x ? x : null;
            if (foe == null || foe instanceof Mercenary x && Objects.equals(x.owner, m.owner)) return OrderStatus.rejected(Component.literal("a friend"));
        }
        seat(m).take(o, now(m)); m.baton = null; m.setTarget(foe); m.errand = () -> post(m);
        return how(m);
    }
    @Nullable private static BlockPos post(Mercenary m) { var o = seat(m).order(now(m)); return o == null || o.post() == null ? null : o.post().pos(); }
    private static OrderStatus how(Mercenary m) { return m.hungry ? OrderStatus.suspended(Component.literal("hungry")) : OrderStatus.ACTIVE; }

    @Override public OrderStatus check(Mercenary m, MilitaryOrder o) {
        if (m.errand == null || !seat(m).renew(o, now(m))) return OrderStatus.revoked(Component.literal("the baton said otherwise"));
        return o.kind().equals(MilitaryOrder.ATTACK) && (m.getTarget() == null || !m.getTarget().isAlive()) ? OrderStatus.DONE : how(m);
    }
    @Override public void release(Mercenary m, MilitaryOrder o, Release why) {
        if (!seat(m).leave(o) || m.errand == null) return; // an old message, or the baton has already taken him
        m.errand = null; m.setTarget(null); m.getNavigation().stop();
    }

    @Override public UUID personOf(Mercenary m) { return m.person; }
    @Override public Mercenary bodyOf(MinecraftServer s, UUID p) { return Mercenary.Company.find(p); }
    @Override public UnitState whereabouts(MinecraftServer s, UUID p) {
        return switch (Mercenary.Company.fate(p)) { case PACKED -> UnitState.PACKED; case WAITS_FOR_PRIEST -> UnitState.AWAITING_REVIVAL; case DEAD -> UnitState.PERMANENTLY_DEAD; case UNKNOWN -> UnitState.TEMPORARILY_UNAVAILABLE; };
    }
}
