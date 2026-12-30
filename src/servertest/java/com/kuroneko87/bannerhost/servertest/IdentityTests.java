// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.api.order.*;
import com.kuroneko87.bannerhost.api.unit.*;
import com.kuroneko87.bannerhost.servertest.Assignments.Outcome;
import com.kuroneko87.bannerhost.servertest.Mercenary.Company;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.*;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.nio.file.Path;
import java.util.*;

import static com.kuroneko87.bannerhost.servertest.ServerTests.*;

/** Life, command and identity of the units of another mod, with real entities, against docs/api/ARCHITECTURE.md and UNIT_IDENTITY.md. */
final class IdentityTests {
    private IdentityTests() {}
    static Assignments roster; static boolean on;
    static ServerPlayer ann, ben, cal; static Mercenary a, b, c; static Wolf w; static ItemStack paper, copy; static UUID person; static CompoundTag file;

    static final class World {
        private World() {}
        @SubscribeEvent public static void joined(EntityJoinLevelEvent e) { if (on && !e.getLevel().isClientSide && e.getEntity() instanceof LivingEntity u) roster.joined(u); }
        @SubscribeEvent public static void left(EntityLeaveLevelEvent e) { if (on && !e.getLevel().isClientSide && e.getEntity() instanceof LivingEntity u) roster.left(u); }
        @SubscribeEvent public static void tick(ServerTickEvent.Post e) { if (on) roster.tick(e.getServer().getTickCount() % 20 == 0); }
    }
    static Assignments fresh() {
        var r = new Assignments(server); var m = new Mercenary.Adapter(); r.adapters.put(Mercenary.TYPE.get(), new Assignments.Adapter<>(Mercenary.ADAPTER, Mercenary.TYPE.get(), m, m));
        r.adapters.put(EntityType.WOLF, new Assignments.Adapter<>(ResourceLocation.fromNamespaceAndPath("bannerhost_tests", "wolf"), EntityType.WOLF, new Dog(), null)); return r;
    }
    /** The least an adapter can be. No person, no whereabouts, no attack. */
    static class Dog implements UnitAdapter<Wolf> {
        @Override public boolean eligible(Wolf x) { return x.isTame(); } @Override public UUID owner(Wolf x) { return x.getOwnerUUID(); }
        @Override public Set<ResourceLocation> orders(Wolf x) { return Set.of(MilitaryOrder.GUARD); }
        @Override public OrderStatus offer(Wolf x, MilitaryOrder o) { return OrderStatus.ACTIVE; } @Override public OrderStatus check(Wolf x, MilitaryOrder o) { return OrderStatus.ACTIVE; } @Override public void release(Wolf x, Release y) {}
    }
    static Vec3 spot(int x, int z) { return Vec3.atBottomCenterOf(at.offset(x, 0, z)); }
    static Mercenary hire(int x, int z, ServerPlayer p) { var m = Mercenary.TYPE.get().create(level); m.owner = p.getUUID(); m.level = 7; m.moveTo(spot(x, z)); level.addFreshEntity(m); return m; }
    static MilitaryOrder guard(int x, int z) { return new MilitaryOrder(UUID.randomUUID(), MilitaryOrder.GUARD, MilitaryOrder.Urgency.COMMAND, null, null, GlobalPos.of(level.dimension(), at.offset(x, 0, z)), null); }
    static MilitaryOrder attack(Entity e) { return new MilitaryOrder(UUID.randomUUID(), MilitaryOrder.ATTACK, MilitaryOrder.Urgency.COMMAND, null, null, null, e.getUUID()); }
    static Assignments.Key key() { return new Assignments.Key(Mercenary.ADAPTER, person); }
    static Assignments.Entry entry() { return roster.entries.get(key()); }
    static UnitState state() { return entry() == null ? null : roster.state(entry()); }
    static int squad() { return entry() == null ? -1 : entry().squad; }
    static Outcome tell(ServerPlayer p, MilitaryOrder o) { return roster.order(p, key(), o); }
    static long active() { long n = 0; for (var e : level.getAllEntities()) if (e instanceof Mercenary m && m.isAlive() && person.equals(m.person) && roster.active(m)) n++; return n; }
    static String say() { var e = entry(); return e == null ? "not on the roster" : state() + ", squad " + e.squad + (e.held ? ", commanded" : "") + (e.revoked ? ", taken back" : "") + (e.reason == null ? "" : ", " + e.reason.getString()); }
    static void begin() { at = nextSite(); if (roster != null) roster.stop(); roster = fresh(); Company.clear(); Mercenary.TEAMS.clear(); on = true; }
    /** Ann's man in her third squad with an order. */
    static void annsMan() { begin(); a = hire(0, 0, ann); roster.enlist(ann, a, 3); person = a.person; tell(ann, guard(3, 3)); }
    static CompoundTag body(Mercenary m) { return m.saveWithoutId(new CompoundTag()); }
    /** Gone as if the game had crashed: nobody is told. */
    static void vanish(Mercenary m) { on = false; m.discard(); on = true; }
    static Mercenary wake(CompoundTag saved) { var m = Mercenary.TYPE.get().create(level); m.load(saved); level.addFreshEntity(m); return m; }
    static void restart(CompoundTag saved) { roster = fresh(); roster.load(saved); }

