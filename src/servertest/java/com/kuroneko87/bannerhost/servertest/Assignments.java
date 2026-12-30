// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.api.order.*;
import com.kuroneko87.bannerhost.api.unit.*;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Prototype of docs/api/ARCHITECTURE.md, to find out whether its rules hold: assignments on paper, command on loan, the
 * other mod as the only authority on its people. Bannerhost itself does not use it. It knows no mod, only adapters.
 */
final class Assignments {
    record Key(ResourceLocation adapter, UUID person) {}
    static final class Entry {
        final Key key; UUID owner; int squad; UnitState state = UnitState.ACTIVE; @Nullable UUID body; @Nullable GlobalPos place;
        /** The order that lasts, follow or guard. An attack only lies over it. */
        @Nullable MilitaryOrder standing; @Nullable MilitaryOrder now;
        /** Command is with Bannerhost. */
        boolean held;
        /** The mod took command back. Only a player's order asks for it again. */
        boolean revoked; @Nullable Component reason;
        Entry(Key k, UUID o) { key = k; owner = o; }
    }
    static final class Adapter<T extends LivingEntity> {
        final ResourceLocation id; final EntityType<T> type; final UnitAdapter<T> unit; @Nullable final PersonSource<T> person; int faults;
        Adapter(ResourceLocation i, EntityType<T> t, UnitAdapter<T> u, @Nullable PersonSource<T> p) { id = i; type = t; unit = u; person = p; }
        boolean on() { return faults < 3; }
    }
    enum Outcome { OBEYS, WAITS, REFUSED, CANNOT, NO_RIGHT, NOT_HERE }

    final Map<Key, Entry> entries = new LinkedHashMap<>();
    final Map<EntityType<?>, Adapter<?>> adapters = new HashMap<>();
    /** Squads that somebody lent: owner, number, to whom. */
    final Set<List<Object>> lent = new HashSet<>();
    private final Map<Key, LivingEntity> bodies = new HashMap<>();
    private final Set<LivingEntity> arriving = new LinkedHashSet<>();
    final MinecraftServer server;
    Assignments(MinecraftServer s) { server = s; }

    @SuppressWarnings("unchecked") private <T extends LivingEntity> Adapter<T> of(LivingEntity e) { var a = adapters.get(e.getType()); return a == null || !a.on() ? null : (Adapter<T>) a; }
    @SuppressWarnings("unchecked") private <T extends LivingEntity> Adapter<T> of(Key k) { for (var a : adapters.values()) if (a.id.equals(k.adapter) && a.on()) return (Adapter<T>) a; return null; }

    /** A mistake in somebody's adapter costs his units their orders, not the server its life. */
    private <R> R ask(Adapter<?> a, R otherwise, java.util.function.Supplier<R> question) {
        try { return question.get(); }
        catch (RuntimeException | LinkageError e) { if (++a.faults == 3) for (var x : entries.values()) if (x.key.adapter.equals(a.id)) { x.held = false; x.now = null; bodies.remove(x.key); } return otherwise; }
    }
    private void release(Entry e, Release why) {
        var b = bodies.get(e.key); Adapter<LivingEntity> a = of(e.key);
        if (e.held && b != null && a != null) ask(a, null, () -> { a.unit.release(b, why); return null; });
        e.held = false; e.now = null;
    }

    @Nullable Key key(LivingEntity u) { Adapter<LivingEntity> a = of(u); if (a == null) return null; var id = a.person == null ? u.getUUID() : ask(a, null, () -> a.person.personOf(u)); return id == null ? null : new Key(a.id, id); }
    @Nullable Entry entry(LivingEntity u) { var k = key(u); return k == null ? null : entries.get(k); }
    boolean active(LivingEntity u) { var k = key(u); return k != null && bodies.get(k) == u && entries.containsKey(k); }
    /** As the player sees it. What is saved stays as it is. */
    UnitState state(Entry e) { return of(e.key) == null ? UnitState.TEMPORARILY_UNAVAILABLE : e.state; }

    // ---- taken in and let go ----

    boolean enlist(ServerPlayer p, LivingEntity u, int squad) {
        Adapter<LivingEntity> a = of(u); var k = key(u);
        if (k == null || !ask(a, false, () -> a.unit.eligible(u)) || !p.getUUID().equals(ask(a, null, () -> a.unit.owner(u))) || !ask(a, false, () -> a.unit.mayCommand(u, p, false)) || !counts(a, k, u)) return false;
        var old = entries.get(k); if (old != null && old.owner.equals(p.getUUID()) && old.state != UnitState.DISMISSED && old.state != UnitState.PERMANENTLY_DEAD) { old.squad = squad; return true; }
        var e = new Entry(k, p.getUUID()); e.squad = squad; entries.put(k, e); begin(e, u); return true;
    }
    void dismiss(Key k) { var e = entries.get(k); release(e, Release.DISCHARGED); bodies.remove(k); entries.remove(k); }
    private boolean counts(Adapter<LivingEntity> a, Key k, LivingEntity u) { return a.person == null || ask(a, null, () -> a.person.bodyOf(server, k.person)) == u; }
    private void begin(Entry e, LivingEntity u) { e.state = UnitState.ACTIVE; e.body = u.getUUID(); e.place = GlobalPos.of(u.level().dimension(), u.blockPosition()); bodies.put(e.key, u); }

