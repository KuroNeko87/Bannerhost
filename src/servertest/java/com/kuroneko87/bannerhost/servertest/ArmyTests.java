// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.Config;
import com.kuroneko87.bannerhost.host.*;
import com.kuroneko87.bannerhost.menu.*;
import com.kuroneko87.bannerhost.military.Formation;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;

import java.util.*;

import static com.kuroneko87.bannerhost.servertest.HostTests.*;
import static com.kuroneko87.bannerhost.servertest.PhaseOneTests.*;
import static com.kuroneko87.bannerhost.servertest.ServerTests.*;
import static com.kuroneko87.bannerhost.servertest.SquadTests.*;

/** Fear of going back, patrols, garrisons, names, the army screen and rights over single squads. */
final class ArmyTests {
    static final List<Integer> LEGS = new ArrayList<>(); static Soldier s; static boolean flag; static double close; static int count; static Map<UUID, BlockPos> posts = Map.of(); static ServerPlayer other;
    static final Set<String> STRANGERS = new TreeSet<>();
    /** Who else is about. Some mods bring people of their own into any world. */
    static void strangers() { for (var e : level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, s.getBoundingBox().inflate(40), e -> e != s && !(e instanceof ServerPlayer) && !MoraleTests.foes.contains(e))) STRANGERS.add(e.getType().toShortString() + " " + com.kuroneko87.bannerhost.allegiance.Allegiance.stance(s, e) + " at " + e.blockPosition().subtract(at).toShortString()); }
    static final BlockPos FAR = new BlockPos(3008, 0, 3008);

    static List<Soldier> group(int n, double x, double z) { var out = new ArrayList<Soldier>(); for (int i = 0; i < n; i++) out.add(mine(x + i % 4, z - i / 4, Order.FREE)); return out; }
    static void horn(ServerPlayer x) { x.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, item("bannerhost:command_horn")); }
    static double from(Soldier a, BlockPos b) { return Math.sqrt(b.distToCenterSqr(a.position())); }
    static void watch() { var q = squad(1); if (q.duty == Squad.Duty.PATROL && first.stream().allMatch(a -> from(a, q.order.pos()) < 7) && (LEGS.isEmpty() || LEGS.get(LEGS.size() - 1) != q.leg)) LEGS.add(q.leg); }
    static Map<UUID, BlockPos> posts(List<Soldier> all) { var out = new HashMap<UUID, BlockPos>(); for (var a : all) out.put(a.soldierId, a.order.pos()); return out; }
    static boolean posted(List<Soldier> all, BlockPos middle) { var set = new HashSet<BlockPos>(); return all.stream().allMatch(a -> a.order.kind() == Order.Kind.GUARD && set.add(a.order.pos()) && from(a, a.order.pos()) < 2.2 && a.order.pos().distSqr(middle) <= 13 * 13); }
    static ArmyMenu open(ServerPlayer x) { x.closeContainer(); ArmyMenu.open(x); return (ArmyMenu) x.containerMenu; }
    static final UUID NOBODY = new UUID(0, 0);

    static void add(Script t) {
        t.section("fear of going back").run(() -> { at = nextSite(); leave(p); p = enter("Marshal", 0); horn(p); go(level, at.offset(0, 0, -40)); s = MoraleTests.man("recruit", "minecraft:iron_sword", null, 0, 0); s.guardHere(); MoraleTests.scare(5, 4); s.morale.change(-30); }).until(100, () -> s.morale.fleeing())
         .until(600, () -> !s.morale.fleeing()).run(() -> { close = 99; count = 0; });
        for (int i = 0; i < 60; i++) t.pause(10).run(() -> { strangers(); close = Math.min(close, MoraleTests.foes.stream().mapToDouble(e -> e.distanceTo(s)).min().orElse(99)); if (s.morale.fleeing()) count++; });
        t.check("he does not go back while they are there", () -> close > 10 && count == 0 && s.morale.afraid(), () -> "nearest " + Math.round(close) + ", fleeing " + count + " times, at " + s.blockPosition().subtract(at).toShortString() + ", strangers " + STRANGERS.stream().limit(12).toList())
         .run(() -> MoraleTests.foes.forEach(Entity::discard)).until(500, () -> from(s, at) < 2.2).check("and returns to his post when they are gone", () -> from(s, at) < 2.2 && !s.morale.afraid(), () -> s.blockPosition().subtract(at).toShortString())
         .run(() -> { MoraleTests.scare(5, 4); s.morale.change(-60); }).until(100, () -> s.morale.fleeing()).until(600, () -> !s.morale.fleeing()).pause(5).run(() -> { flag = s.morale.afraid(); go(level, s.blockPosition().offset(2, 0, 0)); Command.follow(p); })
         .check("a new order counts more", () -> flag && !s.morale.afraid(), () -> flag).run(() -> { MoraleTests.foes.forEach(Entity::discard); s.discard(); });

        t.section("patrol").run(() -> { at = nextSite(); go(level, at); look(0); first.clear(); first.addAll(group(5, -2, -3)); LEGS.clear(); ServerTests.tweak(Config.PATROL_REST, 1); }).pause(5)
         .run(() -> { Command.assign(p, 1); Command.selectNone(p); Command.select(p, 1); Command.rename(p, 1, "  \u00a7cVan\nguard of the northern gate"); })
         .check("a squad has a name, cleaned and not too long", () -> squad(1).name.equals("Vanguard of the nort"), () -> "'" + squad(1).name + "'")
         .run(() -> { Command.selectNone(p); Command.quick(p, 1); flag = Command.selected(p, 1); Command.quick(p, 1); }).check("a quick key selects a squad and lets it go", () -> flag && !Command.selected(p, 1), () -> flag)
         .run(() -> { Command.quick(p, 1); p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY); Command.quick(p, 1); horn(p); }).check("but only with the horn in hand", () -> Command.selected(p, 1), () -> "")
         .check("without a route nobody walks", () -> !Command.hasRoute(p) && Command.patrol(p) == 0, () -> squad(1).duty)
         .check("points are added one by one, none too far", () -> Command.point(p, at.offset(0, 0, 8)) == 1 && Command.point(p, at.offset(14, 0, 8)) == 2 && Command.point(p, at.offset(14, 0, -8)) == 3 && Command.point(p, at.offset(100, 0, 0)) == -1 && squad(1).route.size() == 3, () -> squad(1).route)
         .check("they set out", () -> Command.patrol(p) == 5 && squad(1).duty == Squad.Duty.PATROL && !squad(1).planning, () -> squad(1).duty);
        for (int i = 0; i < 1600; i++) t.run(ArmyTests::watch).until(1, () -> LEGS.size() >= 5);
        t.check("they walk the whole route again and again", () -> LEGS.size() >= 5 && LEGS.get(1) == (LEGS.get(0) + 1) % 3 && LEGS.get(2) == (LEGS.get(1) + 1) % 3 && LEGS.get(3).equals(LEGS.get(0)), () -> LEGS)
         .run(() -> { foe = dummy(at, 7, 4); foe.setHealth(12); LEGS.clear(); }).until(900, () -> !foe.isAlive()).check("they fight what they meet", () -> !foe.isAlive(), () -> foe.getHealth());
        for (int i = 0; i < 900; i++) t.run(ArmyTests::watch).until(1, () -> LEGS.size() >= 3);
        t.check("and go on afterwards", () -> LEGS.size() >= 3 && squad(1).duty == Squad.Duty.PATROL, () -> LEGS)
         .run(() -> { go(level, first.get(0).blockPosition()); count = Command.regroup(p); }).check("regroup does not end it", () -> count == 5 && squad(1).duty == Squad.Duty.PATROL, () -> squad(1).duty)
         .run(() -> { first.get(0).guardHere(); }).pause(45).check("one who was sent away joins in again", () -> first.get(0).order.equals(squad(1).order), () -> first.get(0).order)
         .run(() -> { squad(1).route.add(2, FAR); LEGS.clear(); }); // asleep
        for (int i = 0; i < 1200; i++) t.run(ArmyTests::watch).until(1, () -> LEGS.size() >= 4);
        t.check("a point in a sleeping chunk is left out", () -> LEGS.size() >= 4 && !LEGS.contains(2), () -> LEGS)
         .run(() -> { go(level, first.get(0).blockPosition()); Command.guard(p); }).check("another order ends it, the route is kept", () -> squad(1).duty == Squad.Duty.NONE && squad(1).route.size() == 4, () -> squad(1).duty)
         .run(() -> { squad(1).route.clear(); ServerTests.tweak(Config.PATROL_REST, 5); first.forEach(Entity::discard); });

        t.section("garrison").run(() -> { at = nextSite(); go(level, at); look(0); Command.selectNone(p); first.clear(); first.addAll(group(8, -2, -3)); goal = at.offset(0, 0, 5); ServerTests.tweak(Config.GARRISON_ROUNDS, 0);
              level.setBlock(at.offset(1, 0, 6), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 2); }).pause(5).run(() -> { Command.assign(p, 1); count = Command.garrison(p, goal); }).until(500, () -> posted(first, goal))
         .check("everybody has a post of his own around the place", () -> count == 8 && posted(first, goal) && first.stream().mapToDouble(a -> from(a, goal)).max().orElse(0) > 6, () -> first.stream().map(a -> a.order.pos().subtract(goal).toShortString()).toList())
         .run(() -> { posts = posts(first); foe = dummy(at, 3, 9); foe.setHealth(12); }).until(300, () -> !foe.isAlive()).until(400, () -> posted(first, goal)).check("they strike an intruder and return to their posts", () -> !foe.isAlive() && posted(first, goal) && posts.equals(posts(first)), () -> foe.getHealth())
         .run(() -> { second.clear(); second.addAll(group(2, 0, -2)); }).pause(3).run(() -> Command.assign(p, 1)).until(300, () -> posted(second, goal)).check("whoever joins gets a post too", () -> posted(second, goal) && Collections.disjoint(posts(first).values(), posts(second).values()), () -> posts(second).values())
         .run(() -> ServerTests.tweak(Config.GARRISON_ROUNDS, 4)).until(400, () -> !posts.equals(posts(first))).check("now and then two change places", () -> !posts.equals(posts(first)) && new HashSet<>(posts(first).values()).size() == 8, () -> posts(first).values())
         .run(() -> { ServerTests.tweak(Config.GARRISON_ROUNDS, 45); go(level, goal); posts = posts(first); Command.regroup(p); }).pause(30).check("regroup leaves the posts", () -> posts.equals(posts(first)) && squad(1).duty == Squad.Duty.GARRISON, () -> squad(1).duty)
         .run(() -> Command.follow(p)).check("another order ends it", () -> squad(1).duty == Squad.Duty.NONE && first.stream().allMatch(a -> a.order.kind() == Order.Kind.FOLLOW), () -> squad(1).duty).run(() -> { first.forEach(Entity::discard); second.forEach(Entity::discard); });

        t.section("army screen").run(() -> { at = nextSite(); go(level, at); Command.selectNone(p); first.clear(); first.addAll(group(3, 0, 3)); s = MoraleTests.man("recruit", "minecraft:iron_sword", null, 0, 30); s.experience = 60; s.guardHere(); a = MoraleTests.man("recruit", "minecraft:iron_sword", null, 0, 60); a.guardHere(); for (var x : first) x.guardHere(); }).pause(45)
         .check("it shows everybody with place and distance", () -> { var d = open(p).data; return d.own() && d.rows().size() == 5 && d.rows().stream().anyMatch(r -> r.id().equals(a.soldierId) && Math.abs(r.distance() - 60) <= 2) && d.squads().size() == Squad.MOST; }, () -> ArmyMenu.collect(p).rows().size())
         .run(() -> ((ArmyMenu) p.containerMenu).wish(ArmyMenu.Wish.SQUAD, s.soldierId, 3, "")).check("a soldier is put into a squad from afar", () -> host().squadOf(s) == squad(3) && ((ArmyMenu) p.containerMenu).data.rows().stream().anyMatch(r -> r.id().equals(s.soldierId) && r.squad() == 3), () -> host().entry(s.soldierId).squad)
         .pause(6).run(() -> ((ArmyMenu) p.containerMenu).wish(ArmyMenu.Wish.OPEN, a.soldierId, 0, "")).check("equipment does not open beyond 48 blocks", () -> p.containerMenu instanceof ArmyMenu, () -> p.containerMenu)
         .pause(6).run(() -> { p.getInventory().add(new ItemStack(Items.GOLD_INGOT, 5)); ((ArmyMenu) p.containerMenu).wish(ArmyMenu.Wish.OPEN, s.soldierId, 0, ""); }).pause(10).check("but at 30", () -> p.containerMenu instanceof SoldierMenu m && m.soldier == s, () -> p.containerMenu)
         .run(() -> press(p, offer((SoldierMenu) p.containerMenu, "recruit_to_militia"))).pause(5).check("he is promoted there, and the screen stays", () -> s.intendedClass().getPath().equals("militia") && p.containerMenu instanceof SoldierMenu m && m.soldier == s, () -> s.intendedClass())
         .run(() -> { p.closeContainer(); s.discard(); a.discard(); first.forEach(Entity::discard); });

        t.section("rights over squads").run(() -> { at = nextSite(); go(level, at); Command.selectNone(p); first.clear(); second.clear(); first.addAll(group(3, 1, 2)); }).pause(5).run(() -> { Command.assign(p, 1); second.addAll(group(3, -4, 2)); }).pause(5)
         .run(() -> { Command.assign(p, 2); Command.guard(p); other = enter("Lieutenant", 2); horn(other); other.teleportTo(level, at.getX() + 2, at.getY(), at.getZ(), 0, 0); }).pause(5)
         .check("a stranger commands nobody", () -> Command.follow(other) == 0 && Command.armies(other).isEmpty() && ArmyMenu.collect(other).rows().isEmpty() && first.stream().noneMatch(x -> x.mayEquip(other.getUUID())), () -> Command.armies(other))
         .run(() -> open(p).wish(ArmyMenu.Wish.RIGHT, other.getUUID(), 1 | Squad.ORDERS << 4, "")).check("the owner lends him one squad", () -> squad(1).grants(other.getUUID(), Squad.ORDERS) && !squad(1).grants(other.getUUID(), Squad.GEAR) && Command.armies(other).equals(List.of(p.getUUID())), () -> squad(1).rights)
         .run(() -> { p.closeContainer(); open(other).wish(ArmyMenu.Wish.ARMY, NOBODY, 0, ""); }).check("he sees that squad and no other", () -> { var d = ((ArmyMenu) other.containerMenu).data; return !d.own() && d.rows().size() == 3 && d.rows().stream().allMatch(r -> r.squad() == 1); }, () -> ((ArmyMenu) other.containerMenu).data.rows().size())
         .check("it follows him, the other one stays", () -> Command.follow(other) == 3 && first.stream().allMatch(x -> x.order.equals(Order.follow(other.getUUID()))) && second.stream().allMatch(x -> x.order.kind() == Order.Kind.GUARD), () -> first.get(0).order)
         .run(() -> { var m = (ArmyMenu) other.containerMenu; m.wish(ArmyMenu.Wish.NAME, NOBODY, 1, "Mine"); m.wish(ArmyMenu.Wish.SQUAD, first.get(0).soldierId, 0, ""); m.wish(ArmyMenu.Wish.RIGHT, other.getUUID(), 1 | Squad.GEAR << 4, ""); m.wish(ArmyMenu.Wish.OPEN, first.get(0).soldierId, 0, ""); Command.pick(other, first.get(0)); Command.assign(other, 5); Command.selectNone(other); })
         .check("he cannot rename, move, open or take more rights", () -> squad(1).name.equals("Vanguard of the nort") && first.stream().allMatch(x -> host().squadOf(x) == squad(1)) && squad(1).rights.get(other.getUUID()).bits() == Squad.ORDERS && other.containerMenu instanceof ArmyMenu, () -> squad(1).name + " " + squad(1).rights)
         .pause(6).run(() -> { Command.grant(p, 1, other.getUUID(), "Lieutenant", Squad.ORDERS | Squad.GEAR); ((ArmyMenu) other.containerMenu).wish(ArmyMenu.Wish.OPEN, first.get(0).soldierId, 0, ""); }).check("with the right for gear he opens a pack", () -> other.containerMenu instanceof SoldierMenu m && m.soldier == first.get(0), () -> other.containerMenu)
         .check("but does not promote", () -> !first.get(0).mayPromote(other.getUUID()) && first.get(0).mayPromote(p.getUUID()), () -> "")
         .run(() -> { other.closeContainer(); Command.grant(p, 1, other.getUUID(), "Lieutenant", 0); }).check("taken back, the squad stands guard and he commands nobody", () -> first.stream().allMatch(x -> x.order.kind() == Order.Kind.GUARD) && Command.follow(other) == 0 && Command.armies(other).isEmpty() && Command.army(other).equals(other.getUUID()), () -> first.get(0).order)
         .check("the owner still commands all", () -> Command.follow(p) == 6, () -> "").run(() -> { leave(other); first.forEach(Entity::discard); second.forEach(Entity::discard); squad(1).name = ""; leave(p); });
    }

    // ---- over a restart ----

    static void write(Script t) {
        t.section("army before the restart").run(() -> { at = FAR.offset(0, level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 0, 0), 0); for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) level.setChunkForced((at.getX() >> 4) + x, (at.getZ() >> 4) + z, true); }).pause(60)
         .run(() -> { at = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at); p = enter("Keeper", 0); horn(p); go(level, at); look(0); first.clear(); second.clear(); first.addAll(group(4, 0, 2)); }).pause(5).run(() -> { Command.assign(p, 1); second.addAll(group(4, -5, 2)); }).pause(5)
         .run(() -> { Command.assign(p, 2); Command.rename(p, 1, "Watch"); Command.grant(p, 2, NOBODY, "Friend", Squad.ORDERS); Command.select(p, 1); Command.point(p, at.offset(10, 0, 0)); Command.point(p, at.offset(10, 0, 14)); Command.patrol(p); Command.selectNone(p); Command.select(p, 2); Command.garrison(p, at.offset(-10, 0, 0)); }).until(500, () -> posted(second, at.offset(-10, 0, 0)) && squad(1).arrived())
         .check("a patrol and a garrison are on duty", () -> squad(1).duty == Squad.Duty.PATROL && posted(second, at.offset(-10, 0, 0)), () -> posts(second).values()).run(() -> leave(p)).pause(20)
         .run(() -> { try { var b = new StringBuilder().append(squad(1).owner).append('\n').append(at.asLong()).append('\n'); posts(second).forEach((u, o) -> b.append(u).append(' ').append(o.asLong()).append('\n')); java.nio.file.Files.writeString(java.nio.file.Path.of("army-restart.txt"), b.toString()); } catch (java.io.IOException e) { throw new RuntimeException(e); } });
    }
    static UUID owner;
    static void read(Script t) {
        t.section("army after the restart").run(() -> { try { var all = java.nio.file.Files.readAllLines(java.nio.file.Path.of("army-restart.txt")); owner = UUID.fromString(all.get(0)); at = BlockPos.of(Long.parseLong(all.get(1))); posts = new HashMap<>(); for (var l : all.subList(2, all.size())) posts.put(UUID.fromString(l.split(" ")[0]), BlockPos.of(Long.parseLong(l.split(" ")[1]))); } catch (java.io.IOException e) { throw new RuntimeException(e); } })
         .until(400, () -> host().loaded().size() == 8).run(() -> { count = host().squad(owner, 1).leg; LEGS.clear(); })
         .check("all are there, with name, rights and duties, and nobody online", () -> { var a = host().squad(owner, 1); var b = host().squad(owner, 2); return host().loaded().size() == 8 && a.name.equals("Watch") && a.duty == Squad.Duty.PATROL && a.route.size() == 2 && b.duty == Squad.Duty.GARRISON && b.grants(NOBODY, Squad.ORDERS); }, () -> host().loaded().size() + " " + host().squad(owner, 1).duty + " " + host().squad(owner, 2).duty);
        for (int i = 0; i < 1500; i++) t.run(() -> { int leg = host().squad(owner, 1).leg; if (LEGS.isEmpty() || LEGS.get(LEGS.size() - 1) != leg) LEGS.add(leg); }).until(1, () -> LEGS.size() >= 4);
        t.check("the patrol goes on", () -> LEGS.size() >= 4, () -> LEGS)
         .check("the garrison keeps its posts", () -> new HashSet<>(posts.values()).equals(new HashSet<>(host().loaded().stream().filter(x -> host().squadOf(x) == host().squad(owner, 2)).map(x -> x.order.pos()).toList())), () -> posts.values());
    }
}