    static void add(Script t) {
        t.section("unit").run(() -> { NeoForge.EVENT_BUS.register(World.class); at = nextSite(); ann = HostTests.enter("UnitAnn", 0); ben = HostTests.enter("UnitBen", 1); cal = HostTests.enter("UnitCal", 2); });
        // ---- life ----
        t.section("unit: packed").run(IdentityTests::annsMan).pause(60).check("he goes where Ann says", () -> a.distanceToSqr(spot(3, 3)) < 9 && entry().held, IdentityTests::say)
         .run(() -> paper = a.pack()).pause(2).check("packed he keeps his squad and has no order", () -> state() == UnitState.PACKED && squad() == 3 && !entry().held && tell(ann, guard(0, 0)) == Outcome.NOT_HERE, IdentityTests::say)
         .run(() -> b = Mercenary.unpack(level, spot(1, 1), paper, ann.getUUID())).pause(2).check("in a new body he is back in his squad, without an order", () -> roster.active(b) && b != a && squad() == 3 && b.military == null && b.level == 7, IdentityTests::say)
         .check("and listens", () -> tell(ann, guard(0, 0)) == Outcome.OBEYS && b.military != null, IdentityTests::say);
        t.section("unit: revived").run(() -> { annsMan(); Mercenary.townHall = new ArrayList<>(); a.hurt(level.damageSources().generic(), 1000); }).pause(25).check("he waits for a priest", () -> state() == UnitState.AWAITING_REVIVAL && squad() == 3, IdentityTests::say)
         .run(() -> b = Mercenary.revive(level, spot(1, 1), Mercenary.townHall.get(0), ann.getUUID())).pause(2).check("and comes back to his squad", () -> roster.active(b) && squad() == 3, IdentityTests::say);
        t.section("unit: revived at once").run(() -> { annsMan(); Mercenary.townHall = new ArrayList<>(); a.hurt(level.damageSources().generic(), 1000); b = Mercenary.revive(level, spot(1, 1), Mercenary.townHall.get(0), ann.getUUID()); }).pause(22)
         .check("the old body, still falling, is no obstacle", () -> roster.active(b) && !roster.active(a) && active() == 1 && squad() == 3, IdentityTests::say);
        t.section("unit: dead").run(() -> { annsMan(); a.hurt(level.damageSources().generic(), 1000); }).pause(25).check("the mod says he is dead for good", () -> state() == UnitState.PERMANENTLY_DEAD && squad() == 0, IdentityTests::say);
        t.section("unit: a mod that cannot tell").run(() -> { annsMan(); Company.tells = false; paper = a.pack(); }).pause(2).check("he is not here, and nothing is lost", () -> state() == UnitState.TEMPORARILY_UNAVAILABLE && squad() == 3, IdentityTests::say)
         .run(() -> b = Mercenary.unpack(level, spot(1, 1), paper, ann.getUUID())).pause(2).check("until he is back", () -> roster.active(b) && squad() == 3, IdentityTests::say);
        t.section("unit: died in the item").run(() -> { annsMan(); paper = a.pack(); }).pause(2).run(() -> { Company.DEAD.add(person); roster.look(); }).check("the army screen asks again", () -> state() == UnitState.PERMANENTLY_DEAD, IdentityTests::say);
        t.section("unit: asleep").run(() -> { annsMan(); file = body(a); var saved = roster.save(); vanish(a); restart(saved); }).check("he is known to sleep", () -> state() == UnitState.UNLOADED, IdentityTests::say).run(() -> a = wake(file)).pause(2)
         .check("awake he has his order again", () -> roster.active(a) && squad() == 3 && a.military != null && entry().held, IdentityTests::say);

        // ---- one person, one body ----
        t.section("unit: copied contract").run(() -> { annsMan(); paper = a.pack(); copy = paper.copy(); }).pause(2).run(() -> { b = Mercenary.unpack(level, spot(1, 1), paper, ann.getUUID()); c = Mercenary.unpack(level, spot(4, 4), copy, ann.getUUID()); }).pause(2)
         .check("the mod makes the second somebody new, and he is not on the roster", () -> roster.active(b) && roster.entry(c) == null && active() == 1 && !c.person.equals(person), IdentityTests::say);
        t.section("unit: two bodies").run(() -> { annsMan(); var t2 = body(a); t2.remove("UUID"); t2.putUUID("UUID", UUID.randomUUID()); b = wake(t2); }).pause(2).check("the second gets no command, not even for a moment", () -> roster.active(a) && !roster.active(b) && b.offers == 0, IdentityTests::say).pause(25).check("only the one the mod names is commanded", () -> b.person.equals(person) && roster.active(a) && !roster.active(b) && active() == 1, IdentityTests::say)
         .run(() -> Company.BODIES.put(person, b.getUUID())).pause(25).check("if it names the other, command goes over", () -> roster.active(b) && !roster.active(a) && a.military == null && b.military != null && squad() == 3, IdentityTests::say);

        // ---- who may command ----
        t.section("unit: sold").run(() -> { annsMan(); roster.lent.add(List.of(ann.getUUID(), 3, cal.getUUID())); paper = a.pack(); }).pause(2).run(() -> b = Mercenary.unpack(level, spot(1, 1), paper, ben.getUUID())).pause(2)
         .check("he is on nobody's roster", () -> entry() == null && b.military == null, IdentityTests::say).check("nothing of Ann's is left", () -> !roster.save().toString().contains(NbtUtils.createUUID(ann.getUUID()).toString()), () -> "")
         .check("Ben takes him in himself, Ann cannot", () -> !roster.enlist(ann, b, 3) && roster.enlist(ben, b, 1) && tell(ben, guard(0, 0)) == Outcome.OBEYS && tell(ann, guard(0, 0)) == Outcome.NO_RIGHT && tell(cal, guard(0, 0)) == Outcome.NO_RIGHT, IdentityTests::say)
         .run(() -> paper = b.pack()).pause(2).run(() -> c = Mercenary.unpack(level, spot(1, 1), paper, ann.getUUID())).pause(2).check("bought back he does not return to the old squad", () -> entry() == null, IdentityTests::say);
        t.section("unit: given away under command").run(() -> { annsMan(); a.owner = ben.getUUID(); }).check("the very next order of the old owner fails", () -> tell(ann, guard(0, 0)) == Outcome.NO_RIGHT && entry() == null && a.military == null, IdentityTests::say)
         .run(() -> { annsMan(); a.owner = ben.getUUID(); }).pause(25).check("and without any order he is let go within a second", () -> entry() == null && a.military == null, IdentityTests::say);
        t.section("unit: lent").run(() -> { annsMan(); roster.lent.add(List.of(ann.getUUID(), 3, cal.getUUID())); }).check("lending is not enough if his mod says no", () -> tell(cal, guard(0, 0)) == Outcome.NO_RIGHT, IdentityTests::say)
         .check("with both it works", () -> { Mercenary.TEAMS.add(List.of(ann.getUUID(), cal.getUUID())); return tell(cal, guard(0, 0)) == Outcome.OBEYS; }, IdentityTests::say).check("his mod alone is not enough either", () -> { roster.lent.clear(); return tell(cal, guard(0, 0)) == Outcome.NO_RIGHT; }, IdentityTests::say);
        t.section("unit: taking in").run(() -> { begin(); a = hire(0, 0, ann); b = hire(2, 0, ann); b.civilian = true; }).check("only the owner, and only soldiers", () -> !roster.enlist(ben, a, 1) && !roster.enlist(ann, b, 1) && roster.enlist(ann, a, 1) && roster.entries.size() == 1, () -> roster.entries.size());

        // ---- whose order counts ----
        t.section("unit: the mod takes command back").run(() -> { annsMan(); a.baton(at.offset(-4, 0, -4)); }).pause(25).check("the baton counts, and Bannerhost knows why", () -> !entry().held && entry().revoked && entry().reason != null && a.baton != null && squad() == 3, IdentityTests::say)
         .check("a patrol does not take him from it", () -> roster.order(null, key(), guard(2, 2)) == Outcome.REFUSED && a.baton != null, IdentityTests::say).pause(25).check("nor does time", () -> a.baton != null && a.military == null, IdentityTests::say)
         .run(() -> { file = body(a); var saved = roster.save(); vanish(a); restart(saved); a = wake(file); a.baton = at; }).pause(25).check("nor a restart", () -> a.baton != null && a.military == null && entry().revoked, IdentityTests::say)
         .check("a player's order does", () -> tell(ann, guard(1, 1)) == Outcome.OBEYS && a.baton == null && !entry().revoked, IdentityTests::say);
        t.section("unit: needs of his own").run(() -> { annsMan(); a.hungry = true; }).pause(25).check("he pauses, and the player can read it", () -> entry().held && entry().reason != null && entry().reason.getString().equals("hungry") && tell(ann, guard(5, 0)) == Outcome.WAITS, IdentityTests::say)
         .run(() -> a.hungry = false).pause(70).check("and goes on by himself", () -> entry().reason == null && a.distanceToSqr(spot(5, 0)) < 9, IdentityTests::say);
        t.section("unit: refused").run(() -> { annsMan(); b = hire(6, 0, ann); }).check("what he refuses does not cost him the order he has", () -> { var o = a.military; return tell(ann, attack(b)) == Outcome.REFUSED && a.military == o && entry().standing == o && entry().held; }, IdentityTests::say);
        t.section("unit: attack").run(() -> { annsMan(); var z = EntityType.PIG.create(level); z.moveTo(spot(6, 6)); level.addFreshEntity(z); pig = z; tell(ann, attack(z)); }).pause(25).check("he is after it", () -> a.getTarget() == pig && entry().held, IdentityTests::say)
         .run(() -> pig.discard()).pause(25).run(() -> a.setTarget(null)).pause(25).check("then the order before is given again", () -> a.military == entry().standing && a.military.kind().equals(MilitaryOrder.GUARD) && entry().held, IdentityTests::say);
        t.section("unit: what he cannot").run(() -> { annsMan(); a.medic = true; pig = EntityType.PIG.create(level); pig.moveTo(spot(6, 6)); level.addFreshEntity(pig); }).check("is not even offered", () -> { int n = a.offers; return tell(ann, attack(pig)) == Outcome.CANNOT && a.offers == n && entry().held; }, IdentityTests::say).run(() -> pig.discard());
        t.section("unit: another trade").run(() -> { annsMan(); a.civilian = true; }).pause(25).check("a civilian is left alone but not forgotten", () -> !entry().held && a.military == null && squad() == 3 && tell(ann, guard(0, 0)) == Outcome.WAITS, IdentityTests::say)
         .run(() -> a.civilian = false).pause(25).check("a soldier again, he goes on", () -> entry().held && a.military != null, IdentityTests::say);
        t.section("unit: let go").run(() -> { annsMan(); roster.dismiss(key()); }).check("he lives his own life", () -> a.military == null && entry() == null && a.isAlive() && a.owner.equals(ann.getUUID()), IdentityTests::say);

        // ---- mods come and go ----
        t.section("unit: integration taken away").run(() -> { annsMan(); file = roster.save(); vanish(a); roster = new Assignments(server); roster.load(file); }).pause(25).check("not here, not dead", () -> state() == UnitState.TEMPORARILY_UNAVAILABLE && squad() == 3, IdentityTests::say)
         .check("and saved as it was", () -> roster.save().equals(sleeping(file)), () -> roster.save()).run(() -> { restart(roster.save()); a = hireAgain(); }).pause(2).check("with it back he is in his squad", () -> roster.active(a) && squad() == 3, IdentityTests::say);
        t.section("unit: Bannerhost taken away").run(IdentityTests::annsMan).check("nothing of it is saved in him", () -> { var s = body(a).toString().toLowerCase(Locale.ROOT); return !s.contains("bannerhost") && !s.contains("squad") && !s.contains("military"); }, () -> "");
        t.section("unit: faulty adapter").run(() -> { annsMan(); w = EntityType.WOLF.create(level); w.tame(ann); w.moveTo(spot(8, 0)); level.addFreshEntity(w);
            roster.adapters.put(EntityType.WOLF, new Assignments.Adapter<>(ResourceLocation.fromNamespaceAndPath("bannerhost_tests", "wolf"), EntityType.WOLF, new Dog() { @Override public OrderStatus offer(Wolf x, MilitaryOrder o) { throw new IllegalStateException("on purpose"); } }, null)); roster.enlist(ann, w, 3); var k = roster.key(w); for (int i = 0; i < 3; i++) roster.order(ann, k, guard(8, 2)); }).pause(45)
         .check("is switched off, and nobody else notices", () -> !roster.adapters.get(EntityType.WOLF).on() && entry().held && w.isAlive() && roster.entries.values().stream().anyMatch(e -> e.key.adapter().getPath().equals("wolf") && e.squad == 3 && roster.state(e) == UnitState.TEMPORARILY_UNAVAILABLE), IdentityTests::say).run(() -> w.discard());
        t.section("unit: the simplest adapter").run(() -> { begin(); w = EntityType.WOLF.create(level); w.tame(ann); w.moveTo(spot(0, 0)); level.addFreshEntity(w); }).check("a tamed wolf obeys", () -> roster.enlist(ann, w, 2) && roster.order(ann, roster.key(w), guard(1, 1)) == Outcome.OBEYS && roster.order(ann, roster.key(w), attack(ann)) == Outcome.CANNOT, () -> "")
         .run(() -> w.hurt(level.damageSources().generic(), 1000)).pause(25).check("and is dead when it is dead", () -> roster.entries.values().iterator().next().state == UnitState.PERMANENTLY_DEAD, () -> "");
        t.section("unit: strange data").run(() -> { annsMan(); file = roster.save(); file.getList("Units", Tag.TAG_COMPOUND).getCompound(0).putString("State", "ON_THE_MOON"); var bad = new CompoundTag(); bad.putString("Adapter", "No Good"); file.getList("Units", Tag.TAG_COMPOUND).add(bad); })
         .check("harms nobody", () -> { var r = fresh(); r.load(file); return r.entries.size() == 1 && r.entries.values().iterator().next().state == UnitState.TEMPORARILY_UNAVAILABLE; }, () -> "");

        // ---- crashes: roster, chunk, player and the mod's list are each saved at a time of their own ----
        for (boolean late : new boolean[]{false, true}) for (boolean list : new boolean[]{false, true}) for (int world = 0; world < 3; world++) for (boolean contractFirst : world == 2 ? new boolean[]{false, true} : new boolean[]{false}) crash(t, late, world, list, contractFirst);
        t.run(() -> { on = false; roster.stop(); for (var p : List.of(ann, ben, cal)) HostTests.leave(p); });
    }
    static Pig pig;
    private static CompoundTag sleeping(CompoundTag x) { var y = x.copy(); for (var e : y.getList("Units", Tag.TAG_COMPOUND)) if (((CompoundTag) e).getString("State").equals("ACTIVE")) ((CompoundTag) e).putString("State", "UNLOADED"); return y; }
    private static Mercenary hireAgain() { var m = Mercenary.TYPE.get().create(level); m.owner = ann.getUUID(); m.person = person; m.moveTo(spot(0, 0)); level.addFreshEntity(m); return m; }

