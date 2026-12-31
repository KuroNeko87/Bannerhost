// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost_example;

import com.kuroneko87.bannerhost.api.RegisterUnitsEvent;
import com.kuroneko87.bannerhost.api.formation.FormationMember;
import com.kuroneko87.bannerhost.api.order.*;
import com.kuroneko87.bannerhost.api.unit.*;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.neoforged.bus.api.IEventBus;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/** Everything between the two mods. */
public final class ForBannerhost implements UnitAdapter<Mercenary>, PersonSource<Mercenary>, FormationMember<Mercenary>, Combatant<Mercenary>, UnitScreen<Mercenary>, MoraleMember<Mercenary> {
    public static final ResourceLocation MERCENARY = ResourceLocation.fromNamespaceAndPath(ExampleMod.ID, "mercenary"), WOLF = ResourceLocation.fromNamespaceAndPath(ExampleMod.ID, "wolf"),
            SUMMONED = ResourceLocation.fromNamespaceAndPath(ExampleMod.ID, "summoned"), TREATIES = ResourceLocation.fromNamespaceAndPath(ExampleMod.ID, "treaties");
    static void register(IEventBus bus) {
        bus.addListener((RegisterUnitsEvent e) -> { var a = new ForBannerhost(); e.unit(MERCENARY, Mercenary.TYPE.get(), a).person(a).formation(a).combat(a).screen(a).morale(a);
            var w = new WolfGuard(); e.unit(WOLF, EntityType.WOLF, w).formation(w);
            e.unit(SUMMONED, EntityType.SNOW_GOLEM, new Summons());
            e.allegiance(TREATIES, new Treaties()); });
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
    @Override public Set<ResourceLocation> orders(Mercenary m) { return m.medic ? Set.of(MilitaryOrder.FOLLOW, MilitaryOrder.GUARD) : Set.of(MilitaryOrder.FOLLOW, MilitaryOrder.GUARD, MilitaryOrder.ATTACK); }

    @Override public OrderStatus offer(Mercenary m, MilitaryOrder o) {
        offers++; LivingEntity foe = null;
        if (o.kind().equals(MilitaryOrder.ATTACK)) {
            foe = ((ServerLevel) m.level()).getEntity(o.target()) instanceof LivingEntity x ? x : null;
            if (foe == null || foe instanceof Mercenary x && Objects.equals(x.owner, m.owner)) return OrderStatus.rejected(Component.literal("a friend"));
        }
        seat(m).take(o, now(m)); SLOTS.remove(m); m.baton = null; m.setTarget(foe); m.errand = () -> to(m);
        return how(m);
    }
    /** His place in the ranks, or else where the order sends him. */
    @Nullable private static Vec3 to(Mercenary m) {
        var o = seat(m).order(now(m)); if (o == null) return null;
        if (SLOTS.containsKey(m)) return SLOTS.get(m);
        if (o.post() != null) return Vec3.atBottomCenterOf(o.post().pos());
        var leader = o.leader() == null ? null : m.level().getPlayerByUUID(o.leader());
        return leader == null || leader.distanceToSqr(m) < 16 ? null : leader.position();
    }
    private static final Map<Mercenary, Vec3> SLOTS = new WeakHashMap<>();
    @Nullable public static Vec3 slot(Mercenary m) { return SLOTS.get(m); }
    @Override public Shape shape(Mercenary m) { return new Shape(m.archer ? Role.RANGED : Role.MELEE, 1.5); }
    @Override public void place(Mercenary m, Vec3 at, Vec3 facing, boolean hold) { SLOTS.put(m, at); }
    @Override public void leave(Mercenary m) { SLOTS.remove(m); }
    @Override public LivingEntity target(Mercenary m) { return m.getTarget(); }
    private static OrderStatus how(Mercenary m) { return m.hungry ? OrderStatus.suspended(Component.literal("hungry")) : OrderStatus.ACTIVE; }

    @Override public OrderStatus check(Mercenary m, MilitaryOrder o) {
        if (m.errand == null || !seat(m).renew(o, now(m))) return OrderStatus.revoked(Component.literal("the baton said otherwise"));
        return o.kind().equals(MilitaryOrder.ATTACK) && (m.getTarget() == null || !m.getTarget().isAlive()) ? OrderStatus.DONE : how(m);
    }
    @Override public void release(Mercenary m, MilitaryOrder o, Release why) {
        if (!seat(m).leave(o) || m.errand == null) return; // an old message, or the baton has already taken him
        SLOTS.remove(m); m.errand = null; m.setTarget(null); m.getNavigation().stop();
    }

    /** His own simple courage: too much bad news, and he runs until somebody calls him. */
    @Override public void occasion(Mercenary m, Occasion what, float change) { heard.add(what); m.courage = what == Occasion.RALLIED ? 50 : Math.min(50, m.courage + change); }
    @Override public boolean fleeing(Mercenary m) { return m.courage < 0; }
    public static final List<Occasion> heard = new ArrayList<>();
    @Override public List<Component> lines(Mercenary m) { return List.of(Component.literal("Level " + m.level)); }
    @Override public boolean opensFor(Mercenary m, ServerPlayer p) { return p.getUUID().equals(m.owner); }
    /** A real mod would open a menu here. */
    @Override public void open(Mercenary m, ServerPlayer p) { opened++; p.closeContainer(); p.displayClientMessage(Component.literal("The contract of " + m.getName().getString()), true); }
    public static int opened;

    @Override public UUID personOf(Mercenary m) { return m.person; }
    @Override public Mercenary bodyOf(MinecraftServer s, UUID p) { return Mercenary.Company.find(p); }
    @Override public UnitState whereabouts(MinecraftServer s, UUID p) {
        return switch (Mercenary.Company.fate(p)) { case PACKED -> UnitState.PACKED; case WAITS_FOR_PRIEST -> UnitState.AWAITING_REVIVAL; case DEAD -> UnitState.PERMANENTLY_DEAD; case UNKNOWN -> UnitState.TEMPORARILY_UNAVAILABLE; };
    }
}