    /** Everybody who says he is somebody on the roster. The mod decides whether he is, and whose. */
    private void meet(LivingEntity u) {
        Adapter<LivingEntity> a = of(u); var k = key(u); var e = k == null ? null : entries.get(k);
        if (e == null || e.state == UnitState.PERMANENTLY_DEAD || !counts(a, k, u)) return;
        if (!e.owner.equals(ask(a, null, () -> a.unit.owner(u)))) { sold(e); return; } // whoever has him now takes him in himself
        if (bodies.get(k) == u) return; // taken in at the moment he came. To offer the order again would take him from whoever spoke since
        var other = bodies.get(k); if (other != null && other != u) release(e, Release.NOT_THE_ONE);
        // The order lasts through sleep. Whoever was packed or had fallen comes back without.
        if (e.state != UnitState.ACTIVE && e.state != UnitState.UNLOADED) e.standing = null;
        begin(e, u);
        if (e.standing != null && !e.revoked) offer(e, u, e.standing);
    }

    // ---- orders ----

    private OrderStatus offer(Entry e, LivingEntity u, MilitaryOrder o) {
        Adapter<LivingEntity> a = of(u);
        var s = ask(a, OrderStatus.failed(Component.literal("error")), () -> a.unit.offer(u, o));
        switch (s.state()) { case ACTIVE, SUSPENDED -> { e.held = true; e.now = o; e.revoked = false; e.reason = s.reason(); if (!o.kind().equals(MilitaryOrder.ATTACK)) e.standing = o; } case DONE -> {} default -> e.reason = s.reason(); }
        return s;
    }
    /** @param by null for duties, which have no rights to prove but must not take back what the mod took */
    Outcome order(@Nullable ServerPlayer by, Key k, MilitaryOrder o) {
        var e = entries.get(k); var u = bodies.get(k); Adapter<LivingEntity> a = of(k);
        if (e == null) return Outcome.NO_RIGHT;
        if (a == null || u == null || !u.isAlive()) return Outcome.NOT_HERE;
        if (!e.owner.equals(ask(a, null, () -> a.unit.owner(u)))) { sold(e); return Outcome.NO_RIGHT; }
        if (by != null) {
            boolean own = by.getUUID().equals(e.owner), borrowed = e.squad > 0 && lent.contains(List.of(e.owner, e.squad, by.getUUID()));
            if (!own && !borrowed || !ask(a, false, () -> a.unit.mayCommand(u, by, borrowed))) return Outcome.NO_RIGHT;
        } else if (e.revoked) return Outcome.REFUSED;
        if (!ask(a, false, () -> a.unit.eligible(u))) return Outcome.WAITS;
        if (!ask(a, Set.<ResourceLocation>of(), () -> a.unit.orders(u)).contains(o.kind())) return Outcome.CANNOT;
        return switch (offer(e, u, o).state()) { case ACTIVE, DONE -> Outcome.OBEYS; case SUSPENDED -> Outcome.WAITS; default -> Outcome.REFUSED; };
    }
    private void sold(Entry e) { release(e, Release.NEW_OWNER); bodies.remove(e.key); entries.remove(e.key); }

    // ---- the world ----

    void joined(LivingEntity u) { if (adapters.containsKey(u.getType())) arriving.add(u); }
    void left(LivingEntity u) {
        arriving.remove(u); var k = key(u); if (k == null || bodies.get(k) != u) return;
        var e = entries.get(k); Adapter<LivingEntity> a = of(k); bodies.remove(k); e.held = false; e.now = null; e.place = GlobalPos.of(u.level().dimension(), u.blockPosition());
        var why = u.getRemovalReason();
        if (why == null || why.shouldSave() || why == Entity.RemovalReason.CHANGED_DIMENSION) e.state = UnitState.UNLOADED;
        else if (a.person != null) e.state = where(a, e);
        else if (why == Entity.RemovalReason.KILLED) dead(e); else entries.remove(k);
    }
    private UnitState where(Adapter<LivingEntity> a, Entry e) { var s = ask(a, UnitState.TEMPORARILY_UNAVAILABLE, () -> a.person.whereabouts(server, e.key.person)); if (s == UnitState.PERMANENTLY_DEAD) dead(e); return s == UnitState.ACTIVE || s == UnitState.DISMISSED ? UnitState.TEMPORARILY_UNAVAILABLE : s; }
    private static void dead(Entry e) { e.state = UnitState.PERMANENTLY_DEAD; e.squad = 0; e.standing = null; }
    /** The owner opens the army screen. */
    void look() { for (var e : entries.values()) { Adapter<LivingEntity> a = of(e.key); if (a != null && a.person != null && !bodies.containsKey(e.key) && e.state != UnitState.PERMANENTLY_DEAD && e.state != UnitState.UNLOADED) e.state = where(a, e); } }

