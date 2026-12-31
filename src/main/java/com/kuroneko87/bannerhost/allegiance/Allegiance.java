// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.allegiance;

import com.kuroneko87.bannerhost.soldier.Soldier;
import com.kuroneko87.bannerhost.host.HostStore;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import javax.annotation.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * The one place that answers "friend or foe". Every combat path asks here: melee, arrows, spells, healing,
 * area effects, summons, target selection and retaliation. Answers use stored ids only, never whether a
 * player is online.
 */
public final class Allegiance {
    private Allegiance() {}

    private static final Map<Set<String>, Stance> DIPLOMACY = new HashMap<>();
    private static final Map<String, String> PLAYER_FACTION = new HashMap<>();

    public static void setDiplomacy(String a, String b, Stance stance) { if (!a.equals(b)) DIPLOMACY.put(Set.of(a, b), stance); HostStore.touch(); }

    public static void setPlayerFaction(java.util.UUID player, @Nullable String faction) {
        if (faction == null) PLAYER_FACTION.remove("player:" + player); else PLAYER_FACTION.put("player:" + player, faction);
        HostStore.touch();
    }

    public static void clear() { DIPLOMACY.clear(); PLAYER_FACTION.clear(); }

    public static CompoundTag save() {
        var out = new CompoundTag();
        var list = new ListTag();
        DIPLOMACY.forEach((pair, stance) -> { var i = pair.iterator(); var t = new CompoundTag(); t.putString("A", i.next()); t.putString("B", i.next()); t.putString("Stance", stance.name()); list.add(t); });
        out.put("Diplomacy", list);
        var f = new CompoundTag();
        PLAYER_FACTION.forEach(f::putString);
        out.put("Factions", f);
        return out;
    }

    public static void load(CompoundTag in) {
        clear();
        for (var x : in.getList("Diplomacy", Tag.TAG_COMPOUND)) { var t = (CompoundTag) x; DIPLOMACY.put(Set.of(t.getString("A"), t.getString("B")), Stance.valueOf(t.getString("Stance"))); }
        var f = in.getCompound("Factions");
        for (var k : f.getAllKeys()) PLAYER_FACTION.put(k, f.getString(k));
    }

    /** True when this service has an opinion: a soldier, or something acting for one, is involved. */
    public static boolean concerns(@Nullable Entity a, @Nullable Entity b) {
        return principal(a) instanceof Soldier || principal(b) instanceof Soldier;
    }

    public static Stance stance(Entity from, Entity to) {
        var a = principal(from);
        var b = principal(to);
        if (a == b) return Stance.ALLY;
        String sa = side(a), sb = side(b);
        if (sa != null && sa.equals(sb)) return Stance.ALLY;
        // Whoever has an explicit opinion is heard, and the most peaceful counts.
        Stance said = sa != null && sb != null ? DIPLOMACY.get(Set.of(sa, sb)) : null;
        for (var x : Providers.about(a, b)) { var o = Providers.opinion(x, a, b); if (o != null && (said == null || o.compareTo(said) < 0)) said = o; }
        if (said != null) return said;
        if (sa != null && sb != null) return Stance.NEUTRAL;
        if (menace(a, b) != menace(b, a)) return Stance.ENEMY;
        return Stance.NEUTRAL;
    }

    /** A monster is an enemy at once. A neutral one, such as an enderman, only while it attacks this side. */
    private static boolean menace(@Nullable Entity e, @Nullable Entity to) {
        if (!(e instanceof Enemy)) return false;
        if (!(e instanceof NeutralMob) || !(e instanceof Mob m)) return true;
        var t = m.getTarget();
        return t != null && (t == to || side(t) != null && side(t).equals(side(to)));
    }

    /** Whether some mod protects the one from the other, whatever they think of each other. */
    public static boolean vetoed(Entity from, Entity to) {
        var a = principal(from); var b = principal(to);
        for (var x : Providers.about(a, b)) if (Providers.forbids(x, a, b)) return true;
        return false;
    }

