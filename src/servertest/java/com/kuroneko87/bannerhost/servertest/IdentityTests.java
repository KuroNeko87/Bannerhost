// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.api.order.*;
import com.kuroneko87.bannerhost.api.unit.*;
import com.kuroneko87.bannerhost.api.BannerhostApi;
import com.kuroneko87.bannerhost.foreign.*;
import com.kuroneko87.bannerhost.foreign.ForeignUnits.Outcome;
import com.kuroneko87.bannerhost.host.*;
import com.kuroneko87.bannerhost_example.*;
import com.kuroneko87.bannerhost_example.Mercenary.Company;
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

import java.nio.file.Path;
import java.util.*;

import static com.kuroneko87.bannerhost.servertest.ServerTests.*;

/** Life, command and identity of the units of another mod, with real entities, against docs/api/ARCHITECTURE.md and UNIT_IDENTITY.md. */
final class IdentityTests {
    private IdentityTests() {}
    static ForeignUnits roster;
    static ServerPlayer ann, ben, cal; static Mercenary a, b, c; static Wolf w; static ItemStack paper, copy; static UUID person; static CompoundTag file; static ListTag saved;

    static boolean take(ServerPlayer p, LivingEntity e, int squad) { if (BannerhostApi.get().enlist(p, e) != null) return false; roster.assign(roster.unit(e).key, squad); return true; }
    static void lend(ServerPlayer owner, int squad, ServerPlayer to, boolean yes) { var q = HostStore.get().squad(owner.getUUID(), squad); if (yes) q.rights.put(to.getUUID(), new Squad.Grant("", Squad.ORDERS)); else q.rights.clear(); }
    static Vec3 spot(int x, int z) { return Vec3.atBottomCenterOf(at.offset(x, 0, z)); }
    static Mercenary hire(int x, int z, ServerPlayer p) { var m = Mercenary.TYPE.get().create(level); m.owner = p.getUUID(); m.level = 7; m.moveTo(spot(x, z)); level.addFreshEntity(m); return m; }
    static MilitaryOrder guard(int x, int z) { return new MilitaryOrder(UUID.randomUUID(), MilitaryOrder.GUARD, MilitaryOrder.Urgency.COMMAND, null, null, GlobalPos.of(level.dimension(), at.offset(x, 0, z)), null); }
    static MilitaryOrder attack(Entity e) { return new MilitaryOrder(UUID.randomUUID(), MilitaryOrder.ATTACK, MilitaryOrder.Urgency.COMMAND, null, null, null, e.getUUID()); }
    static Unit.Key key() { return new Unit.Key(ForBannerhost.MERCENARY, person); }
    static Unit entry() { return roster.unit(key()); }
    static UnitState state() { return entry() == null ? null : roster.state(entry()); }
    static int squad() { return entry() == null ? -1 : entry().squad; }
    static Outcome tell(ServerPlayer p, MilitaryOrder o) { return roster.order(p, key(), o); }
    static long active() { long n = 0; for (var e : level.getAllEntities()) if (e instanceof Mercenary m && m.isAlive() && person.equals(m.person) && roster.unit(m) != null) n++; return n; }
    static String say() { var e = entry(); return e == null ? "not on the roster" : state() + ", squad " + e.squad + (e.held() != null ? ", commanded" : "") + (e.revoked() ? ", taken back" : "") + (e.reason() == null ? "" : ", " + e.reason().getString()); }
    static void begin() { at = nextSite(); roster = HostStore.get().foreign; roster.stop(); roster.load(new ListTag()); roster.start(); Company.clear(); ForBannerhost.TEAMS.clear(); for (var p : List.of(ann, ben, cal)) for (int i = 1; i <= Squad.MOST; i++) HostStore.get().squad(p.getUUID(), i).rights.clear(); Trickster.reset(ann.getUUID()); }
    /** Ann's man in her third squad with an order. */
    static void annsMan() { begin(); a = hire(0, 0, ann); take(ann, a, 3); person = a.person; tell(ann, guard(3, 3)); }
    static CompoundTag body(Mercenary m) { return m.saveWithoutId(new CompoundTag()); }
    /** Gone as if the game had crashed: nobody is told. */
    static void vanish(Mercenary m) { roster.load(new ListTag()); m.discard(); }
    static Mercenary wake(CompoundTag saved) { var m = Mercenary.TYPE.get().create(level); m.load(saved); level.addFreshEntity(m); return m; }
    static void restart(ListTag saved) { roster.load(saved); roster.start(); }

