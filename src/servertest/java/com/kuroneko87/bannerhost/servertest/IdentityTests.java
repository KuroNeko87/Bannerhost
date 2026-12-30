// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.api.unit.*;
import com.kuroneko87.bannerhost.servertest.Mercenary.Roster;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Path;
import java.util.*;

import static com.kuroneko87.bannerhost.servertest.ServerTests.*;

/** The lifecycle contract of docs/api/UNIT_IDENTITY.md, tried with real entities of another mod's making. */
final class IdentityTests {
    private IdentityTests() {}
    static final UUID ANN = UUID.nameUUIDFromBytes("Ann".getBytes()), BEN = UUID.nameUUIDFromBytes("Ben".getBytes()), CAL = UUID.nameUUIDFromBytes("Cal".getBytes());
    static Mercenary a, b, c; static ItemStack paper, copy; static UUID person, body; static CompoundTag file;

    static Vec3 spot(int x, int z) { return Vec3.atBottomCenterOf(at.offset(x, 0, z)); }
    static Mercenary hire(int x, int z, UUID owner) { var m = Mercenary.TYPE.get().create(level); m.owner = owner; m.level = 7; m.moveTo(spot(x, z)); level.addFreshEntity(m); return m; }
    static UnitState state() { return Roster.ledger.state(new UnitLedger.Key(Mercenary.ADAPTER, person)); }
    static UnitLedger.Entry entry() { return Roster.ledger.entries.get(new UnitLedger.Key(Mercenary.ADAPTER, person)); }
    static long active() { long n = 0; for (var e : level.getAllEntities()) if (e instanceof Mercenary m && m.isAlive() && m.ticket != null && m.ticket.unitId().equals(person) && Roster.commanded(m)) n++; return n; }
    static String tell(Mercenary m) { return m == null ? "nobody" : (Roster.commanded(m) ? "commanded" : "not commanded, " + m.refused) + ", ticket " + (m.ticket == null ? "none" : m.ticket.incarnation()) + (Roster.commanded(m) ? ", squad " + Roster.entry(m).squad : ""); }
    static void fresh() { at = nextSite(); Roster.reset(); }
    /** Ann's man in her third squad with an order. */
    static void annsMan() { fresh(); a = hire(0, 0, ANN); Roster.enlist(a, 3); person = a.ticket.unitId(); body = a.getUUID(); Roster.order(a, ANN, at.offset(3, 0, 3)); }
    static ItemStack twin(ItemStack s) { return s.copy(); }
    /** Out of the world without anybody being told, as if the game had crashed. */
    static void vanish(Mercenary m) { Roster.on = false; m.discard(); Roster.on = true; }
    static CompoundTag body(Mercenary m) { return m.saveWithoutId(new CompoundTag()); }
    static Mercenary wake(CompoundTag saved) { var m = Mercenary.TYPE.get().create(level); m.load(saved); level.addFreshEntity(m); return m; }