    /** Line by line how the answer comes about, for /bannerhost why. */
    public static java.util.List<net.minecraft.network.chat.Component> why(Entity from, Entity to) {
        var out = new java.util.ArrayList<net.minecraft.network.chat.Component>(); var a = principal(from); var b = principal(to); String sa = side(a), sb = side(b);
        java.util.function.BiConsumer<String, Object[]> say = (k, x) -> out.add(net.minecraft.network.chat.Component.translatable("bannerhost.why." + k, x));
        if (a != from) say.accept("acts_for", new Object[]{from.getName(), a.getName()}); if (b != to) say.accept("acts_for", new Object[]{to.getName(), b.getName()});
        say.accept("side", new Object[]{a.getName(), sa == null ? "-" : sa}); say.accept("side", new Object[]{b.getName(), sb == null ? "-" : sb});
        if (a == b || sa != null && sa.equals(sb)) say.accept("same", new Object[0]);
        else {
            var d = sa != null && sb != null ? DIPLOMACY.get(Set.of(sa, sb)) : null; if (d != null) say.accept("diplomacy", new Object[]{name(d)});
            for (var x : Providers.about(a, b)) { var o = Providers.opinion(x, a, b); if (x.broken()) say.accept("broken", new Object[]{x.id.toString()}); else say.accept("provider", new Object[]{x.id.toString(), o == null ? "-" : name(o)}); }
        }
        for (var x : Providers.about(a, b)) if (Providers.forbids(x, a, b)) say.accept("veto", new Object[]{x.id.toString()});
        say.accept("result", new Object[]{a.getName(), b.getName(), name(stance(from, to)), net.minecraft.network.chat.Component.translatable("bannerhost.why." + (mayHarm(from, to) ? "may" : "may_not"))});
        return out;
    }
    private static net.minecraft.network.chat.Component name(Stance s) { return net.minecraft.network.chat.Component.translatable("bannerhost.stance." + s.name().toLowerCase(java.util.Locale.ROOT)); }

    /** Intentional or accidental harm. Neutral parties cannot be harmed by accident, only allies' orders change that. */
    public static boolean mayHarm(Entity from, Entity to) {
        var s = stance(from, to);
        if (s == Stance.ALLY || vetoed(from, to)) return false;
        if (s == Stance.ENEMY) return true;
        // Neutral soldiers may still answer an attack on themselves.
        return s == Stance.NEUTRAL && principal(from) instanceof Soldier me && me.isProvokedBy(principal(to));
    }

    public static boolean mayHelp(Entity from, Entity to) { return stance(from, to) == Stance.ALLY; }

    /** The same for two who both serve somebody. */
    public static boolean allied(Standing a, Standing b) {
        var x = a.side() == null ? null : PLAYER_FACTION.getOrDefault(a.side(), a.side()); var y = b.side() == null ? null : PLAYER_FACTION.getOrDefault(b.side(), b.side());
        return x != null && y != null && (x.equals(y) || DIPLOMACY.get(Set.of(x, y)) == Stance.ALLY);
    }

    @Nullable public static String side(@Nullable Entity e) {
        String side = null;
        if (e instanceof Soldier s) side = s.standing.side();
        else if (e instanceof Player p) side = "player:" + p.getUUID();
        else if (e instanceof OwnableEntity o && o.getOwnerUUID() != null) side = "player:" + o.getOwnerUUID();
        // Soldiers of other mods stand where whoever leads them stands.
        if (e != null && !(e instanceof Soldier) && !e.level().isClientSide) { var host = com.kuroneko87.bannerhost.host.HostStore.get(); if (host != null && !host.foreign.none() && e instanceof net.minecraft.world.entity.LivingEntity l) { var u = host.foreign.unit(l); if (u != null) side = "player:" + u.owner; } }
        if (side == null && !(e instanceof Soldier)) { var known = Providers.owner(e); if (known != null) side = "player:" + known; }
        return side == null ? null : PLAYER_FACTION.getOrDefault(side, side);
    }

    /** The player behind somebody, by the same rules as {@link #side}. */
    @Nullable public static java.util.UUID player(Entity of) {
        var e = principal(of);
        if (e instanceof Soldier s) return s.standing.faction == null ? s.standing.owner : null;
        if (e instanceof Player p) return p.getUUID();
        var host = e == null || e.level().isClientSide ? null : HostStore.get();
        if (host != null && !host.foreign.none() && e instanceof net.minecraft.world.entity.LivingEntity l) { var u = host.foreign.unit(l); if (u != null) return u.owner; }
        return e instanceof OwnableEntity o && o.getOwnerUUID() != null ? o.getOwnerUUID() : Providers.owner(e);
    }

    /** Who is really acting: the shooter of an arrow, the summoner of a summon. */
    @Nullable public static Entity principal(@Nullable Entity e) {
        for (int depth = 0; e != null && depth < 4; depth++) {
            Entity up = null;
            if (e instanceof OwnableEntity o && o.getOwnerUUID() != null && e.level() instanceof ServerLevel sl) {
                // Only soldiers are looked up as entities. A player owner is handled by id in side().
                up = sl.getEntity(o.getOwnerUUID()) instanceof Soldier s ? s : null;
            } else if (e instanceof TraceableEntity t) {
                up = t.getOwner();
            }
            if (up == null || up == e) return e;
            e = up;
        }
        return e;
    }
}