    /** @param late roster saved after packing. @param world 0 the old body, 1 the contract, 2 both. @param list the mod's own list still has the old body */
    private static void crash(Script t, boolean late, int world, boolean list, boolean contractFirst) {
        var saved = new CompoundTag[2]; var old = new UUID[1];
        t.section("unit: crash").run(() -> { annsMan(); saved[0] = roster.save(); file = body(a); old[0] = a.getUUID(); paper = a.pack(); }).pause(2).run(() -> { saved[1] = roster.save(); restart(saved[late ? 1 : 0]); Company.LOADED.clear(); Company.PACKED.clear(); Company.BODIES.clear(); if (list) Company.BODIES.put(person, old[0]); });
        Script.Act wake = () -> { if (world != 1) wake(file); }, open = () -> { if (world != 0) Mercenary.unpack(level, spot(2, 2), paper, ann.getUUID()); };
        t.run(contractFirst || world == 1 ? open : wake).pause(2).run(contractFirst || world == 1 ? wake : open).pause(45);
        // The mod takes the contract for a copy if its own list says he has a body. That is its decision, and he is somebody new.
        int expected = world == 1 && list ? 0 : 1;
        t.check("roster " + (late ? "new" : "old") + ", " + List.of("body", "contract", "both").get(world) + (contractFirst ? ", contract first" : "") + ", list " + (list ? "old" : "new"), () -> active() == expected && squad() == 3, () -> active() + " active, " + say());
    }

