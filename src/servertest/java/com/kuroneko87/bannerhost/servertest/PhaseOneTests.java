// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.Config;
import com.kuroneko87.bannerhost.combat.Engagement;
import com.kuroneko87.bannerhost.compat.CompatManager;
import com.kuroneko87.bannerhost.compat.bountiful.BountyCredit;
import com.kuroneko87.bannerhost.host.*;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

import java.util.*;

import static com.kuroneko87.bannerhost.servertest.HostTests.*;
import static com.kuroneko87.bannerhost.servertest.ServerTests.*;

/** Travel between dimensions, crowded targets, and kill bounties. */
final class PhaseOneTests {
    static ServerLevel nether; static BlockPos there; static final List<Soldier> men = new ArrayList<>(); static UUID one; static int n;
    static final UUID TRAVELLER = UUID.fromString("33333333-3333-3333-3333-333333333333");

    static Soldier mine(double dx, double dz, Order o) {
        var s = soldier(at, dx, dz, "x", "bannerhost:man_at_arms", "minecraft:iron_sword", "minecraft:shield");
        s.standing.faction = null; s.standing.owner = p.getUUID(); s.experience = 42; s.receive(item("minecraft:bread")); s.command(o); return s;
    }
    static List<Soldier> in(ServerLevel l) { var out = new ArrayList<Soldier>(); for (var e : l.getAllEntities()) if (e instanceof Soldier s && !s.isRemoved() && p.getUUID().equals(s.standing.owner)) out.add(s); return out; }
    /** A floating floor in the nether with a pool of lava on it. */
    static void floor(int half, boolean lava) {
        nether = server.getLevel(Level.NETHER); there = new BlockPos(at.getX(), 100, 0);
        for (int x = -8; x <= 8; x++) for (int z = -8; z <= 8; z++) for (int y = -3; y <= 6; y++) nether.setBlock(there.offset(x, y, z), (y == -1 && Math.abs(x) <= half && Math.abs(z) <= half ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 2);
        if (lava) for (int x = 2; x <= 3; x++) for (int z = -4; z <= 4; z++) nether.setBlock(there.offset(x, -1, z), Blocks.LAVA.defaultBlockState(), 2);
    }
    static void go(ServerLevel l, BlockPos to) { p.teleportTo(l, to.getX() + 0.5, to.getY(), to.getZ() + 0.5, 0, 0); l.getChunkSource().move(p); }

    static void add(Script t) {
        travel(t); crowd(t);
        if (ModList.get().isLoaded("bountiful")) bounties(t);
    }

    /** The same way there and back many times over, to catch what happens only now and then. */
    static void stress(Script t, int times) {
        t.section("back and forth").run(() -> { at = nextSite(); leave(p); p = enter("Pilgrim", 0); floor(5, true); men.clear(); trips = 0; for (int i = 0; i < 5; i++) men.add(mine(i - 2, 3, Order.follow(p.getUUID()))); }).pause(5);
        for (int k = 0; k < times; k++) t.run(() -> go(nether, there)).until(300, () -> in(nether).size() == 5).pause(20).run(() -> { if (in(nether).size() == 5) trips++; go(level, at); }).until(300, () -> in(level).size() == 5).pause(20).run(() -> { if (in(level).size() == 5) trips++; });
        t.check("everybody comes along every time", () -> trips == times * 2, () -> trips + " of " + times * 2).run(() -> { in(level).forEach(net.minecraft.world.entity.Entity::discard); in(nether).forEach(net.minecraft.world.entity.Entity::discard); });
    }
    static int trips; static final List<net.minecraft.nbt.CompoundTag> asleep = new ArrayList<>();

    static void travel(Script t) {
        t.section("travel").run(() -> { n = host().held().size(); at = nextSite(); leave(p); p = enter("Wayfarer", 0); floor(5, true); men.clear();
              for (int i = 0; i < 5; i++) men.add(mine(i - 2, 3, Order.follow(p.getUUID()))); a = mine(6, 6, Order.FREE); a.guardHere(); b = mine(0, 40, Order.follow(p.getUUID())); b.setNoAi(true); one = men.get(0).soldierId; }).pause(5)
         .run(() -> go(nether, there)).until(260, () -> in(nether).size() == 5).pause(20)
         .check("followers close by come along", () -> in(nether).size() == 5 && in(level).size() == 2, () -> in(nether).size() + " there, " + in(level).size() + " here")
         .check("each exists once, the same person with owner, class, experience and gear", () -> in(nether).stream().map(s -> s.soldierId).collect(java.util.stream.Collectors.toSet()).equals(men.stream().map(s -> s.soldierId).collect(java.util.stream.Collectors.toSet()))
                 && in(nether).stream().allMatch(s -> s.experience == 42 && s.intendedClass().equals(MAA) && s.getMainHandItem().is(Items.IRON_SWORD) && s.getOffhandItem().is(Items.SHIELD) && s.pack.countItem(Items.BREAD) == 1 && s.order.kind() == Order.Kind.FOLLOW && host().live(s.soldierId) == s && host().entry(s.soldierId).dimension.equals("minecraft:the_nether")), () -> in(nether).stream().map(s -> s.getMainHandItem() + " " + s.order.kind()).toList())
         .check("on solid ground, away from the lava, unhurt", () -> in(nether).stream().allMatch(s -> s.onGround() && !s.isInLava() && !s.isOnFire() && s.getHealth() == s.getMaxHealth()), () -> in(nether).stream().map(s -> s.blockPosition().subtract(there).toShortString()).toList())
         .check("the guard keeps his post", () -> !a.isRemoved() && a.order.kind() == Order.Kind.GUARD && a.distanceToSqr(at.getX() + 6.5, at.getY(), at.getZ() + 6.5) < 9, () -> a.order)
         .check("a follower too far away stands guard", () -> !b.isRemoved() && b.order.kind() == Order.Kind.GUARD, () -> b.order)
         // Two of them fall asleep with their chunk in the moment he leaves, and wake up a little later as new bodies.
         .run(() -> { go(level, at); asleep.clear(); for (var s : in(nether).subList(0, 2)) { var tag = new net.minecraft.nbt.CompoundTag(); s.save(tag); asleep.add(tag); s.remove(net.minecraft.world.entity.Entity.RemovalReason.UNLOADED_TO_CHUNK); } }).pause(6)
         .run(() -> asleep.forEach(x -> nether.addFreshEntity(EntityType.create(x, nether).orElseThrow())))
         .until(260, () -> in(level).size() == 7).check("and they come back with him", () -> in(level).size() == 7 && in(nether).isEmpty() && host().held().size() == n, () -> in(level).size() + " here, " + in(nether).size() + " there" + in(nether).stream().map(q -> q.order + " " + q.blockPosition() + " tick " + nether.isPositionEntityTicking(q.blockPosition()) + " age " + q.tickCount).toList())
         .pause(5).run(() -> { ServerTests.tweak(Config.TRAVEL, false); go(nether, there); }).pause(60).check("not when switched off, then they stand guard", () -> in(nether).isEmpty() && in(level).size() == 7 && in(level).stream().allMatch(s -> s.order.kind() == Order.Kind.GUARD), () -> in(nether).size() + " there")
         .run(() -> { ServerTests.tweak(Config.TRAVEL, true); ServerTests.tweak(Config.TRAVEL_DENY, List.of("minecraft:the_nether")); go(level, at); in(level).forEach(s -> s.command(Order.follow(p.getUUID()))); }).pause(40).run(() -> go(nether, there)).pause(60)
         .check("nor into a forbidden dimension", () -> in(nether).isEmpty() && in(level).size() == 7, () -> in(nether).size() + " there")
         .run(() -> { ServerTests.tweak(Config.TRAVEL_DENY, List.of()); go(level, at); in(level).forEach(s -> s.command(Order.follow(p.getUUID()))); floor(0, false); }).pause(40).run(() -> go(nether, there)).pause(320)
         .check("without a safe place they stay behind, nobody is lost", () -> in(nether).isEmpty() && in(level).size() == 7 && in(level).stream().allMatch(s -> s.order.kind() == Order.Kind.GUARD), () -> in(nether).size() + " there, " + in(level).size() + " here")
         .run(() -> { go(level, at); floor(5, false); in(level).forEach(s -> s.command(Order.follow(p.getUUID()))); }).pause(60).run(() -> go(nether, there)).pause(8).run(() -> go(level, at)).pause(80)
         .check("a leader who turns back at once finds everyone", () -> in(level).size() == 7 && in(nether).isEmpty(), () -> in(level).size() + " here")
         .run(() -> { a = in(level).get(0); a.guardHere(); at = nextSite(); level.setBlockAndUpdate(at, Blocks.OBSIDIAN.defaultBlockState()); a.setAsInsidePortal((net.minecraft.world.level.block.Portal) Blocks.NETHER_PORTAL, a.blockPosition()); }).pause(5)
         .check("a guard cannot stray through a portal", () -> !a.canChangeDimensions(level, nether) && a.level() == level, () -> a.level().dimension().location())
         .run(() -> { in(level).forEach(Entity::discard); leave(p); });
    }

    // ---- crash after travelling ----

    static void crashWrite(Script t) {
        t.section("travel crash, saved: " + part()).run(() -> { at = nextSite(); p = enter("Nomad", 0); floor(5, false); a = mine(0, 3, Order.follow(p.getUUID())); a.soldierId = TRAVELLER; }).pause(20)
         .run(() -> server.saveEverything(false, true, true)).pause(40).run(() -> go(nether, there)).until(1500, () -> !in(nether).isEmpty()).check("he has travelled", () -> in(nether).size() == 1, () -> in(nether).size())
         .run(() -> { if (part().equals("world") || part().equals("all")) nether.save(null, true, false); if (part().equals("player") || part().equals("all")) level.save(null, true, false); }).pause(20); // here "world" is the new dimension and "player" the old one
    }
    static void crashRead(Script t) {
        t.section("after the travel crash, saved: " + part()).run(() -> { at = new BlockPos(200, -60, 0); p = join("Nomad", at); level.getChunk(at); go(level, at); }).pause(160).run(() -> n = in(level).size()).run(() -> { nether = server.getLevel(Level.NETHER); there = new BlockPos(at.getX(), 100, 0); go(nether, there); }).until(1500, () -> !in(nether).isEmpty() && host().openPurchases() == 0).pause(60)
         .check("he exists exactly once, where he went, with his gear", () -> n == 0 && in(nether).size() == 1 && in(nether).get(0).getMainHandItem().is(Items.IRON_SWORD) && in(nether).get(0).soldierId.equals(TRAVELLER) && in(nether).get(0).experience == 42 && !in(nether).get(0).isOnFire(), () -> n + " in the old dimension, " + in(nether).size() + " in the new one")
         .check("the journal is empty again", () -> host().openPurchases() == 0, () -> host().openPurchases());
    }

    // ---- crowded targets ----

    static net.minecraft.world.entity.monster.Monster big(double dx, double dz) { var m = dummy(at, dx, dz); m.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1); return m; }
    static final Map<Soldier, Entity> last = new HashMap<>(); static int switches; static final Map<Soldier, Vec3> stood = new HashMap<>();
    static void crowd(Script t) {
        t.section("crowded target").run(() -> { at = nextSite(); men.clear(); m = big(0, 0); for (int i = 0; i < 10; i++) men.add(soldier(at, i % 5 - 2, 9 + i / 5, "t:red", "bannerhost:militia", "minecraft:iron_sword", null)); }).pause(160)
         .check("four fight, six wait", () -> men.stream().filter(s -> s.getTarget() == m).count() == 4 && men.stream().filter(s -> s.waitingFor() == m).count() == 6, () -> men.stream().filter(s -> s.getTarget() == m).count() + " fight, " + men.stream().filter(s -> s.waitingFor() == m).count() + " wait")
         .check("those who wait stand round the enemy, close behind the first line, in places of their own", () -> { var w = men.stream().filter(s -> s.waitingFor() == m).toList(); return w.stream().allMatch(s -> s.distanceTo(m) < 7) && w.stream().allMatch(s -> w.stream().allMatch(o -> o == s || o.distanceTo(s) > 0.6)); }, () -> men.stream().filter(s -> s.waitingFor() == m).map(s -> Math.round(s.distanceTo(m) * 10) / 10.0).toList())
         .run(() -> { last.clear(); switches = 0; stood.clear(); men.forEach(s -> { last.put(s, s.getTarget()); stood.put(s, s.position()); }); });
        for (int i = 0; i < 30; i++) t.pause(5).run(() -> men.forEach(s -> { if (last.get(s) != s.getTarget()) switches++; last.put(s, s.getTarget()); }));
        t.check("nobody changes his mind or his place", () -> switches == 0 && men.stream().filter(s -> s.waitingFor() == m).allMatch(s -> s.position().distanceTo(stood.get(s)) < 1.5), () -> switches + " changes in 150 ticks")
         .run(() -> { var x = men.stream().filter(s -> s.getTarget() == m).findFirst().orElseThrow(); x.discard(); men.remove(x); }).until(60, () -> men.stream().filter(s -> s.getTarget() == m).count() == 4).pause(20)
         .check("a freed place is taken at once", () -> men.stream().filter(s -> s.getTarget() == m).count() == 4, () -> men.stream().filter(s -> s.getTarget() == m).count())
         .run(() -> b = null).run(() -> x = big(6, 6)).until(80, () -> men.stream().filter(s -> s.getTarget() == x).count() == 4)
         .check("a second enemy draws those who wait", () -> men.stream().filter(s -> s.getTarget() == x).count() == 4 && men.stream().filter(s -> s.getTarget() == m).count() == 4, () -> men.stream().filter(s -> s.getTarget() == x).count() + " on the second")
         .run(() -> { at = nextSite(); men.clear(); m = big(0, 0); for (int i = 0; i < 6; i++) { var s = soldier(at, i - 3, 10, "t:red", "bannerhost:militia", i < 4 ? "minecraft:iron_sword" : "minecraft:iron_axe", null); men.add(s); if (i >= 4) s.command(Order.guard("minecraft:overworld", at.offset(i - 3, 0, 26))); } }).pause(120)
         .check("a guard does not leave his ground to wait", () -> men.subList(4, 6).stream().allMatch(s -> s.waitingFor() == null || s.distanceToSqr(Vec3.atCenterOf(at.offset(0, 0, 26))) < 24 * 24), () -> men.subList(4, 6).stream().map(s -> s.blockPosition().subtract(at).toShortString()).toList())
         .run(() -> { at = nextSite(); m = big(-7, 0); x = big(7, 0); b = soldier(at, 8.5, 1.5, "t:red", "bannerhost:militia", null, null); b.setNoAi(true); b.setHealth(5); ((Mob) x).setTarget(b); a = soldier(at, -1, 0, "t:red", "bannerhost:militia", "minecraft:iron_sword", null); }).pause(20)
         .check("helps a hurt comrade before a nearer enemy", () -> a.getTarget() == x, () -> a.getTarget() == m ? "went to the nearer one" : "" + a.getTarget())
         .run(() -> { at = nextSite(); for (int y = 0; y < 6; y++) level.setBlockAndUpdate(at.above(y), Blocks.STONE.defaultBlockState()); m = big(0, 0); m.setPos(at.getX() + 0.5, at.getY() + 6, at.getZ() + 0.5); m.setNoGravity(true); x = big(0, 14); a = soldier(at, 0, 4, "t:red", "bannerhost:militia", "minecraft:iron_sword", null); }).until(300, () -> !hits(a, x).isEmpty())
         .check("gives up an enemy he cannot reach and fights another", () -> !hits(a, x).isEmpty(), () -> a.getTarget() == m ? "still at the first" : "target " + a.getTarget());
        t.run(() -> { at = nextSite(); men.clear(); m = big(0, 0); for (int i = 0; i < 12; i++) men.add(soldier(at, i % 6 - 3, 14 + i / 6, "t:red", "bannerhost:militia", "minecraft:bow", null)); }).pause(200)
         .check("archers wait further back", () -> men.stream().filter(s -> s.getTarget() == m).count() == 8 && men.stream().filter(s -> s.waitingFor() == m).allMatch(s -> s.distanceTo(m) > 6), () -> men.stream().filter(s -> s.getTarget() == m).count() + " shoot, others " + men.stream().filter(s -> s.waitingFor() == m).map(s -> Math.round(s.distanceTo(m))).toList());
    }
    static LivingEntity x;