    static void add(Script t) {
        t.section("identity: packed").run(IdentityTests::annsMan).pause(60)
         .check("he obeys Ann and nobody else", () -> Roster.commanded(a) && a.distanceToSqr(spot(3, 3)) < 9 && !Roster.order(a, BEN, at), () -> tell(a))
         .run(() -> paper = a.pack()).check("packed, he is off duty but keeps his squad", () -> state() == UnitState.PACKED && entry().squad == 3 && active() == 0 && entry().order == null, () -> state() + " squad " + entry().squad).pause(5)
         .check("and stays so", () -> state() == UnitState.PACKED, () -> state())
         .run(() -> a = Mercenary.unpack(level, spot(1, 1), paper, ANN)).pause(2)
         .check("unpacked he has another body, is the same person and back in his squad", () -> !a.getUUID().equals(body) && Roster.commanded(a) && a.ticket.unitId().equals(person) && Roster.entry(a).squad == 3 && entry().packed == 1 && a.level == 7, () -> tell(a) + ", packed " + entry().packed)
         .check("with no old order", () -> a.military == null, () -> a.military).check("and obeys again", () -> Roster.order(a, ANN, at) && a.military != null, () -> "");

        t.section("identity: revived").run(() -> { annsMan(); Mercenary.townHall = new ArrayList<>(); a.hurt(level.damageSources().generic(), 1000); })
         .check("he waits for a priest", () -> state() == UnitState.AWAITING_REVIVAL && Mercenary.townHall.size() == 1 && entry().squad == 3, () -> state()).pause(25)
         .check("also when his body is gone", () -> state() == UnitState.AWAITING_REVIVAL && a.isRemoved(), () -> state())
         .run(() -> b = Mercenary.revive(level, spot(1, 1), Mercenary.townHall.get(0), ANN)).pause(2)
         .check("revived he is the same person in his squad", () -> Roster.commanded(b) && b.ticket.unitId().equals(person) && !b.getUUID().equals(body) && Roster.entry(b).squad == 3 && entry().revived == 1 && b.getHealth() == b.getMaxHealth() / 2, () -> tell(b) + ", revived " + entry().revived);
        t.section("identity: revived at once").run(() -> { annsMan(); Mercenary.townHall = new ArrayList<>(); a.hurt(level.damageSources().generic(), 1000); b = Mercenary.revive(level, spot(1, 1), Mercenary.townHall.get(0), ANN); }).pause(2)
         .check("his old body, still falling, does not keep him out", () -> Roster.commanded(b) && !a.isRemoved(), () -> tell(b)).pause(25).check("nor harm him when it disappears", () -> Roster.commanded(b) && state() == UnitState.ACTIVE, () -> tell(b));

        t.section("identity: dead").run(() -> { annsMan(); paper = a.contract(); a.hurt(level.damageSources().generic(), 1000); }).pause(25)
         .check("without a town hall he is dead for good", () -> state() == UnitState.PERMANENTLY_DEAD, () -> state())
         .run(() -> b = Mercenary.unpack(level, spot(1, 1), paper, ANN)).pause(25).check("a copy made in his lifetime does not bring him back", () -> !Roster.commanded(b) && b.refused == Refusal.PERMANENTLY_DEAD && b.isAlive() && state() == UnitState.PERMANENTLY_DEAD, () -> tell(b));
        t.section("identity: lost").run(() -> { annsMan(); paper = a.pack(); Roster.ledger.lost(entry().key); }).check("a burned contract is a death", () -> state() == UnitState.PERMANENTLY_DEAD, () -> state());

        t.section("identity: sold as a contract").run(() -> { annsMan(); Roster.lent.add(List.of(ANN, 3, CAL)); }).check("Cal may use the squad that Ann lent him", () -> Roster.order(a, CAL, at.offset(2, 0, 0)), () -> "")
         .check("the roster knows Ann as his owner", () -> Roster.ledger.save().toString().contains(NbtUtils.createUUID(ANN).toString()), () -> entry().owner)
         .run(() -> { paper = a.pack(); b = Mercenary.unpack(level, spot(1, 1), paper, BEN); }).pause(2)
         .check("he is Ben's now, in no squad", () -> Roster.commanded(b) && BEN.equals(Roster.entry(b).owner) && Roster.entry(b).squad == 0 && b.military == null && b.ticket.unitId().equals(person), () -> tell(b))
         .check("Ann and Cal have nothing to say any more", () -> !Roster.order(b, ANN, at) && !Roster.order(b, CAL, at) && Roster.order(b, BEN, at), () -> "")
         .check("nothing on the roster points to Ann", () -> !Roster.ledger.save().toString().contains(NbtUtils.createUUID(ANN).toString()), () -> entry().owner)
         .run(() -> { paper = b.pack(); c = Mercenary.unpack(level, spot(2, 2), paper, ANN); }).pause(2).check("bought back, he does not get his old squad either", () -> Roster.commanded(c) && Roster.entry(c).squad == 0, () -> tell(c));
        t.section("identity: given away in person").run(() -> { annsMan(); a.owner = BEN; Roster.ownerChanged(a); }).check("the order ends and the squad too", () -> a.military == null && Roster.entry(a).squad == 0 && Roster.entry(a).place == null && !Roster.order(a, ANN, at) && Roster.order(a, BEN, at), () -> tell(a));

        t.section("identity: copied contract").run(() -> { annsMan(); paper = a.pack(); copy = twin(paper); a = Mercenary.unpack(level, spot(1, 1), paper, ANN); b = Mercenary.unpack(level, spot(4, 4), copy, ANN); }).pause(30)
         .check("one is the soldier, the other only looks like him", () -> Roster.commanded(a) && !Roster.commanded(b) && b.refused == Refusal.DUPLICATE && active() == 1 && b.isAlive(), () -> tell(a) + " | " + tell(b))
         .check("asked beforehand the answer is the same", () -> Roster.ledger.examine(Mercenary.ADAPTER, UnitTicket.CODEC.parse(NbtOps.INSTANCE, copy.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA).copyTag().get("Ticket")).getOrThrow(), null) == Refusal.DUPLICATE, () -> "")
         .run(() -> { b.ticket = null; Roster.enlist(b, 4); }).check("taken in without the ticket he is somebody new", () -> Roster.commanded(a) && Roster.commanded(b) && !b.ticket.unitId().equals(person) && Roster.entry(a).squad == 3 && Roster.entry(b).squad == 4, () -> tell(b));
        t.section("identity: used contract").run(() -> { annsMan(); paper = a.pack(); copy = twin(paper); a = Mercenary.unpack(level, spot(1, 1), paper, ANN); }).pause(2).run(() -> { paper = a.pack(); b = Mercenary.unpack(level, spot(4, 4), copy, ANN); }).pause(2)
         .check("a copy of an earlier contract is worthless", () -> !Roster.commanded(b) && b.refused == Refusal.STALE && state() == UnitState.PACKED, () -> tell(b))
         .run(() -> a = Mercenary.unpack(level, spot(1, 1), paper, ANN)).pause(2).check("the latest counts", () -> Roster.commanded(a) && Roster.entry(a).squad == 3 && active() == 1, () -> tell(a));
        t.section("identity: called off").run(() -> { annsMan(); Roster.suspend(a, Suspension.PACKED); copy = a.contract(); }).pause(3)
         .check("somebody who was not packed after all goes on", () -> Roster.commanded(a) && state() == UnitState.ACTIVE && Roster.entry(a).squad == 3, () -> tell(a))
         .run(() -> b = Mercenary.unpack(level, spot(4, 4), copy, ANN)).pause(2).check("and the contract made in the meantime is worthless", () -> !Roster.commanded(b) && active() == 1, () -> tell(b));