    // ---- over a real restart ----

    static final BlockPos PLACE = new BlockPos(3000, -60, 3000);
    static Path path(String n) { return Path.of("unit-" + n + ".dat"); }
    static void write(Script t) {
        t.section("unit over a restart").run(() -> { NeoForge.EVENT_BUS.register(World.class); at = PLACE; for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) level.setChunkForced((at.getX() >> 4) + x, (at.getZ() >> 4) + z, true); }).pause(80).run(() -> {
            ann = HostTests.enter("UnitAnn", 0); begin(); at = PLACE; a = hire(0, 0, ann); roster.enlist(ann, a, 3); person = a.person; tell(ann, guard(2, 2)); b = hire(4, 0, ann); roster.enlist(ann, b, 5); paper = b.pack();
            level.setBlockAndUpdate(PLACE.offset(0, 0, 5), Blocks.CHEST.defaultBlockState()); var chest = (ChestBlockEntity) level.getBlockEntity(PLACE.offset(0, 0, 5)); chest.setItem(0, paper); chest.setItem(1, paper.copy());
        }).pause(20).check("one stands, one is in the chest", () -> roster.active(a) && roster.entries.size() == 2, IdentityTests::say)
         .run(() -> { NbtIo.write(roster.save(), path("roster")); var l = new CompoundTag(); Company.BODIES.forEach((p, x) -> l.putUUID(p.toString(), x)); l.putUUID("Ann", ann.getUUID()); NbtIo.write(l, path("list")); });
    }
    static UUID annId;
    static void before() {
        try { NeoForge.EVENT_BUS.register(World.class); Company.clear(); var l = NbtIo.read(path("list")); for (var k : l.getAllKeys()) if (k.equals("Ann")) annId = l.getUUID(k); else Company.BODIES.put(UUID.fromString(k), l.getUUID(k)); restart(NbtIo.read(path("roster"))); on = true; }
        catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
    }
    static void read(Script t) {
        t.section("unit over a restart").run(() -> at = PLACE).until(200, () -> roster.entries.values().stream().anyMatch(e -> e.state == UnitState.ACTIVE)).pause(20)
         .check("the one who slept is awake, in his squad and under his order", () -> { var e = roster.entries.values().stream().filter(x -> x.state == UnitState.ACTIVE).findFirst().orElseThrow(); person = e.key.person(); return e.squad == 3 && e.held && Company.find(person).military != null; }, IdentityTests::say)
         .run(() -> { var chest = (ChestBlockEntity) level.getBlockEntity(PLACE.offset(0, 0, 5)); b = Mercenary.unpack(level, spot(4, 0), chest.getItem(0), annId); c = Mercenary.unpack(level, spot(5, 0), chest.getItem(1), annId); }).pause(25)
         .check("the one in the chest comes back once", () -> roster.active(b) && roster.entry(b).squad == 5 && roster.entry(c) == null, IdentityTests::say);
    }
}
