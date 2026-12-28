// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.host;

import com.kuroneko87.bannerhost.military.Formation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;

import java.util.*;

/**
 * One of a player's numbered squads. Who belongs to it is written in the roster. A soldier stands in the ranks
 * as long as his own order is the squad's order; anybody sent elsewhere rejoins with the squad's next order.
 */
public final class Squad {
    public static final int MOST = 8;

    public final UUID owner;
    public final int number;
    public Formation formation = Formation.LINE;
    /** Hold: fight only what comes close to one's own place. Otherwise the soldiers go for the enemy and return afterwards. */
    public boolean hold;
    public Order order = Order.FREE;
    /** Where the squad looks while it stands guard, in degrees. */
    public float facing;

    // ---- not saved: where it is now ----
    /** The middle of the first row. */
    @Nullable Vec3 base; double fx, fz = 1;
    @Nullable String signature; @Nullable Vec3 placedAt; double placedX, placedZ; long placedTick, narrowUntil;
    List<Formation.Spot> spots = List.of(); final Map<UUID, Integer> places = new HashMap<>();

    Squad(UUID owner, int number) { this.owner = owner; this.number = number; }

    /** A new order: the soldiers line up again. */
    void ordered(Order o) { order = o; signature = null; if (o.kind() != Order.Kind.FOLLOW) base = null; }

    CompoundTag save() {
        var t = new CompoundTag();
        t.putUUID("Owner", owner); t.putInt("Number", number); t.putString("Formation", formation.name()); t.putBoolean("Hold", hold); t.put("Order", order.save()); t.putFloat("Facing", facing);
        return t;
    }
    static Squad load(CompoundTag t) {
        var q = new Squad(t.getUUID("Owner"), t.getInt("Number"));
        try { q.formation = Formation.valueOf(t.getString("Formation")); } catch (IllegalArgumentException ignored) {}
        q.hold = t.getBoolean("Hold"); q.order = Order.load(t.getCompound("Order")); q.facing = t.getFloat("Facing");
        return q;
    }
}
