// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.host;

import com.kuroneko87.bannerhost.allegiance.Standing;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

import java.util.UUID;

/**
 * What the host knows about one soldier while it may be unloaded. Standing and order belong here; the soldier
 * uses these very objects while it is loaded. Everything else is a copy for display, refreshed from the soldier.
 */
public final class RosterEntry {
    public enum State { ACTIVE, UNLOADED, MISSING, DEAD, DISMISSED }

    public final UUID id;
    public Standing standing = new Standing();
    public Order order = Order.FREE;

    public String name = "", type = "", dimension = "";
    /** The class in which he came to his first owner. Empty until a soldier of an older world has been seen. */
    public String origin = "";
    public BlockPos pos = BlockPos.ZERO;
    public State state = State.ACTIVE;
    public int experience;
    /** All he has ever learned, never spent. Decides his rank. */
    public int service;
    /** Number of the owner's squad, 0 for none. */
    public int squad;
    public float health, maxHealth;
    /** Since when he is dead or dismissed, in the time of the world. 0 if he is not, or if nobody has noticed yet. */
    public long gone;

    public RosterEntry(UUID id) { this.id = id; }

    public boolean alive() { return state != State.DEAD && state != State.DISMISSED; }

    /** @return whether anything a menu would show has changed */
    boolean refresh(Soldier s) {
        var p = s.blockPosition(); var d = s.level().dimension().location().toString(); var n = s.getName().getString(); var c = s.intendedClass().toString(); var from = s.origin == null ? "" : s.origin.toString();
        boolean same = from.equals(origin) && p.equals(pos) && d.equals(dimension) && n.equals(name) && c.equals(type) && experience == s.experience && service == s.service && health == s.getHealth() && maxHealth == s.getMaxHealth();
        pos = p.immutable(); dimension = d; name = n; type = c; origin = from; experience = s.experience; service = s.service; health = s.getHealth(); maxHealth = s.getMaxHealth();
        return !same;
    }

    CompoundTag save() {
        var t = new CompoundTag();
        t.putUUID("Id", id);
        var st = new CompoundTag(); standing.save(st); t.put("Standing", st);
        t.put("Order", order.save());
        t.putString("Name", name); t.putString("Class", type); t.putString("Origin", origin); t.putString("Dimension", dimension); t.putLong("Pos", pos.asLong());
        t.putString("State", state.name()); t.putInt("Experience", experience); t.putInt("Service", service); t.putFloat("Health", health); t.putFloat("MaxHealth", maxHealth); t.putInt("Squad", squad); if (gone != 0) t.putLong("Gone", gone);
        return t;
    }

    static RosterEntry load(CompoundTag t) {
        var e = new RosterEntry(t.getUUID("Id"));
        e.standing.load(t.getCompound("Standing"));
        e.order = Order.load(t.getCompound("Order"));
        e.name = t.getString("Name"); e.type = t.getString("Class"); e.origin = t.getString("Origin"); e.dimension = t.getString("Dimension"); e.pos = BlockPos.of(t.getLong("Pos"));
        try { e.state = State.valueOf(t.getString("State")); } catch (IllegalArgumentException x) { e.state = State.MISSING; }
        if (e.state == State.ACTIVE) e.state = State.UNLOADED; // nobody is loaded when the file is read
        e.experience = t.getInt("Experience"); e.service = t.getInt("Service"); e.health = t.getFloat("Health"); e.maxHealth = t.getFloat("MaxHealth"); e.squad = t.getInt("Squad"); e.gone = t.getLong("Gone");
        return e;
    }
}
