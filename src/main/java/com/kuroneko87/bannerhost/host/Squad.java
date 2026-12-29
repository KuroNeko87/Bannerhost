// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.host;

import com.kuroneko87.bannerhost.military.Formation;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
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
    /** Given by the player, empty for just a number. */
    public String name = "";
    public static final int NAME = 20;

    /** What a squad goes on doing by itself. A patrol walks its route, a garrison keeps its posts around the place of its order. */
    public enum Duty { NONE, PATROL, GARRISON }
    public Duty duty = Duty.NONE;
    public static final int POINTS = 16;
    public final List<BlockPos> route = new ArrayList<>();
    public String routeDimension = "";
    /** Points are being added, the route is not walked yet. */
    public boolean planning;
    /** The point it goes to. */
    public int leg;

    /** Rights of other players over this squad alone. */
    public static final int ORDERS = 1, GEAR = 2, PROMOTE = 4, ALL = 7;
    public record Grant(String name, int bits) {}
    public final Map<UUID, Grant> rights = new LinkedHashMap<>();
    public boolean grants(UUID player, int right) { var g = rights.get(player); return g != null && (g.bits & right) != 0; }
    /** Where the squad looks while it stands guard, in degrees. */
    public float facing;

    // ---- not saved: where it is now ----
    /** The middle of the first row. */
    @Nullable Vec3 base; double fx, fz = 1;
    @Nullable String signature; @Nullable Vec3 placedAt; double placedX, placedZ; long placedTick, narrowUntil;
    List<Formation.Spot> spots = List.of(); final Map<UUID, Integer> places = new HashMap<>();
    long arrived, legSince, rounds;
    /** Resting at a point of the route. */
    public boolean arrived() { return arrived != 0; }

    Squad(UUID owner, int number) { this.owner = owner; this.number = number; }

    /** A new order: the soldiers line up again. */
    void ordered(Order o) { order = o; signature = null; if (o.kind() != Order.Kind.FOLLOW) base = null; }

    CompoundTag save() {
        var t = new CompoundTag();
        t.putUUID("Owner", owner); t.putInt("Number", number); t.putString("Formation", formation.name()); t.putBoolean("Hold", hold); t.put("Order", order.save()); t.putFloat("Facing", facing);
        t.putString("Name", name); t.putString("Duty", duty.name());
        if (!route.isEmpty()) { t.putLongArray("Route", route.stream().mapToLong(BlockPos::asLong).toArray()); t.putString("RouteDimension", routeDimension); t.putBoolean("Planning", planning); t.putInt("Leg", leg); }
        var list = new ListTag(); rights.forEach((u, g) -> { var x = new CompoundTag(); x.putUUID("Player", u); x.putString("Name", g.name); x.putInt("Rights", g.bits); list.add(x); }); t.put("Rights", list);
        return t;
    }
    static Squad load(CompoundTag t) {
        var q = new Squad(t.getUUID("Owner"), t.getInt("Number"));
        try { q.formation = Formation.valueOf(t.getString("Formation")); } catch (IllegalArgumentException ignored) {}
        q.hold = t.getBoolean("Hold"); q.order = Order.load(t.getCompound("Order")); q.facing = t.getFloat("Facing");
        q.name = t.getString("Name");
        try { q.duty = Duty.valueOf(t.getString("Duty")); } catch (IllegalArgumentException ignored) {}
        for (long x : t.getLongArray("Route")) q.route.add(BlockPos.of(x));
        q.routeDimension = t.getString("RouteDimension"); q.planning = t.getBoolean("Planning"); q.leg = q.route.isEmpty() ? 0 : Math.floorMod(t.getInt("Leg"), q.route.size());
        if (q.duty == Duty.PATROL && q.route.size() < 2) q.duty = Duty.NONE;
        for (var x : t.getList("Rights", Tag.TAG_COMPOUND)) { var c = (CompoundTag) x; q.rights.put(c.getUUID("Player"), new Grant(c.getString("Name"), c.getInt("Rights") & ALL)); }
        return q;
    }
}