    static void add(Script t) {
        t.section("unit").run(() -> { at = nextSite(); ann = HostTests.enter("UnitAnn", 0); ben = HostTests.enter("UnitBen", 1); cal = HostTests.enter("UnitCal", 2); });
        // ---- life ----
        t.section("unit: packed").run(IdentityTests::annsMan).pause(60).check("he goes where Ann says", () -> a.distanceToSqr(spot(3, 3)) < 9 && entry().held() != null, IdentityTests::say)
         .run(() -> paper = a.pack()).pause(2).check("packed he keeps his squad and has no order", () -> state() == UnitState.PACKED && squad() == 3 && entry().held() == null && tell(ann, guard(0, 0)) == Outcome.ABSENT, IdentityTests::say)
         .run(() -> b = Mercenary.unpack(level, spot(1, 1), paper, ann.getUUID())).pause(2).check("in a new body he is back in his squad, without an order", () -> (roster.unit(b) != null) && b != a && squad() == 3 && ForBannerhost.order(b) == null && b.level == 7, IdentityTests::say)
         .check("and listens", () -> tell(ann, guard(0, 0)) == Outcome.OBEYS && ForBannerhost.order(b) != null, IdentityTests::say);
        t.section("unit: revived").run(() -> { annsMan(); Mercenary.townHall = new ArrayList<>(); a.hurt(level.damageSources().generic(), 1000); }).pause(25).check("he waits for a priest", () -> state() == UnitState.AWAITING_REVIVAL && squad() == 3, IdentityTests::say)
         .run(() -> b = Mercenary.revive(level, spot(1, 1), Mercenary.townHall.get(0), ann.getUUID())).pause(2).check("and comes back to his squad", () -> (roster.unit(b) != null) && squad() == 3, IdentityTests::say);
        t.section("unit: revived at once").run(() -> { annsMan(); Mercenary.townHall = new ArrayList<>(); a.hurt(level.damageSources().generic(), 1000); b = Mercenary.revive(level, spot(1, 1), Mercenary.townHall.get(0), ann.getUUID()); }).pause(22)
         .check("the old body, still falling, is no obstacle", () -> (roster.unit(b) != null) && !(roster.unit(a) != null) && active() == 1 && squad() == 3, IdentityTests::say);
        t.section("unit: dead").run(() -> { annsMan(); a.hurt(level.damageSources().generic(), 1000); }).pause(25).check("the mod says he is dead for good", () -> state() == UnitState.PERMANENTLY_DEAD && squad() == 0, IdentityTests::say);
        t.section("unit: a mod that cannot tell").run(() -> { annsMan(); Company.tells = false; paper = a.pack(); }).pause(2).check("he is not here, and nothing is lost", () -> state() == UnitState.TEMPORARILY_UNAVAILABLE && squad() == 3, IdentityTests::say)
         .run(() -> b = Mercenary.unpack(level, spot(1, 1), paper, ann.getUUID())).pause(2).check("until he is back", () -> (roster.unit(b) != null) && squad() == 3, IdentityTests::say);
        t.section("unit: died in the item").run(() -> { annsMan(); paper = a.pack(); }).pause(2).run(() -> { Company.DEAD.add(person); roster.look(); }).check("the army screen asks again", () -> state() == UnitState.PERMANENTLY_DEAD, IdentityTests::say);
        t.section("unit: asleep").run(() -> { annsMan(); file = body(a); saved = roster.save(); vanish(a); restart(saved); }).check("he is known to sleep", () -> state() == UnitState.UNLOADED, IdentityTests::say).run(() -> a = wake(file)).pause(2)
         .check("awake he has his order again", () -> (roster.unit(a) != null) && squad() == 3 && ForBannerhost.order(a) != null && entry().held() != null, IdentityTests::say);

        // ---- one person, one body ----
        t.section("unit: copied contract").run(() -> { annsMan(); paper = a.pack(); copy = paper.copy(); }).pause(2).run(() -> { b = Mercenary.unpack(level, spot(1, 1), paper, ann.getUUID()); c = Mercenary.unpack(level, spot(4, 4), copy, ann.getUUID()); }).pause(2)
         .check("the mod makes the second somebody new, and he is not on the roster", () -> (roster.unit(b) != null) && roster.unit(c) == null && active() == 1 && !c.person.equals(person), IdentityTests::say);
        t.section("unit: two bodies").run(() -> { annsMan(); var t2 = body(a); t2.remove("UUID"); t2.putUUID("UUID", UUID.randomUUID()); before = ForBannerhost.offers; b = wake(t2); }).pause(2).check("the second gets no command, not even for a moment", () -> (roster.unit(a) != null) && !(roster.unit(b) != null) && ForBannerhost.offers == before, IdentityTests::say).pause(25).check("only the one the mod names is commanded", () -> b.person.equals(person) && (roster.unit(a) != null) && !(roster.unit(b) != null) && active() == 1, IdentityTests::say)
         .run(() -> Company.BODIES.put(person, b.getUUID())).pause(25).check("if it names the other, command goes over", () -> (roster.unit(b) != null) && !(roster.unit(a) != null) && ForBannerhost.order(a) == null && ForBannerhost.order(b) != null && squad() == 3, IdentityTests::say);

        // ---- who may command ----
        t.section("unit: sold").run(() -> { annsMan(); lend(ann, 3, cal, true); paper = a.pack(); }).pause(2).run(() -> b = Mercenary.unpack(level, spot(1, 1), paper, ben.getUUID())).pause(2)
         .check("he is on nobody's roster", () -> entry() == null && ForBannerhost.order(b) == null, IdentityTests::say).check("nothing of Ann's is left", () -> !roster.save().toString().contains(NbtUtils.createUUID(ann.getUUID()).toString()), () -> "")
         .check("Ben takes him in himself, Ann cannot", () -> !take(ann, b, 3) && take(ben, b, 1) && tell(ben, guard(0, 0)) == Outcome.OBEYS && tell(ann, guard(0, 0)) == Outcome.NO_RIGHT && tell(cal, guard(0, 0)) == Outcome.NO_RIGHT, IdentityTests::say)
         .run(() -> paper = b.pack()).pause(2).run(() -> c = Mercenary.unpack(level, spot(1, 1), paper, ann.getUUID())).pause(2).check("bought back he does not return to the old squad", () -> entry() == null, IdentityTests::say);
        t.section("unit: given away under command").run(() -> { annsMan(); a.owner = ben.getUUID(); }).check("the very next order of the old owner fails", () -> tell(ann, guard(0, 0)) == Outcome.NO_RIGHT && entry() == null && ForBannerhost.order(a) == null, IdentityTests::say)
         .run(() -> { annsMan(); a.owner = ben.getUUID(); }).pause(25).check("and without any order he is let go within a second", () -> entry() == null && ForBannerhost.order(a) == null, IdentityTests::say);
        t.section("unit: lent").run(() -> { annsMan(); lend(ann, 3, cal, true); }).check("lending is not enough if his mod says no", () -> tell(cal, guard(0, 0)) == Outcome.NO_RIGHT, IdentityTests::say)
         .check("with both it works", () -> { ForBannerhost.TEAMS.add(List.of(ann.getUUID(), cal.getUUID())); return tell(cal, guard(0, 0)) == Outcome.OBEYS; }, IdentityTests::say).check("his mod alone is not enough either", () -> { lend(ann, 3, cal, false); return tell(cal, guard(0, 0)) == Outcome.NO_RIGHT; }, IdentityTests::say);
        t.section("unit: taking in").run(() -> { begin(); a = hire(0, 0, ann); b = hire(2, 0, ann); b.civilian = true; }).check("only the owner, and only soldiers", () -> !take(ben, a, 1) && !take(ann, b, 1) && take(ann, a, 1) && roster.units().size() == 1, () -> roster.units().size());

        // ---- whose order counts ----
        t.section("unit: the mod takes command back").run(() -> { annsMan(); a.baton(at.offset(-4, 0, -4)); }).pause(25).check("the baton counts, and Bannerhost knows why", () -> entry().held() == null && entry().revoked() && entry().reason() != null && a.baton != null && squad() == 3, IdentityTests::say)
         .check("a patrol does not take him from it", () -> roster.order(null, key(), guard(2, 2)) == Outcome.REFUSED && a.baton != null, IdentityTests::say).pause(25).check("nor does time", () -> a.baton != null && ForBannerhost.order(a) == null, IdentityTests::say)
         .run(() -> { file = body(a); saved = roster.save(); vanish(a); restart(saved); a = wake(file); a.baton = at; }).pause(25).check("nor a restart", () -> a.baton != null && ForBannerhost.order(a) == null && entry().revoked(), IdentityTests::say)
         .check("a player's order does", () -> tell(ann, guard(1, 1)) == Outcome.OBEYS && a.baton == null && !entry().revoked(), IdentityTests::say);
        t.section("unit: needs of his own").run(() -> { annsMan(); a.hungry = true; }).pause(25).check("he pauses, and the player can read it", () -> entry().held() != null && entry().reason() != null && entry().reason().getString().equals("hungry") && tell(ann, guard(5, 0)) == Outcome.WAITS, IdentityTests::say)
         .run(() -> a.hungry = false).pause(70).check("and goes on by himself", () -> entry().reason() == null && a.distanceToSqr(spot(5, 0)) < 9, IdentityTests::say);
        t.section("unit: refused").run(() -> { annsMan(); b = hire(6, 0, ann); }).check("what he refuses does not cost him the order he has", () -> { var o = ForBannerhost.order(a); return tell(ann, attack(b)) == Outcome.REFUSED && ForBannerhost.order(a) == o && entry().standing() == o && entry().held() != null; }, IdentityTests::say);
        t.section("unit: attack").run(() -> { annsMan(); var z = EntityType.PIG.create(level); z.moveTo(spot(6, 6)); level.addFreshEntity(z); pig = z; tell(ann, attack(z)); }).pause(25).check("he is after it", () -> a.getTarget() == pig && entry().held() != null, IdentityTests::say)
         .run(() -> pig.discard()).pause(25).run(() -> a.setTarget(null)).pause(25).check("then the order before is given again", () -> ForBannerhost.order(a) == entry().standing() && ForBannerhost.order(a).kind().equals(MilitaryOrder.GUARD) && entry().held() != null, IdentityTests::say);
        t.section("unit: what he cannot").run(() -> { annsMan(); a.medic = true; pig = EntityType.PIG.create(level); pig.moveTo(spot(6, 6)); level.addFreshEntity(pig); }).check("is not even offered", () -> { int n = ForBannerhost.offers; return tell(ann, attack(pig)) == Outcome.CANNOT && ForBannerhost.offers == n && entry().held() != null; }, IdentityTests::say).run(() -> pig.discard());
        t.section("unit: another trade").run(() -> { annsMan(); a.civilian = true; }).pause(25).check("a civilian is left alone but not forgotten", () -> entry().held() == null && ForBannerhost.order(a) == null && squad() == 3 && tell(ann, guard(0, 0)) == Outcome.WAITS, IdentityTests::say)
         .run(() -> a.civilian = false).pause(25).check("a soldier again, he goes on", () -> entry().held() != null && ForBannerhost.order(a) != null, IdentityTests::say);
        t.section("unit: let go").run(() -> { annsMan(); roster.dismiss(key()); }).check("he lives his own life", () -> ForBannerhost.order(a) == null && entry() == null && a.isAlive() && a.owner.equals(ann.getUUID()), IdentityTests::say);

        // ---- mods come and go ----
        t.section("unit: integration taken away").run(() -> { annsMan(); off(ForBannerhost.MERCENARY.toString()); }).pause(105).check("switched off in the settings he is free at once, not here and not dead", () -> state() == UnitState.TEMPORARILY_UNAVAILABLE && squad() == 3 && ForBannerhost.order(a) == null && a.isAlive(), IdentityTests::say)
         .run(() -> { saved = roster.save(); vanish(a); restart(saved.copy()); }).check("saved as it was", () -> roster.save().equals(saved), () -> roster.save()).run(() -> { off(); a = hireAgain(); }).pause(105).check("with it back he is in his squad", () -> roster.unit(a) != null && squad() == 3, IdentityTests::say);
        t.section("unit: Bannerhost taken away").run(IdentityTests::annsMan).check("nothing of it is saved in him", () -> { var s = body(a).toString().toLowerCase(Locale.ROOT); return !s.contains("bannerhost") && !s.contains("squad") && !s.contains("military"); }, () -> "");
        t.section("unit: the simplest adapter").run(() -> { begin(); w = EntityType.WOLF.create(level); w.tame(ann); w.moveTo(spot(0, 0)); level.addFreshEntity(w); }).check("a tamed wolf obeys", () -> take(ann, w, 2) && roster.order(ann, roster.unit(w).key, guard(1, 1)) == Outcome.OBEYS && roster.order(ann, roster.unit(w).key, attack(ann)) == Outcome.CANNOT, () -> "")
         .run(() -> w.hurt(level.damageSources().generic(), 1000)).pause(25).check("and is dead when it is dead", () -> roster.units().iterator().next().state == UnitState.PERMANENTLY_DEAD, () -> "");
        t.section("unit: strange data").run(() -> { annsMan(); saved = roster.save(); saved.getCompound(0).putString("State", "ON_THE_MOON"); var bad = new CompoundTag(); bad.putString("Adapter", "No Good"); saved.add(bad); vanish(a); roster.load(saved); })
         .check("harms nobody, and what cannot be read is kept", () -> roster.units().size() == 1 && roster.units().iterator().next().state == UnitState.TEMPORARILY_UNAVAILABLE && roster.save().size() == 2, () -> roster.save());
        CommandTests.add(t);

        // ---- crashes: roster, chunk, player and the mod's list are each saved at a time of their own ----
        for (boolean late : new boolean[]{false, true}) for (boolean list : new boolean[]{false, true}) for (int world = 0; world < 3; world++) for (boolean contractFirst : world == 2 ? new boolean[]{false, true} : new boolean[]{false}) crash(t, late, world, list, contractFirst);
        t.run(() -> { begin(); for (var p : List.of(ann, ben, cal)) HostTests.leave(p); });
    }
    static Pig pig; static int before;
    /** Settings file: these adapters are off. */
    static void off(String... ids) { com.kuroneko87.bannerhost.Config.ADAPTERS_OFF.set(List.of(ids)); }
    private static Mercenary hireAgain() { var m = Mercenary.TYPE.get().create(level); m.owner = ann.getUUID(); m.person = person; m.moveTo(spot(0, 0)); level.addFreshEntity(m); return m; }

