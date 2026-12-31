// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.api.RegisterUnitsEvent;
import com.kuroneko87.bannerhost.api.order.*;
import com.kuroneko87.bannerhost.api.unit.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Fox;
import net.neoforged.bus.api.IEventBus;

import java.util.*;

/** An adapter that does everything wrong on demand, and writes down what it is told. */
class Trickster implements UnitAdapter<Fox> {
    static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("bannerhost_tests", "fox");
    static void register(IEventBus bus) { bus.addListener((RegisterUnitsEvent e) -> {
        e.unit(ID, EntityType.FOX, new Trickster());
        // The same type again, and a later id: never used.
        e.unit(ResourceLocation.fromNamespaceAndPath("bannerhost_tests", "fox_too"), EntityType.FOX, new Trickster() { @Override public boolean eligible(Fox f) { intruder++; return super.eligible(f); } @Override public UUID owner(Fox f) { intruder++; return super.owner(f); } });
        try { e.unit(ID, EntityType.PIG, null); } catch (NullPointerException x) { refused++; }
        try { e.unit(ID, EntityType.FOX, new Trickster()); } catch (IllegalStateException x) { refused++; }
    }); }
    static int refused, intruder;
    static UUID owner; static boolean allowed; static Enlistment how;
    /** Fails in the method of this name. */
    static String broken; static boolean mute;
    /** Done once in the middle of the method of this name. */
    static final Map<String, Runnable> meanwhile = new HashMap<>();
    static CommandSeat seat; static final List<MilitaryOrder> offered = new ArrayList<>(), released = new ArrayList<>(); static final List<Release> why = new ArrayList<>(); static int checks;
    static void reset(UUID o) { owner = o; allowed = true; how = Enlistment.BY_HAND; broken = ""; mute = false; meanwhile.clear(); seat = new CommandSeat(); offered.clear(); released.clear(); why.clear(); checks = 0; }
    private static void at(String m) { var r = meanwhile.remove(m); if (r != null) r.run(); if (broken.equals(m) || broken.equals("everything")) throw new IllegalStateException("on purpose in " + m); }

    @Override public boolean eligible(Fox f) { at("eligible"); return true; }
    @Override public UUID owner(Fox f) { at("owner"); return owner; }
    @Override public boolean mayCommand(Fox f, ServerPlayer p, boolean lent) { at("mayCommand"); return allowed; }
    @Override public Enlistment enlistment() { at("enlistment"); return how; }
    @Override public Set<ResourceLocation> orders(Fox f) { at("orders"); return Set.of(MilitaryOrder.GUARD, MilitaryOrder.ATTACK); }
    // Takes the order first and fails afterwards: the worst moment.
    @Override public OrderStatus offer(Fox f, MilitaryOrder o) { offered.add(o); seat.take(o, f.level().getGameTime()); at("offer"); return mute ? null : OrderStatus.ACTIVE; }
    @Override public OrderStatus check(Fox f, MilitaryOrder o) { checks++; at("check"); return seat.renew(o, f.level().getGameTime()) ? OrderStatus.ACTIVE : OrderStatus.revoked(net.minecraft.network.chat.Component.literal("other")); }
    @Override public void release(Fox f, MilitaryOrder o, Release y) { released.add(o); why.add(y); at("release"); seat.leave(o); }
}