    // ---- the real Bountiful ----

    static final String B = "io.ejekta.bountiful.";
    static Object stack(ItemStack s) throws ReflectiveOperationException { return Class.forName(B + "components.BountyStack").getConstructor(ItemStack.class).newInstance(s); }
    /** A bounty for ten zombies. */
    static ItemStack bounty() {
        try {
            var rarity = Class.forName(B + "bounty.BountyRarity");
            var entry = Class.forName(B + "components.BountyDataEntry").getConstructor(String.class, String.class, rarity, String.class, int.class, String.class, com.google.gson.JsonObject.class)
                    .newInstance("zombies", "minecraft:zombie", rarity.getEnumConstants()[0], "entity", 10, null, new com.google.gson.JsonObject());
            var content = Class.forName(B + "content.BountifulContent"); var s = new ItemStack((Item) content.getMethod("getBOUNTY_ITEM").invoke(content.getField("INSTANCE").get(null)));
            var b = stack(s); b.getClass().getMethod("setObjs", List.class).invoke(b, List.of(entry));
            return s;
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }
    static int progress() {
        try { for (var s : p.getInventory().items) if (!s.isEmpty() && net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals("bountiful:bounty")) { var b = stack(s); var e = ((List<?>) b.getClass().getMethod("getObjs").invoke(b)).get(0); return (int) b.getClass().getMethod("progressOf", e.getClass()).invoke(b, e); } }
        catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
        return -1;
    }
    static void zombie(Entity killer, boolean playerFirst) {
        var z = EntityType.ZOMBIE.create(level); z.moveTo(at.getX() + 2, at.getY(), at.getZ()); level.addFreshEntity(z);
        if (playerFirst) { z.hurt(level.damageSources().playerAttack(p), 1); z.invulnerableTime = 0; }
        z.hurt(killer == p ? level.damageSources().playerAttack(p) : level.damageSources().mobAttack((LivingEntity) killer), 500);
    }
    static void bounties(Script t) {
        t.section("real Bountiful").check("the installed version is known", () -> CompatManager.has("bounty_credit"), () -> CompatManager.STATUS.get("bountiful"))
         .run(() -> { at = nextSite(); leave(p); p = enter("Hunter", 3); a = mine(0, 0, Order.FREE); a.setNoAi(true); p.getInventory().add(bounty()); zombie(p, false); }).check("a player's own kill counts", () -> progress() == 1, () -> progress())
         .run(() -> zombie(a, false)).check("a kill by a soldier alone does not", () -> progress() == 1 && BountyCredit.kept > 0, () -> progress() + ", kept back " + BountyCredit.kept)
         .run(() -> zombie(a, true)).check("a soldier's kill the player took part in does", () -> progress() == 2, () -> progress())
         .run(() -> { var g = EntityType.IRON_GOLEM.create(level); g.moveTo(at.getX(), at.getY(), at.getZ() + 3); g.setNoAi(true); level.addFreshEntity(g); zombie(g, false); }).check("other kills nearby work as Bountiful made them", () -> progress() == 3, () -> progress())
         .run(() -> { ServerTests.tweak(Config.BOUNTY_CREDIT, true); zombie(a, false); ServerTests.tweak(Config.BOUNTY_CREDIT, false); }).check("the setting gives soldiers' kills back", () -> progress() == 4, () -> progress())
         .run(() -> { a.discard(); leave(p); });
    }
}
