// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.api.unit.*;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Prototype of the lifecycle contract in docs/api/UNIT_IDENTITY.md, to find out whether its rules hold. It knows ids only,
 * neither entities nor any mod. Bannerhost itself does not use it.
 */
final class UnitLedger {
    record Key(ResourceLocation adapter, UUID unit) {}
    static final class Entry {
        final Key key; int incarnation; UnitState state = UnitState.ACTIVE; @Nullable UUID body, owner; int squad;
        /** Private to the owner. */
        @Nullable CompoundTag order; @Nullable GlobalPos place;
        /** The person's own story. */
        int packed, revived; long suspendedAt;
        Entry(Key k) { key = k; }
        UnitTicket ticket() { return new UnitTicket(key.unit, incarnation); }
    }
    /** @param refusal null if accepted. @param ticket what the body has to keep from now on */
    record Answer(@Nullable Refusal refusal, @Nullable UnitTicket ticket, boolean sameOwner) {}

    final Map<Key, Entry> entries = new LinkedHashMap<>();
    /** Bodies in the world now. A suspended unit has none, even if its old body is still falling over. */
    final Map<Key, UUID> live = new HashMap<>();
    /** Adapters that are there and switched on. */
    final Set<ResourceLocation> adapters = new HashSet<>();

    UnitState state(Key k) { var e = entries.get(k); return !adapters.contains(k.adapter) && e.state != UnitState.DISMISSED && e.state != UnitState.PERMANENTLY_DEAD ? UnitState.TEMPORARILY_UNAVAILABLE : e.state; }

    /** Taken in by hand. The mod's own ticket is respected if nobody has it yet. */
    Answer enlist(ResourceLocation adapter, @Nullable UnitTicket theirs, UUID body, UUID owner, GlobalPos at) {
        if (theirs != null) {
            var old = entries.get(new Key(adapter, theirs.unitId()));
            if (old != null && old.state != UnitState.DISMISSED) return claim(adapter, theirs, body, owner, at);
            if (old != null && theirs.incarnation() < old.incarnation) return new Answer(Refusal.STALE, null, false);
        }
        var e = new Entry(new Key(adapter, theirs == null ? UUID.randomUUID() : theirs.unitId()));
        e.incarnation = theirs == null ? 0 : theirs.incarnation(); e.owner = owner;
        var before = entries.put(e.key, e); if (before != null) { e.packed = before.packed; e.revived = before.revived; } // let go and taken in again: still the same person
        begin(e, body, at);
        return new Answer(null, e.ticket(), false);
    }

    /** The rules. Changes nothing. */
    @Nullable Refusal examine(ResourceLocation adapter, UnitTicket t, @Nullable UUID body) {
        var e = entries.get(new Key(adapter, t.unitId()));
        if (e == null) return null;
        var there = live.get(e.key); boolean same = body != null && body.equals(e.body);
        if (there != null) return there.equals(body) ? null : Refusal.DUPLICATE;
        return switch (e.state) {
            case DISMISSED -> Refusal.DISMISSED;
            // The same body with the newest ticket: the world was saved before his death and the game crashed after it.
            case PERMANENTLY_DEAD -> same && t.incarnation() == e.incarnation ? null : Refusal.PERMANENTLY_DEAD;
            case ACTIVE, UNLOADED -> same ? null : t.incarnation() > e.incarnation ? null : t.incarnation() < e.incarnation ? Refusal.STALE : Refusal.UNCERTAIN;
            // The same body although he is said to have left it: that never reached the disk.
            default -> same || t.incarnation() >= e.incarnation ? null : Refusal.STALE;
        };
    }

    /** Somebody with a ticket has appeared in the world. Null if he is not on the roster at all. */
    @Nullable Answer claim(ResourceLocation adapter, UnitTicket t, UUID body, @Nullable UUID owner, GlobalPos at) {
        var e = entries.get(new Key(adapter, t.unitId()));
        if (e == null) return null;
        var no = examine(adapter, t, body);
        if (no == null && owner == null) no = Refusal.NOT_ELIGIBLE;
        if (no != null) return new Answer(no, null, false);
        boolean back = e.state.suspended();
        if (e.state == UnitState.AWAITING_REVIVAL && !body.equals(e.body)) e.revived++;
        // His old body is up again after all. The ticket that was meant for the item must not be worth anything any more.
        e.incarnation = back && body.equals(e.body) ? Math.max(e.incarnation, t.incarnation()) + 1 : Math.max(e.incarnation, t.incarnation());
        boolean same = owner.equals(e.owner);
        if (!same) handOver(e, owner);
        begin(e, body, at);
        return new Answer(null, e.ticket(), same);
    }
    private void begin(Entry e, UUID body, GlobalPos at) { e.state = UnitState.ACTIVE; e.body = body; e.place = at; live.put(e.key, body); }

