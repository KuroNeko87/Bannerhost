// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.api.BannerhostApi;
import com.kuroneko87.bannerhost.api.order.*;
import com.kuroneko87.bannerhost.api.unit.*;
import com.kuroneko87.bannerhost.foreign.*;
import com.kuroneko87.bannerhost.foreign.ForeignUnits.Outcome;
import com.kuroneko87.bannerhost_example.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.animal.Wolf;

import java.util.*;

import static com.kuroneko87.bannerhost.servertest.IdentityTests.*;
import static com.kuroneko87.bannerhost.servertest.IdentityTests.a;
import static com.kuroneko87.bannerhost.servertest.ServerTests.*;

/** Whose order counts when two mods speak to the same soldier: old messages, repetition, lost rights, broken adapters, threads. */
final class CommandTests {
    private CommandTests() {}
    static Fox f; static MilitaryOrder kept; static Random dice; static int wrong, turns; static String who = "", note = ""; static Throwable thrown; static Wolf dog;
    static Fox fox() { var x = EntityType.FOX.create(level); x.setNoAi(true); x.setPersistenceRequired(); x.moveTo(spot(0, 0)); level.addFreshEntity(x); return x; }
    static void annsFox() { begin(); f = fox(); take(ann, f, 3); fox(guard(1, 1)); }
    static Unit.Key id() { return new Unit.Key(Trickster.ID, f.getUUID()); }
    static Unit unit() { return roster.unit(id()); }
    static Outcome fox(MilitaryOrder o) { return roster.order(ann, id(), o); }
    static MilitaryOrder now() { return Trickster.seat.order(level.getGameTime()); }
    static String tale() { var u = unit(); return Trickster.offered.size() + " offers, " + Trickster.released.size() + " releases " + Trickster.why + ", " + Trickster.checks + " checks, " + (u == null ? "not on the roster" : roster.state(u) + ", " + (u.held() == null ? "free" : "commanded") + (u.reason() == null ? "" : ", " + u.reason().getString())) + note; }
    /** Both sides agree who commands: the same order, or none. */
    static boolean agree() { var u = unit(); var o = now(); return u == null || u.held() == null ? o == null : o != null && o.id().equals(u.held().id()); }