    /** @param late roster saved after packing. @param world 0 the old body, 1 the contract, 2 both. @param list the mod's own list still has the old body */
    private static void crash(Script t, boolean late, int world, boolean list, boolean contractFirst) {
        var saves = new ListTag[2]; var old = new UUID[1];
        t.section("unit: crash").run(() -> { annsMan(); saves[0] = roster.save(); file = body(a); old[0] = a.getUUID(); paper = a.pack(); }).pause(2).run(() -> { saves[1] = roster.save(); restart(saves[late ? 1 : 0]); Company.LOADED.clear(); Company.PACKED.clear(); Company.BODIES.clear(); if (list) Company.BODIES.put(person, old[0]); });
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
        t.section("unit over a restart").run(() -> { at = PLACE; for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) level.setChunkForced((at.getX() >> 4) + x, (at.getZ() >> 4) + z, true); }).pause(80).run(() -> {
            ann = HostTests.enter("UnitAnn", 0); ben = cal = ann; begin(); at = PLACE; a = hire(0, 0, ann); take(ann, a, 3); person = a.person; tell(ann, guard(2, 2)); b = hire(4, 0, ann); take(ann, b, 5); paper = b.pack();
            level.setBlockAndUpdate(PLACE.offset(0, 0, 5), Blocks.CHEST.defaultBlockState()); var chest = (ChestBlockEntity) level.getBlockEntity(PLACE.offset(0, 0, 5)); chest.setItem(0, paper); chest.setItem(1, paper.copy());
        }).pause(20).check("one stands, one is in the chest", () -> (roster.unit(a) != null) && roster.units().size() == 2, IdentityTests::say)
         .run(() -> { var l = new CompoundTag(); Company.BODIES.forEach((p, x) -> l.putUUID(p.toString(), x)); l.putUUID("Ann", ann.getUUID()); NbtIo.write(l, path("list")); });
    }
    static UUID annId;
    static void before() {
        try { Company.clear(); var l = NbtIo.read(path("list")); for (var k : l.getAllKeys()) if (k.equals("Ann")) annId = l.getUUID(k); else Company.BODIES.put(UUID.fromString(k), l.getUUID(k));
            // As if a newer version had written the file in the meantime.
            var t = NbtIo.readCompressed(future(""), NbtAccounter.unlimitedHeap()); t.putInt("DataVersion", 99); var x = new CompoundTag(); x.putString("Siege", "engines"); t.put("Future", x); NbtIo.writeCompressed(t, future(""));
        }
        catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
    }
    static Path future(String end) { return Path.of("world", "data", "bannerhost.dat" + end); }
    static CompoundTag open(Path p) { try { return NbtIo.readCompressed(p, NbtAccounter.unlimitedHeap()); } catch (java.io.IOException e) { return new CompoundTag(); } }
    static void read(Script t) {
        t.section("unit over a restart").run(() -> { at = PLACE; roster = HostStore.get().foreign; }).until(200, () -> roster.units().stream().anyMatch(e -> e.state == UnitState.ACTIVE)).pause(20)
         .check("the one who slept is awake, in his squad and under his order", () -> { var e = roster.units().stream().filter(x -> x.state == UnitState.ACTIVE).findFirst().orElseThrow(); person = e.key.person(); return e.squad == 3 && e.held() != null && ForBannerhost.order(Company.find(person)) != null; }, IdentityTests::say)
         .run(() -> { var chest = (ChestBlockEntity) level.getBlockEntity(PLACE.offset(0, 0, 5)); b = Mercenary.unpack(level, spot(4, 0), chest.getItem(0), annId); c = Mercenary.unpack(level, spot(5, 0), chest.getItem(1), annId); }).pause(25)
         .check("the one in the chest comes back once", () -> (roster.unit(b) != null) && roster.unit(b).squad == 5 && roster.unit(c) == null, IdentityTests::say)
         .run(() -> { HostStore.touch(); server.saveEverything(true, true, true); }).check("a file from a newer version is kept, and what this one does not know is written back", () -> open(future("_newer")).getInt("DataVersion") == 99 && open(future("")).getCompound("Future").getString("Siege").equals("engines") && open(future("")).getList("Units", Tag.TAG_COMPOUND).size() == 2, () -> open(future("")).getAllKeys());
    }
}