    /** Nothing the old owner arranged, knew or allowed goes along. */
    private static void handOver(Entry e, UUID owner) { e.owner = owner; e.squad = 0; e.order = null; e.place = null; }
    /** @return whether it is somebody else */
    boolean owner(Key k, UUID now) { var e = entries.get(k); if (now.equals(e.owner)) return false; handOver(e, now); return true; }

    @Nullable UnitTicket suspend(Key k, Suspension why, long time) {
        var e = entries.get(k);
        if (e == null || live.remove(k) == null) return null;
        e.incarnation++; e.suspendedAt = time; e.order = null;
        e.state = switch (why) { case PACKED -> UnitState.PACKED; case AWAITING_REVIVAL -> UnitState.AWAITING_REVIVAL; case UNAVAILABLE -> UnitState.TEMPORARILY_UNAVAILABLE; };
        if (why == Suspension.PACKED) e.packed++;
        return e.ticket();
    }

    /** Its chunk went to sleep, or it goes to another dimension. */
    void asleep(Key k, UUID body, GlobalPos at) { if (live.remove(k, body)) { var e = entries.get(k); e.state = UnitState.UNLOADED; e.place = at; } }
    void removed(Key k, UUID body, Fate fate) {
        if (!live.remove(k, body)) return; // suspended before, or never accepted
        var e = entries.get(k);
        switch (fate) { case PERMANENTLY_DEAD -> dead(e); case UNKNOWN -> { e.state = UnitState.TEMPORARILY_UNAVAILABLE; e.order = null; } case FORGOTTEN -> entries.remove(k); }
    }
    /** Its place was looked at while it was awake anyway, and it is not there. It is not dead, but no longer keeps others out. */
    void missing(Key k) { var e = entries.get(k); if (e.state == UnitState.UNLOADED) e.state = UnitState.TEMPORARILY_UNAVAILABLE; }
    void lost(Key k) { var e = entries.get(k); if (e != null && e.state.suspended()) dead(e); }
    void dismiss(Key k) { var e = entries.get(k); live.remove(k); e.state = UnitState.DISMISSED; e.squad = 0; e.order = null; }
    private static void dead(Entry e) { e.state = UnitState.PERMANENTLY_DEAD; e.order = null; e.squad = 0; }

    // ---- saved ----

    CompoundTag save() {
        var list = new ListTag();
        for (var e : entries.values()) {
            var t = new CompoundTag(); t.putString("Adapter", e.key.adapter.toString()); t.putUUID("Unit", e.key.unit); t.putInt("Incarnation", e.incarnation); t.putString("State", e.state.name());
            if (e.body != null) t.putUUID("Body", e.body); if (e.owner != null) t.putUUID("Owner", e.owner); t.putInt("Squad", e.squad);
            if (e.order != null) t.put("Order", e.order.copy()); if (e.place != null) t.put("Place", GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, e.place).getOrThrow());
            t.putInt("Packed", e.packed); t.putInt("Revived", e.revived); t.putLong("SuspendedAt", e.suspendedAt);
            list.add(t);
        }
        var out = new CompoundTag(); out.putInt("Format", 1); out.put("Units", list); return out;
    }
    static UnitLedger load(CompoundTag in) {
        var l = new UnitLedger();
        for (var x : in.getList("Units", Tag.TAG_COMPOUND)) {
            var t = (CompoundTag) x; var e = new Entry(new Key(ResourceLocation.parse(t.getString("Adapter")), t.getUUID("Unit"))); e.incarnation = t.getInt("Incarnation");
            try { e.state = UnitState.valueOf(t.getString("State")); } catch (IllegalArgumentException y) { e.state = UnitState.TEMPORARILY_UNAVAILABLE; } // from a newer version
            if (e.state == UnitState.ACTIVE) e.state = UnitState.UNLOADED; // nobody is loaded when the file is read
            if (t.hasUUID("Body")) e.body = t.getUUID("Body"); if (t.hasUUID("Owner")) e.owner = t.getUUID("Owner"); e.squad = t.getInt("Squad");
            if (t.contains("Order")) e.order = t.getCompound("Order"); if (t.contains("Place")) e.place = GlobalPos.CODEC.parse(NbtOps.INSTANCE, t.get("Place")).result().orElse(null);
            e.packed = t.getInt("Packed"); e.revived = t.getInt("Revived"); e.suspendedAt = t.getLong("SuspendedAt");
            l.entries.put(e.key, e);
        }
        return l;
    }
}