    static void add(Script t) {
        t.section("command: old messages").run(() -> { annsFox(); kept = now(); fox(guard(2, 2)); }).check("a new order replaces the old one, without a release", () -> !now().id().equals(kept.id()) && Trickster.released.isEmpty() && agree(), CommandTests::tale)
         .check("an old release does nothing", () -> { var o = now(); Trickster.seat.leave(kept); return now() == o; }, CommandTests::tale).check("nor does an old question", () -> !Trickster.seat.renew(kept, level.getGameTime()) && agree(), CommandTests::tale)
         .check("the same order given twice has two numbers", () -> { var o = guard(2, 2); fox(o); var one = now(); fox(o); return !one.id().equals(now().id()) && agree(); }, CommandTests::tale)
         .run(() -> { a = hire(4, 0, ann); take(ann, a, 3); person = a.person; tell(ann, guard(3, 3)); kept = ForBannerhost.order(a); tell(ann, guard(5, 5)); new ForBannerhost().release(a, kept, Release.DISCHARGED); }).check("in the example mod too", () -> ForBannerhost.order(a) != null && entry().held().id().equals(ForBannerhost.order(a).id()), IdentityTests::say)
         .run(() -> { kept = ForBannerhost.order(a); a.baton(at); new ForBannerhost().release(a, kept, Release.DISCHARGED); }).check("and it does not take the mod's own order away", () -> a.baton != null, IdentityTests::say);

        t.section("command: a new order in the middle of another").run(() -> { annsFox(); Trickster.meanwhile.put("offer", () -> fox(guard(7, 7))); fox(guard(2, 2)); }).check("the later one counts, on both sides", () -> agree() && now().post().pos().equals(at.offset(7, 0, 7)) && Trickster.why.equals(List.of(Release.NO_ORDER)), CommandTests::tale)
         .run(() -> { annsFox(); Trickster.meanwhile.put("check", () -> fox(guard(7, 7))); }).pause(25).check("also during a question", () -> agree() && now().post().pos().equals(at.offset(7, 0, 7)) && !unit().revoked(), CommandTests::tale)
         .run(() -> { annsFox(); Trickster.meanwhile.put("release", () -> fox(guard(7, 7))); Trickster.allowed = true; roster.dismiss(id()); }).check("during a release he is still let go", () -> unit() == null && now() == null, CommandTests::tale)
         .run(() -> { annsFox(); Trickster.meanwhile.put("offer", () -> roster.dismiss(id())); fox(guard(2, 2)); }).check("let go during an offer he keeps no order", () -> unit() == null && now() == null, CommandTests::tale)
         .run(() -> { annsFox(); Trickster.meanwhile.put("offer", () -> { Trickster.owner = ben.getUUID(); BannerhostApi.get().changed(Trickster.ID, f.getUUID()); }); fox(guard(2, 2)); }).pause(2).check("sold during an offer he is free in the next tick", () -> unit() == null && now() == null, CommandTests::tale)
         .run(() -> { annsFox(); Trickster.meanwhile.put("offer", () -> f.discard()); fox(guard(2, 2)); }).pause(2).check("gone during an offer, nothing breaks", () -> now() == null && (unit() == null || unit().held() == null), CommandTests::tale);

        t.section("command: everything twice").run(() -> { annsFox(); kept = now(); }).check("taking in again changes nothing", () -> { int n = Trickster.offered.size(); for (int i = 0; i < 5; i++) if (BannerhostApi.get().enlist(ann, f) != null) return false; return Trickster.offered.size() == n && Trickster.released.isEmpty() && now() == kept && unit().squad == 3 && roster.units().size() == 1; }, CommandTests::tale)
         .check("hints neither", () -> { for (int i = 0; i < 5; i++) BannerhostApi.get().changed(Trickster.ID, f.getUUID()); return now() == kept && Trickster.released.isEmpty(); }, CommandTests::tale)
         .check("dismissing releases once", () -> { for (int i = 0; i < 5; i++) BannerhostApi.get().dismiss(Trickster.ID, f.getUUID()); return Trickster.why.equals(List.of(Release.DISCHARGED)) && now() == null && BannerhostApi.get().unit(f).isEmpty(); }, CommandTests::tale)
         .check("in and out ten times leaves nothing over", () -> { for (int i = 0; i < 10; i++) { take(ann, f, 2); fox(guard(1, 1)); BannerhostApi.get().dismiss(Trickster.ID, f.getUUID()); } return Trickster.why.size() == 11 && now() == null && roster.units().isEmpty(); }, CommandTests::tale)
         .check("nobody known, nothing happens", () -> { BannerhostApi.get().dismiss(Trickster.ID, UUID.randomUUID()); BannerhostApi.get().changed(ForBannerhost.WOLF, UUID.randomUUID()); return BannerhostApi.get().unit(Trickster.ID, UUID.randomUUID()).isEmpty(); }, () -> "")
         .run(() -> { Trickster.reset(ann.getUUID()); Trickster.how = Enlistment.AUTOMATIC; f.discard(); f = fox(); }).pause(2).check("who comes by himself is on the roster", () -> unit() != null, CommandTests::tale).run(() -> { roster.dismiss(id()); BannerhostApi.get().changed(Trickster.ID, f.getUUID()); }).pause(45).check("and stays away once dismissed", () -> unit().state == UnitState.DISMISSED && Trickster.offered.isEmpty() && fox(guard(1, 1)) == Outcome.ABSENT, CommandTests::tale)
         .check("until the owner takes him in", () -> take(ann, f, 1) && fox(guard(1, 1)) == Outcome.OBEYS, CommandTests::tale);

        t.section("command: only for now").run(() -> { begin(); Trickster.how = Enlistment.TEMPORARY; f = fox(); take(ann, f, 2); fox(guard(1, 1)); }).check("a summoned one obeys and is not saved", () -> agree() && unit() != null && roster.save().isEmpty(), CommandTests::tale).run(() -> f.discard()).pause(2).check("and is forgotten when he is gone", () -> roster.units().isEmpty(), CommandTests::tale);
        t.section("command: duties").run(() -> { annsFox(); roster.order(null, id(), guard(4, 4)); }).check("a patrol commands in the owner's name", () -> agree() && now().issuer() == null, CommandTests::tale).run(() -> Trickster.allowed = false).check("and not without his right", () -> roster.order(null, id(), guard(5, 5)) == Outcome.NO_RIGHT, CommandTests::tale).pause(25).check("which it needs all the time", () -> now() == null && agree(), CommandTests::tale);
        t.section("command: rights").run(() -> { annsFox(); lend(ann, 3, cal, true); roster.order(cal, id(), guard(4, 4)); }).pause(25).check("a borrowed right works", () -> agree() && cal.getUUID().equals(now().issuer()), CommandTests::tale)
         .run(() -> lend(ann, 3, cal, false)).check("taken back, his next order fails", () -> roster.order(cal, id(), guard(5, 5)) == Outcome.NO_RIGHT, CommandTests::tale).pause(25).check("and the order he gave ends", () -> unit().held() == null && unit().standing() == null && now() == null && Trickster.why.contains(Release.NO_ORDER), CommandTests::tale)
         .run(() -> { annsFox(); lend(ann, 3, cal, true); roster.order(cal, id(), guard(4, 4)); roster.assign(id(), 4); }).pause(25).check("the same if he is moved to another squad", () -> now() == null && agree(), CommandTests::tale)
         .run(() -> { annsFox(); lend(ann, 3, cal, true); roster.order(cal, id(), attack(ben)); lend(ann, 3, cal, false); }).pause(25).check("an attack by him ends, Ann's order goes on", () -> agree() && now() != null && now().kind().equals(MilitaryOrder.GUARD) && ann.getUUID().equals(now().issuer()), CommandTests::tale)
         .run(() -> { annsFox(); Trickster.allowed = false; }).check("if his mod forbids it, not even the owner commands", () -> fox(guard(5, 5)) == Outcome.NO_RIGHT, CommandTests::tale).pause(25).check("and what stood is over", () -> now() == null && unit().held() == null && unit().squad == 3, CommandTests::tale)
         .run(() -> Trickster.allowed = true).pause(45).check("the right alone brings no old order back", () -> now() == null && fox(guard(1, 1)) == Outcome.OBEYS && agree(), CommandTests::tale)
         .run(() -> { annsFox(); Trickster.owner = ben.getUUID(); BannerhostApi.get().changed(Trickster.ID, f.getUUID()); }).check("told of a sale, Bannerhost lets go at once", () -> unit() == null && now() == null && Trickster.why.equals(List.of(Release.NEW_OWNER)) && fox(guard(1, 1)) == Outcome.NO_RIGHT, CommandTests::tale);

        // ---- a broken adapter ----
        for (var m : List.of("owner", "eligible", "mayCommand", "orders", "offer", "check", "release", "everything")) {
            t.section("command: fails in " + m).run(() -> { annsFox(); Trickster.broken = m; for (int i = 0; i < 4; i++) fox(guard(i, 4)); }).pause(m.equals("release") ? 5 : 230)
             .check("nobody is left under command, and he keeps his place", () -> m.equals("release") || now() == null && unit() != null && unit().squad == 3 && f.isAlive(), CommandTests::tale)
             .run(() -> { if (m.equals("release")) roster.dismiss(id()); }).pause(m.equals("release") ? 110 : 1).check("not even if giving back fails: command runs out", () -> now() == null, CommandTests::tale);
        }
        t.section("command: one mistake").run(() -> { annsFox(); Trickster.meanwhile.put("owner", () -> { throw new IllegalStateException("on purpose, once"); }); }).pause(30).check("is no sale", () -> unit() != null && unit().squad == 3 && agree() && now() != null, CommandTests::tale)
         .run(() -> { annsFox(); Trickster.mute = true; }).check("no answer is a refusal, and both sides know nothing is left", () -> fox(guard(2, 2)) == Outcome.REFUSED && agree() && now() == null, CommandTests::tale).run(() -> Trickster.mute = false).pause(25).check("the order before it comes back by itself", () -> agree() && now() != null && now().post().pos().equals(at.offset(1, 0, 1)) && !unit().revoked(), CommandTests::tale)
         .run(() -> { annsFox(); a = hire(4, 0, ann); take(ann, a, 3); person = a.person; tell(ann, guard(3, 3)); Trickster.broken = "everything"; }).pause(130).check("other mods notice nothing", () -> entry().held() != null && ForBannerhost.order(a) != null && roster.state(unit()) == UnitState.TEMPORARILY_UNAVAILABLE, IdentityTests::say)
         .run(() -> { Trickster.broken = ""; vanishFox(); }).pause(2).check("after a restart it gets another chance", () -> unit() != null && unit().held() != null && agree(), CommandTests::tale);
        t.section("command: Bannerhost falls silent").run(() -> { annsFox(); kept = now(); roster.load(new net.minecraft.nbt.ListTag()); }).pause(CommandSeat.LEASE - 10).check("for a while nothing happens", () -> now() == kept, CommandTests::tale).pause(15).check("then the unit is free by itself", () -> now() == null, CommandTests::tale)
         .run(() -> { annsFox(); roster.stop(); }).check("stopping gives everything back first", () -> now() == null && Trickster.why.equals(List.of(Release.SHUT_DOWN)) && fox(guard(1, 1)) == Outcome.ABSENT, CommandTests::tale);

        // ---- to and fro ----
        t.section("command: to and fro").run(() -> { annsMan(); dice = new Random(7); wrong = 0; turns = 0; note = ""; });
        for (int i = 0; i < 300; i++) t.run(CommandTests::turn).pause(i % 10 == 0 ? 7 : i % 3 == 0 ? 1 : 0);
        t.pause(45).check("300 changes between baton and horn, and the last word always counted", () -> wrong == 0, () -> wrong + " of " + turns + " wrong " + note)
         .run(() -> { for (int i = 0; i < 50; i++) { tell(ann, guard(i % 5, 1)); a.baton(at.offset(-3, 0, -3)); } }).check("within one tick, the baton last", () -> a.baton != null && ForBannerhost.order(a) == null, IdentityTests::say).pause(25).check("Bannerhost agrees", () -> entry().held() == null && entry().revoked(), IdentityTests::say).pause(60).check("and he goes there", () -> a.distanceToSqr(spot(-3, -3)) < 9, IdentityTests::say)
         .run(() -> { for (int i = 0; i < 50; i++) { a.baton(at); tell(ann, guard(4, 4)); } }).pause(85).check("the horn last, he goes there", () -> a.baton == null && entry().held() != null && a.distanceToSqr(spot(4, 4)) < 9, IdentityTests::say);

        // ---- walking, threads, registration ----
        t.section("command: ready-made walking").run(() -> { begin(); dog = EntityType.WOLF.create(level); dog.tame(ann); dog.moveTo(spot(0, 0)); level.addFreshEntity(dog); take(ann, dog, 1); turns = dog.goalSelector.getAvailableGoals().size(); roster.order(ann, roster.unit(dog).key, guard(6, 0)); }).pause(80).check("he goes to his post", () -> dog.distanceToSqr(spot(6, 0)) < 9, () -> dog.position()).pause(200).check("and stays there", () -> dog.distanceToSqr(spot(6, 0)) < 9, () -> dog.position())
         .run(() -> dog.setOrderedToSit(true)).pause(25).check("sitting he waits", () -> roster.unit(dog).held() != null && roster.unit(dog).reason() != null, () -> "").run(() -> { dog.setOrderedToSit(false); for (int i = 0; i < 5; i++) roster.order(ann, roster.unit(dog).key, guard(i, 0)); }).check("many orders, one goal", () -> dog.goalSelector.getAvailableGoals().size() == turns + 1, () -> dog.goalSelector.getAvailableGoals().size())
         .run(() -> roster.dismiss(roster.unit(dog).key)).check("let go, none", () -> dog.goalSelector.getAvailableGoals().size() == turns, () -> dog.goalSelector.getAvailableGoals().size()).run(() -> dog.discard());
        t.section("command: threads").run(() -> { annsFox(); wrong = 0; var api = BannerhostApi.get(); var calls = List.<Runnable>of(() -> api.unit(f), () -> api.unit(Trickster.ID, f.getUUID()), () -> api.enlist(ann, f), () -> api.dismiss(Trickster.ID, f.getUUID()), () -> api.changed(Trickster.ID, f.getUUID()));
            var x = new Thread(() -> { for (var c : calls) try { c.run(); } catch (IllegalStateException e) { wrong++; } BannerhostApi.get(); }); x.start(); try { x.join(5000); } catch (InterruptedException e) { throw new IllegalStateException(e); } }).check("other threads are turned away, and nothing has changed", () -> wrong == 5 && unit() != null && agree(), () -> wrong);
        t.section("command: registration").check("one id once, and one adapter per type", () -> Trickster.refused == 2 && Trickster.intruder == 0 && Adapters.all().stream().filter(x -> x.type == EntityType.FOX).count() == 2 && roster.units().stream().noneMatch(x -> x.key.adapter().getPath().equals("fox_too")) && BannerhostApi.get().unit(f).orElseThrow().adapter().equals(Trickster.ID), () -> Trickster.refused + ", the second was asked " + Trickster.intruder + " times")
         .check("nobody else can stand in for Bannerhost", () -> { try { BannerhostApi.Holder.install(BannerhostApi.get()); return false; } catch (IllegalStateException e) { return true; } }, () -> "")
         .check("what others see", () -> { var v = BannerhostApi.get().unit(f).orElseThrow(); return v.commanded() && v.squad() == 3 && v.owner().equals(ann.getUUID()) && v.state() == UnitState.ACTIVE && v.abilities().contains(MilitaryOrder.GUARD) && v.entity().equals(f.getUUID()); }, CommandTests::tale).run(() -> f.discard());
    }
    private static void vanishFox() { var s = roster.save(); roster.load(s); roster.start(); roster.joined(f); }