        t.section("identity: asleep").run(() -> { annsMan(); copy = a.contract(); var saved = body(a); Roster.ledger.entries.get(Roster.key(a)).place = GlobalPos.of(level.dimension(), at.offset(9000, 0, 9000)); file = Roster.ledger.save(); vanish(a); Roster.restart(file); file = saved; b = Mercenary.unpack(level, spot(4, 4), copy, ANN); }).pause(50)
         .check("a copy cannot take the place of somebody asleep far away", () -> !Roster.commanded(b) && b.refused == Refusal.UNCERTAIN && state() == UnitState.UNLOADED && !level.isLoaded(entry().place.pos()), () -> tell(b) + ", " + state())
         .run(() -> a = wake(file)).pause(50).check("he wakes up and is himself, the copy is found out", () -> Roster.commanded(a) && !Roster.commanded(b) && b.refused == Refusal.DUPLICATE && Roster.entry(a).squad == 3 && a.military != null, () -> tell(a) + " | " + tell(b));

        for (boolean death : new boolean[]{false, true}) for (int i = 0; i < 4; i++) { boolean oldBody = (i & 1) != 0, item = (i & 2) != 0; for (boolean itemFirst : oldBody && item ? new boolean[]{false, true} : new boolean[]{false}) crashLeaving(t, death, oldBody, item, itemFirst); }
        for (int i = 0; i < 4; i++) { boolean newBody = (i & 1) != 0, item = (i & 2) != 0; for (boolean itemFirst : newBody && item ? new boolean[]{false, true} : new boolean[]{false}) crashComing(t, newBody, item, itemFirst); }