    void tick(boolean second) {
        for (var u : List.copyOf(arriving)) { arriving.remove(u); if (((ServerLevel) u.level()).getEntity(u.getUUID()) == u) meet(u); } // only who is really there
        if (!second) return;
        for (var e : List.copyOf(entries.values())) {
            var u = bodies.get(e.key); Adapter<LivingEntity> a = of(e.key); if (a == null) continue;
            if (a.person != null) { // the mod may have changed its mind about the body
                var b = ask(a, null, () -> a.person.bodyOf(server, e.key.person));
                if (b != u && b != null && b.isAlive()) { meet(b); continue; }
            }
            if (u == null || !u.isAlive()) continue;
            if (!e.owner.equals(ask(a, null, () -> a.unit.owner(u)))) { sold(e); continue; }
            if (!ask(a, false, () -> a.unit.eligible(u))) { release(e, Release.NO_ORDER); e.reason = Component.literal("not fit for duty"); continue; }
            if (!e.held) { if (e.standing != null && !e.revoked) offer(e, u, e.standing); continue; }
            var o = e.now; var s = ask(a, OrderStatus.failed(Component.literal("error")), () -> a.unit.check(u, o)); e.reason = s.reason();
            switch (s.state()) {
                case ACTIVE, SUSPENDED -> {}
                case REVOKED -> { e.held = false; e.now = null; e.revoked = true; }
                default -> { e.now = null; if (o == e.standing) e.standing = null; if (e.standing != null) offer(e, u, e.standing); else release(e, Release.NO_ORDER); }
            }
        }
    }
    void stop() { for (var e : entries.values()) release(e, Release.SHUT_DOWN); }

    // ---- saved: only what Bannerhost itself has decided, and what it saw last ----

    CompoundTag save() {
        var list = new ListTag();
        for (var e : entries.values()) {
            var t = new CompoundTag(); t.putString("Adapter", e.key.adapter.toString()); t.putUUID("Person", e.key.person); t.putUUID("Owner", e.owner); t.putInt("Squad", e.squad); t.putString("State", e.state.name()); t.putBoolean("Revoked", e.revoked);
            if (e.body != null) t.putUUID("Body", e.body); if (e.place != null) t.put("Place", GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, e.place).getOrThrow());
            if (e.standing != null) { t.putString("Order", e.standing.kind().toString()); if (e.standing.post() != null) t.put("Post", GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, e.standing.post()).getOrThrow()); if (e.standing.leader() != null) t.putUUID("Leader", e.standing.leader()); }
            list.add(t);
        }
        var out = new CompoundTag(); out.putInt("Format", 1); out.put("Units", list); return out;
    }
    void load(CompoundTag in) {
        for (var x : in.getList("Units", Tag.TAG_COMPOUND)) {
            var t = (CompoundTag) x; var id = ResourceLocation.tryParse(t.getString("Adapter")); if (id == null || !t.hasUUID("Person") || !t.hasUUID("Owner")) continue;
            var e = new Entry(new Key(id, t.getUUID("Person")), t.getUUID("Owner")); e.squad = t.getInt("Squad"); e.revoked = t.getBoolean("Revoked");
            try { e.state = UnitState.valueOf(t.getString("State")); } catch (IllegalArgumentException y) { e.state = UnitState.TEMPORARILY_UNAVAILABLE; } // from a newer version
            if (e.state == UnitState.ACTIVE) e.state = UnitState.UNLOADED;
            if (t.hasUUID("Body")) e.body = t.getUUID("Body"); if (t.contains("Place")) e.place = GlobalPos.CODEC.parse(NbtOps.INSTANCE, t.get("Place")).result().orElse(null);
            var kind = ResourceLocation.tryParse(t.getString("Order"));
            if (t.contains("Order") && kind != null) e.standing = new MilitaryOrder(UUID.randomUUID(), kind, MilitaryOrder.Urgency.COMMAND, null, t.hasUUID("Leader") ? t.getUUID("Leader") : null, t.contains("Post") ? GlobalPos.CODEC.parse(NbtOps.INSTANCE, t.get("Post")).result().orElse(null) : null, null);
            entries.put(e.key, e);
        }
    }
}