    /** One change by chance. What the mercenary does afterwards must be what the last one said. */
    private static void turn() {
        turns++; int d = dice.nextInt(10); boolean horn = true;
        switch (d) {
            case 0, 1, 2, 3 -> { a.baton(at.offset(-dice.nextInt(5), 0, -1)); horn = false; }
            case 4 -> { var o = ForBannerhost.order(a); if (o != null) new ForBannerhost().release(a, new MilitaryOrder(UUID.randomUUID(), o.kind(), o.urgency(), o.issuer(), o.leader(), o.post(), o.target()), Release.DISCHARGED); if (o != ForBannerhost.order(a)) fault("an old release"); return; }
            case 5 -> { a.baton(at); BannerhostApi.get().changed(ForBannerhost.MERCENARY, person); horn = false; if (entry().held() != null) fault("a hint"); }
            default -> { if (tell(ann, guard(dice.nextInt(5), 1)) != Outcome.OBEYS) fault("an order"); }
        }
        var o = ForBannerhost.order(a);
        if (horn ? o == null || a.baton != null || !o.id().equals(entry().held().id()) : o != null || a.baton == null) fault(horn ? "the horn" : "the baton");
        who = horn ? "horn" : "baton";
    }
    private static void fault(String s) { wrong++; if (note.length() < 200) note += ", " + s + " at " + turns; }
}