        t.section("identity: mod taken away").run(() -> { annsMan(); b = hire(5, 0, ANN); Roster.enlist(b, 2); paper = b.pack(); file = Roster.ledger.save(); vanish(a); Roster.restart(file); Roster.ledger.adapters.clear(); })
         .check("everybody of it is unavailable, nobody dead", () -> Roster.ledger.entries.keySet().stream().allMatch(k -> Roster.ledger.state(k) == UnitState.TEMPORARILY_UNAVAILABLE), () -> state()).pause(50)
         .check("and what is known is kept", () -> { var again = UnitLedger.load(Roster.ledger.save()); return again.entries.get(entry().key).squad == 3 && again.entries.values().stream().anyMatch(e -> e.state == UnitState.PACKED && e.squad == 2); }, () -> "")
         .run(() -> { Roster.restart(Roster.ledger.save()); c = Mercenary.unpack(level, spot(1, 1), paper, ANN); }).pause(2).check("with the mod back he returns to his squad", () -> Roster.commanded(c) && Roster.entry(c).squad == 2, () -> tell(c));
        t.section("identity: roster lost").run(() -> { annsMan(); body = a.getUUID(); var saved = body(a); vanish(a); Roster.reset(); a = wake(saved); }).pause(2)
         .check("nobody is under command by himself", () -> !Roster.commanded(a), () -> tell(a)).check("taken in again he keeps his own identity", () -> Roster.enlist(a, 1) == null && a.ticket.unitId().equals(person), () -> tell(a));
        t.section("identity: let go").run(() -> { annsMan(); Roster.ledger.dismiss(Roster.key(a)); Roster.bodies.remove(Roster.key(a)); paper = a.contract(); vanish(a); a = Mercenary.unpack(level, spot(1, 1), paper, ANN); }).pause(2)
         .check("he does not come back by himself", () -> !Roster.commanded(a) && a.refused == Refusal.DISMISSED, () -> tell(a)).check("but by hand", () -> Roster.enlist(a, 0) == null && Roster.commanded(a), () -> tell(a));
        t.section("identity: strange data").run(() -> { annsMan(); file = Roster.ledger.save(); file.getList("Units", Tag.TAG_COMPOUND).getCompound(0).putString("State", "ON_THE_MOON"); })
         .check("a state from a newer version harms nobody", () -> UnitLedger.load(file).entries.values().iterator().next().state == UnitState.TEMPORARILY_UNAVAILABLE, () -> "")
         .check("a nonsense ticket is no ticket", () -> nonsense(), () -> "");
        // What happens if a mod reuses the entity's id. Minecraft allows each id once.
        t.section("identity: same entity id").run(() -> { annsMan(); Mercenary.reuseEntityId = true; paper = a.pack(); copy = twin(paper); }).pause(2).run(() -> b = Mercenary.unpack(level, spot(1, 1), paper, ANN)).pause(2)
         .check("packed and unpacked works", () -> Roster.commanded(b) && b.getUUID().equals(body) && Roster.entry(b).squad == 3 && b.level == 7, () -> tell(b))
         .run(() -> c = Mercenary.unpack(level, spot(4, 4), copy, ANN)).pause(2).check("but Minecraft swallows a copy together with its contract", () -> level.getEntity(c.getId()) == null && level.getEntity(body) == b && active() == 1, () -> level.getEntity(body) == b ? "the copy never came" : "?");
        t.section("identity: same entity id, revived at once").run(() -> { annsMan(); Mercenary.reuseEntityId = true; Mercenary.townHall = new ArrayList<>(); a.hurt(level.damageSources().generic(), 1000); b = Mercenary.revive(level, spot(1, 1), Mercenary.townHall.get(0), ANN); }).pause(25)
         .check("Minecraft refuses him while his old body is there, and he is waited for", () -> level.getEntity(b.getId()) == null && active() == 0 && state() == UnitState.AWAITING_REVIVAL, () -> state())
         .run(() -> b = Mercenary.revive(level, spot(1, 1), Mercenary.townHall.get(0), ANN)).pause(2).check("later it works", () -> Roster.commanded(b) && Roster.entry(b).squad == 3, () -> tell(b));
        t.section("identity: by chance").check("up to 20000 changes with crashes in between: always one at most, and never locked out", () -> chance() == null, IdentityTests::chance);
        t.run(() -> { Roster.reset(); Roster.on = false; });
    }

    private static boolean nonsense() { var x = new CompoundTag(); x.putIntArray("unit", new int[]{1, 2}); x.putInt("incarnation", -4); return UnitTicket.CODEC.parse(NbtOps.INSTANCE, x).result().isEmpty(); }

    /** Packed or fallen, then a crash. The roster is written at once, the chunk and the player or town hall each at their own time. */
    private static void crashLeaving(Script t, boolean death, boolean oldBody, boolean item, boolean itemFirst) {
        var saved = new CompoundTag[1];
        t.section("identity: crash after " + (death ? "a death" : "packing")).run(() -> { annsMan(); saved[0] = body(a); if (death) { Mercenary.townHall = new ArrayList<>(); a.hurt(level.damageSources().generic(), 1000); var x = new ItemStack(Items.PAPER); x.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, CustomData.of(Mercenary.townHall.get(0))); paper = x; Mercenary.townHall = null; } else paper = a.pack();
            file = Roster.ledger.save(); if (!a.isRemoved()) vanish(a); Roster.restart(file); });
        back(t, () -> { if (oldBody) wake(saved[0]); }, () -> { if (item) Mercenary.unpack(level, spot(2, 2), paper, ANN); }, itemFirst);
        t.check("body " + (oldBody ? "still there" : "gone") + ", " + (death ? "entry" : "contract") + " " + (item ? "there" : "not there") + (itemFirst ? ", used first" : ""), () -> active() == (oldBody || item ? 1 : 0) && entry().squad == 3 && (oldBody || item || state().suspended()), () -> active() + " active, " + state());
    }
    /** Unpacked, then a crash. */
    private static void crashComing(Script t, boolean newBody, boolean item, boolean itemFirst) {
        var saved = new CompoundTag[1];
        t.section("identity: crash after unpacking").run(() -> { annsMan(); paper = a.pack(); a = Mercenary.unpack(level, spot(1, 1), paper, ANN); }).pause(2).run(() -> { saved[0] = body(a); file = Roster.ledger.save(); vanish(a); Roster.restart(file); });
        back(t, () -> { if (newBody) wake(saved[0]); }, () -> { if (item) Mercenary.unpack(level, spot(2, 2), paper, ANN); }, itemFirst);
        t.check("body " + (newBody ? "there" : "not there") + ", contract " + (item ? "still there" : "used up") + (itemFirst ? ", used first" : ""), () -> active() == (newBody || item ? 1 : 0) && entry().squad == 3 && (newBody || item || state() == UnitState.TEMPORARILY_UNAVAILABLE), () -> active() + " active, " + state());
    }
    private static void back(Script t, Script.Act one, Script.Act two, boolean turned) { t.run(turned ? two : one).pause(2).run(turned ? one : two).pause(50); }

    /**
     * The rules alone, against a simple picture of a world: bodies and contracts that exist. Each step may be followed by a crash that
     * undoes the last change of the chunk, of the player, or of both.
     */
    static String chance() {
        var r = new Random(87); var id = Mercenary.ADAPTER; var here = GlobalPos.of(level.dimension(), BlockPos.ZERO);
        for (int life = 0; life < 400; life++) {
            var l = Roster.fresh(); var first = UUID.randomUUID(); var tick = l.enlist(id, null, first, ANN, here).ticket(); var key = new UnitLedger.Key(id, tick.unitId());
            Map<UUID, UnitTicket> bodies = new HashMap<>(Map.of(first, tick)); List<UnitTicket> papers = new ArrayList<>();
            for (int step = 0; step < 50; step++) {
                var oldBodies = new HashMap<>(bodies); var oldPapers = new ArrayList<>(papers);
                if (l.live.containsKey(key)) { var x = l.live.get(key); var n = l.suspend(key, r.nextBoolean() ? Suspension.PACKED : Suspension.AWAITING_REVIVAL, 0); bodies.remove(x); papers.add(n); }
                else if (!papers.isEmpty()) { var p = papers.get(r.nextInt(papers.size())); var x = UUID.randomUUID(); var ans = l.claim(id, p, x, ANN, here); if (ans.refusal() == null) { papers.remove(p); bodies.put(x, ans.ticket()); } }
                if (r.nextInt(3) == 0) { // crash
                    if (r.nextBoolean()) bodies = oldBodies; if (r.nextBoolean()) papers = oldPapers;
                    l = UnitLedger.load(l.save()); l.adapters.add(id);
                    var wake = new ArrayList<>(bodies.keySet()); Collections.shuffle(wake, r); boolean paperFirst = r.nextBoolean(); var one = new ArrayList<UUID>();
                    for (int turn = 0; turn < 2; turn++) {
                        if (turn == 0 == paperFirst) { for (var p : List.copyOf(papers)) { var x = UUID.randomUUID(); var ans = l.claim(id, p, x, ANN, here); if (ans.refusal() == null) { papers.remove(p); bodies.put(x, ans.ticket()); one.add(x); } } }
                        else for (var x : wake) { var ans = l.claim(id, bodies.get(x), x, ANN, here); if (ans.refusal() == null) { bodies.put(x, ans.ticket()); one.add(x); } }
                    }
                    if (one.isEmpty()) { l.missing(key); for (var p : List.copyOf(papers)) { var x = UUID.randomUUID(); var ans = l.claim(id, p, x, ANN, here); if (ans.refusal() == null) { papers.remove(p); bodies.put(x, ans.ticket()); one.add(x); } } }
                    if (one.size() > 1) return "life " + life + " step " + step + ": " + one.size() + " at once";
                    if (one.isEmpty() && !(bodies.isEmpty() && papers.isEmpty())) return "life " + life + " step " + step + ": locked out, " + l.entries.get(key).state + " " + l.entries.get(key).incarnation + ", papers " + papers + ", bodies " + bodies;
                    // Impostors are of no interest any more. If nothing is left, this life is over.
                    bodies.keySet().retainAll(one); papers.clear();
                    if (one.isEmpty()) break;
                }
            }
        }
        return null;
    }

    // ---- over a real restart ----

    static final BlockPos PLACE = new BlockPos(3000, -60, 3000);
    static Path path() { return Path.of("identity-ledger.dat"); }
    static void write(Script t) {
        t.section("identity over a restart").run(() -> { at = PLACE; for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) level.setChunkForced((at.getX() >> 4) + x, (at.getZ() >> 4) + z, true); }).pause(80).run(() -> {
            Roster.reset(); a = hire(0, 0, ANN); Roster.enlist(a, 3); a.setCustomName(net.minecraft.network.chat.Component.literal("Asleep")); Roster.order(a, ANN, at.offset(2, 0, 2));
            b = hire(4, 0, ANN); Roster.enlist(b, 5); b.setCustomName(net.minecraft.network.chat.Component.literal("Packed")); var p = b.pack();
            level.setBlockAndUpdate(PLACE.offset(0, 0, 5), Blocks.CHEST.defaultBlockState()); var chest = (ChestBlockEntity) level.getBlockEntity(PLACE.offset(0, 0, 5)); chest.setItem(0, p); chest.setItem(1, p.copy());
        }).pause(20).check("one stands, one is in the chest", () -> Roster.commanded(a) && Roster.ledger.entries.size() == 2, () -> tell(a))
         .run(() -> { NbtIo.write(Roster.ledger.save(), path()); });
    }
    static void before() { try { Roster.reset(); Roster.restart(NbtIo.read(path())); Roster.on = true; } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); } }
    static void read(Script t) {
        t.section("identity over a restart").run(() -> at = PLACE).until(200, () -> !Roster.bodies.isEmpty()).pause(20)
         .check("the one who slept is awake, in his squad and under his order", () -> { a = Roster.bodies.values().stream().findFirst().orElse(null); return a != null && a.getCustomName().getString().equals("Asleep") && Roster.entry(a).squad == 3 && a.military != null; }, () -> tell(a))
         .run(() -> { var chest = (ChestBlockEntity) level.getBlockEntity(PLACE.offset(0, 0, 5)); b = Mercenary.unpack(level, spot(4, 0), chest.getItem(0), ANN); c = Mercenary.unpack(level, spot(5, 0), chest.getItem(1), ANN); }).pause(25)
         .check("the one in the chest comes back once", () -> Roster.commanded(b) && Roster.entry(b).squad == 5 && !Roster.commanded(c) && c.refused == Refusal.DUPLICATE, () -> tell(b) + " | " + tell(c));
    }
}
