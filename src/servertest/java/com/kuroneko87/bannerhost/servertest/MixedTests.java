// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.allegiance.*;
import com.kuroneko87.bannerhost.api.BannerhostApi;
import com.kuroneko87.bannerhost.api.order.MilitaryOrder;
import com.kuroneko87.bannerhost.api.unit.*;
import com.kuroneko87.bannerhost.foreign.Foreign;
import com.kuroneko87.bannerhost.host.*;
import com.kuroneko87.bannerhost.menu.ArmyMenu;
import com.kuroneko87.bannerhost.military.Formation;
import com.kuroneko87.bannerhost.soldier.Soldier;
import com.kuroneko87.bannerhost_example.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.nio.file.*;
import java.util.*;

import static com.kuroneko87.bannerhost.servertest.IdentityTests.*;
import static com.kuroneko87.bannerhost.servertest.IdentityTests.a;
import static com.kuroneko87.bannerhost.servertest.IdentityTests.b;
import static com.kuroneko87.bannerhost.servertest.IdentityTests.c;
import static com.kuroneko87.bannerhost.servertest.ServerTests.*;

/** Soldiers of Bannerhost and of other mods in one squad, under the same horn. */
final class MixedTests {
    private MixedTests() {}
    static final List<Soldier> own = new ArrayList<>(); static final List<Mercenary> theirs = new ArrayList<>(); static final List<IronGolem> giants = new ArrayList<>();
    static LivingEntity foe; static int n; static BlockPos old; static Vec3 stood; static double least;
    static ArmyMenu menu() { return (ArmyMenu) ann.containerMenu; }
    static UUID id(Mercenary m) { return as(m) == null ? new UUID(0, 0) : as(m).memberId(); }
    static ArmyMenu.Row row(Mercenary m) { return ArmyMenu.collect(ann).rows().stream().filter(x -> x.id().equals(id(m))).findFirst().orElse(null); }
    static float mood; static net.minecraft.world.entity.animal.SnowGolem snow; static net.minecraft.world.entity.animal.Wolf dog; static final List<String> NEWS = new ArrayList<>();
    static void listen() { net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((com.kuroneko87.bannerhost.api.event.UnitEvent.Joined e) -> NEWS.add("Joined")); net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((com.kuroneko87.bannerhost.api.event.UnitEvent.Left e) -> NEWS.add("Left " + e.why())); net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((com.kuroneko87.bannerhost.api.event.UnitEvent.OrderChanged e) -> NEWS.add("OrderChanged " + (e.now() == null ? "none" : e.now().kind().getPath()))); }
    static void tell2(MilitaryOrder o) { roster.order(ann, as(a).unit().key, o); }
    static HostStore host() { return HostStore.get(); }
    static Foreign as(LivingEntity e) { var u = roster.unit(e); return u == null ? null : u.here(); }
    static Squad q() { return host().squad(ann.getUUID(), 1); }
    static MilitaryOrder has(Mercenary m) { return ForBannerhost.order(m); }
    static boolean all(java.util.function.Predicate<Mercenary> p) { return theirs.stream().allMatch(p); }
    static void to(ServerPlayer x, int dx, int dz) { var s = spot(dx, dz); x.teleportTo(level, s.x, s.y, s.z, 0, 0); level.getChunkSource().move(x); }
    static void clear() {
        for (var s : own) s.discard(); for (var m : theirs) m.discard(); for (var g : giants) g.discard(); own.clear(); theirs.clear(); giants.clear(); if (foe != null) foe.discard(); foe = null;
        begin(); Command.selectNone(ann); Command.army(ann, null); HostTests.p = ann; Giant.owner = ann.getUUID();
        var q = q(); q.duty = Squad.Duty.NONE; q.formation = Formation.LINE; q.hold = false; q.route.clear(); q.planning = false; q.order = Order.FREE; q.rights.clear();
        to(ann, 0, -4); to(ben, 30, 0); to(cal, 31, 0);
    }
    /** Three soldiers and three mercenaries, one of them an archer, in Ann's first squad, which is selected. */
    static void squad() {
        clear();
        for (int i = 0; i < 3; i++) own.add(PhaseOneTests.mine(i * 2, 0, Order.FREE));
        for (int i = 0; i < 3; i++) theirs.add(hire(i * 2, 3, ann));
        theirs.get(2).archer = true; a = theirs.get(0); b = theirs.get(1); c = theirs.get(2);
    }
    static void join() {
        for (var m : theirs) BannerhostApi.get().enlist(ann, m);
        for (var g : giants) BannerhostApi.get().enlist(ann, g);
        for (var s : own) Command.pick(ann, s); for (var m : theirs) Command.pick(ann, as(m)); for (var g : giants) Command.pick(ann, as(g));
        n = Command.assign(ann, 1); if (!Command.selected(ann, 1)) Command.select(ann, 1);
    }
    static void enemy(int x, int z) { foe = ServerTests.dummy(at, x, z); foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500); foe.setHealth(500); }
    static List<Member> men() { return host().members().stream().filter(m -> host().squadOf(m) == q()).toList(); }
    static double off(Member m) { return m.slot() == null ? 99 : Math.hypot(m.getX() - m.slot().x, m.getZ() - m.slot().z); }
    static double apart() { double d = 99; var l = men(); for (var x : l) for (var y : l) if (x != y && x.slot() != null && y.slot() != null) d = Math.min(d, x.slot().distanceTo(y.slot())); return d; }
    static String say() { var s = new StringBuilder(n + "; " + q().order.kind() + "; "); for (var m : men()) s.append(m instanceof Foreign f ? "F" : "S").append(m.order().kind().name().charAt(0)).append(m.slot() == null ? " no slot" : String.format(" %.1f", off(m))).append(m instanceof Foreign f && f.unit().held() == null ? " free" : "").append(", "); return s.toString(); }

    static void add(Script t) {
        t.section("mixed").run(MixedTests::listen).run(() -> { at = nextSite(); ann = HostTests.enter("MixAnn", 0); ben = HostTests.enter("MixBen", 30); cal = HostTests.enter("MixCal", 31); }).run(MixedTests::squad).pause(3).run(MixedTests::join)
         .check("soldiers of both kinds join one squad", () -> n == 6 && men().size() == 6 && Command.strength(ann, 1)[0] == 6 && Command.strength(ann, 1)[1] == 6, MixedTests::say)
         .check("they are on one side", () -> Allegiance.stance(own.get(0), a) == Stance.ALLY && Allegiance.stance(a, own.get(0)) == Stance.ALLY && Allegiance.stance(ann, a) == Stance.ALLY, () -> Allegiance.stance(own.get(0), a))
         .check("follow", () -> (n = Command.follow(ann)) == 6 && all(m -> has(m).kind().equals(MilitaryOrder.FOLLOW)), MixedTests::say);
        for (var f : new Formation[]{Formation.LINE, Formation.COLUMN, Formation.WEDGE, Formation.SQUARE, Formation.LOOSE}) t.run(() -> { Command.formation(ann, f); n = Command.go(ann, at.offset(4, 0, 10)); }).pause(40).until(300, () -> men().stream().allMatch(m -> off(m) < 1.6))
         .check("in place: " + f, () -> n == 6 && men().stream().allMatch(m -> off(m) < 1.6) && apart() > 1.2, () -> say() + " " + apart());
        t.run(() -> { Command.formation(ann, Formation.LINE); }).pause(10).check("the archer stands behind", () -> { var v = Vec3.directionFromRotation(0, q().facing); return men().stream().filter(m -> m != as(c)).allMatch(m -> m.slot().subtract(as(c).slot()).dot(v) > 1); }, MixedTests::say)
         .run(() -> { Command.formation(ann, Formation.NONE); n = Command.go(ann, at.offset(4, 0, 4)); }).pause(5).check("without a formation nobody keeps a place", () -> all(m -> ForBannerhost.slot(m) == null) && all(m -> has(m).post() != null), MixedTests::say)
         .check("guard here", () -> (n = Command.guard(ann)) == 6 && all(m -> has(m).post().pos().distToCenterSqr(m.position()) < 3), MixedTests::say)
         .run(MixedTests::squad).pause(3).run(() -> { join(); Command.follow(ann); to(ann, 0, 14); }).pause(140).check("on the march they keep up in line", () -> men().stream().allMatch(m -> off(m) < 2.5) && a.distanceToSqr(ann) < 100, MixedTests::say);

        t.section("mixed: fighting").run(MixedTests::squad).pause(3).run(() -> { join(); Command.go(ann, at.offset(2, 0, 2)); }).pause(60).run(() -> { enemy(2, 12); n = Command.attack(ann, foe); }).check("all of them attack", () -> n == 6 && all(m -> has(m).kind().equals(MilitaryOrder.ATTACK) && m.getTarget() == foe), MixedTests::say)
         .pause(60).check("the mercenaries leave their places for it", () -> all(m -> m.distanceToSqr(foe) < 20), () -> a.distanceToSqr(foe)).run(() -> foe.discard()).pause(110)
         .check("and come back into line", () -> all(m -> has(m).kind().equals(MilitaryOrder.GUARD)) && men().stream().allMatch(m -> off(m) < 1.6), MixedTests::say)
         .run(() -> { enemy(2, 10); Command.attack(ann, foe); }).pause(40).check("retreat, at once", () -> (n = Command.retreat(ann)) == 6 && all(m -> has(m).urgency() == MilitaryOrder.Urgency.AT_ONCE && m.getTarget() == null), MixedTests::say)
         .run(() -> foe.discard()).pause(120).check("in place the haste is over", () -> all(m -> has(m).urgency() == MilitaryOrder.Urgency.COMMAND) && men().stream().allMatch(m -> off(m) < 1.6), () -> say() + has(a))
         .run(() -> { Command.selectNone(ann); Command.pick(ann, as(a)); n = Command.go(ann, at.offset(-6, 0, 0)); }).pause(50).check("one alone is sent away", () -> n == 1 && a.distanceToSqr(spot(-6, 0)) < 9 && as(a).slot() == null, MixedTests::say)
         .run(() -> { Command.selectNone(ann); Command.select(ann, 1); n = Command.regroup(ann); }).pause(90).check("regroup brings him back", () -> n == 6 && men().stream().allMatch(m -> off(m) < 1.6), MixedTests::say);
        t.section("mixed: flank").run(MixedTests::squad).pause(3).run(() -> { join(); b.medic = true; enemy(2, 16); n = Command.flank(ann, foe); }).check("who cannot attack stays out, and Ann learns it", () -> n == 5 && has(b).kind().equals(MilitaryOrder.FOLLOW) && as(a).goingRoundWhom() == foe && as(b).goingRound() == null, MixedTests::say)
         .until(400, () -> has(a) != null && has(a).kind().equals(MilitaryOrder.ATTACK)).check("the others go round and strike", () -> a.getTarget() == foe && c.getTarget() == foe && own.get(0).focus() == foe && ann.getUUID().equals(has(a).issuer()), MixedTests::say)
         .run(() -> foe.discard()).pause(45).check("and go on as before", () -> all(m -> has(m).kind().equals(MilitaryOrder.FOLLOW)), MixedTests::say);

        t.section("mixed: who does not obey").run(MixedTests::squad).pause(3).run(() -> { join(); a.hungry = true; b.civilian = true; n = Command.go(ann, at.offset(0, 0, 6)); }).check("is not counted", () -> n == 4 && !Command.allRefused(), MixedTests::say)
         .run(() -> { Command.selectNone(ann); Command.pick(ann, as(b)); n = Command.attack(ann, a); }).check("own men are no target", () -> n == 0, MixedTests::say).run(() -> n = Command.go(ann, at)).check("if nobody can, that is not the same as nobody hears", () -> n == 0 && Command.allRefused(), MixedTests::say)
         .run(() -> { Command.pick(ann, as(b)); b.owner = ben.getUUID(); Command.select(ann, 1); }).check("a sold one is out at once", () -> { n = Command.go(ann, at.offset(1, 0, 6)); return n == 4 && roster.unit(b) == null && men().size() == 5; }, MixedTests::say);

        t.section("mixed: patrol").run(MixedTests::squad).pause(3).run(() -> { join(); var q = q(); q.routeDimension = level.dimension().location().toString(); q.route.addAll(List.of(at.offset(0, 0, 4), at.offset(12, 0, 4))); com.kuroneko87.bannerhost.Config.PATROL_REST.set(1); n = Command.patrol(ann); }).check("all walk it", () -> n == 6 && q().duty == Squad.Duty.PATROL, MixedTests::say)
         .run(() -> { old = q().order.pos(); a.baton(at.offset(-8, 0, 0)); b.hungry = true; }).until(500, () -> !q().order.pos().equals(old)).check("nobody waits for one with another task or an empty stomach", () -> !q().order.pos().equals(old), MixedTests::say)
         .pause(60).check("and the first is not taken from his task", () -> has(a) == null && a.baton != null && as(a).unit().revoked() && has(c) != null && has(c).issuer() == null, MixedTests::say)
         .run(() -> { b.hungry = false; n = Command.regroup(ann); }).check("a call by Ann brings him back", () -> n == 6 && has(a) != null, MixedTests::say)
         .run(() -> { com.kuroneko87.bannerhost.Config.PATROL_REST.set(5); n = Command.garrison(ann, at.offset(4, 0, 8)); }).pause(150).check("garrison: everybody has a post of his own", () -> n == 6 && q().duty == Squad.Duty.GARRISON && men().stream().map(m -> m.order().pos()).distinct().count() == 6 && all(m -> m.distanceToSqr(Vec3.atBottomCenterOf(has(m).post().pos())) < 6), MixedTests::say);

        t.section("mixed: big ones").run(() -> { clear(); for (int i = 0; i < 2; i++) { var g = EntityType.IRON_GOLEM.create(level); g.setPlayerCreated(true); g.moveTo(spot(i * 3, 0)); level.addFreshEntity(g); giants.add(g); } for (int i = 0; i < 2; i++) own.add(PhaseOneTests.mine(i * 2, 3, Order.FREE)); }).pause(3).run(MixedTests::join);
        for (var f : new Formation[]{Formation.LINE, Formation.COLUMN, Formation.WEDGE, Formation.SQUARE, Formation.LOOSE}) t.run(() -> { Command.formation(ann, f); n = Command.go(ann, at.offset(4, 0, 10)); }).pause(60).until(400, () -> men().stream().allMatch(m -> off(m) < 1.8))
         .check("room for them: " + f, () -> n == 4 && apart() > 2.6 && men().stream().allMatch(m -> off(m) < 1.8), () -> say() + " " + apart());
        t.run(() -> { stood = giants.get(0).position(); for (var g : giants) BannerhostApi.get().dismiss(Giant.ID, g.getUUID()); n = Command.follow(ann); }).check("let go they no longer count", () -> n == 2 && giants.get(0).goalSelector.getAvailableGoals().stream().noneMatch(g -> g.getGoal().getClass().getName().contains("foreign")), MixedTests::say);

        t.section("mixed: lent").run(MixedTests::squad).pause(3).run(() -> { join(); Command.grant(ann, 1, cal.getUUID(), "MixCal", Squad.ORDERS); to(cal, 0, -3); Command.army(cal, ann.getUUID()); Command.selectNone(cal); Command.select(cal, 1); n = Command.go(cal, at.offset(0, 0, 8)); }).check("without his mod's consent only soldiers follow a friend", () -> n == 3 && all(m -> has(m) == null || !cal.getUUID().equals(has(m).issuer())), MixedTests::say)
         .run(() -> { ForBannerhost.TEAMS.add(List.of(ann.getUUID(), cal.getUUID())); n = Command.follow(cal); }).check("with it all do", () -> n == 6 && all(m -> cal.getUUID().equals(has(m).leader())), MixedTests::say)
         .run(() -> Command.grant(ann, 1, cal.getUUID(), "MixCal", 0)).check("the right taken back, they stand guard", () -> all(m -> has(m).kind().equals(MilitaryOrder.GUARD) && ann.getUUID().equals(has(m).issuer())), MixedTests::say);

        t.section("mixed: the leader is gone").run(MixedTests::squad).pause(3).run(() -> { join(); Command.formation(ann, Formation.NONE); Command.follow(ann); to(ann, 0, -4); }).pause(5).run(() -> ann.teleportTo(server.getLevel(Level.NETHER), 0, 90, 0, 0, 0)).pause(110)
         .check("in another world: they stand guard", () -> all(m -> has(m) != null && has(m).kind().equals(MilitaryOrder.GUARD) && has(m).post().dimension() == Level.OVERWORLD), MixedTests::say).run(() -> { ann.teleportTo(level, 0, 0, 0, 0, 0); to(ann, 0, -4); }).pause(5)
         .run(MixedTests::squad).pause(3).run(() -> { join(); Command.follow(ann); }).pause(20).run(() -> { HostTests.leave(ann); }).pause(90).check("from the server: the same, in line", () -> all(m -> has(m) != null && has(m).kind().equals(MilitaryOrder.GUARD)) && q().order.kind() == Order.Kind.GUARD, MixedTests::say)
         .run(() -> ann = HostTests.enter("MixAnn", 0));

        t.section("mixed: the horn").run(() -> { clear(); a = hire(0, 0, ann); b = hire(2, 0, ben); theirs.addAll(List.of(a, b)); to(ann, 0, -1); ann.getCooldowns().removeCooldown(Bannerhost.COMMAND_HORN.get()); ann.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Bannerhost.COMMAND_HORN.get())); ann.interactOn(a, InteractionHand.MAIN_HAND); })
         .check("on her own mercenary: he joins, and nothing else happens", () -> as(a) != null && Command.picked(ann) == 0 && has(a) == null, () -> "")
         .run(() -> ann.getMainHandItem().use(level, ann, InteractionHand.MAIN_HAND)).check("the second half of the same click is no order", () -> has(a) == null, () -> "").run(() -> ann.getCooldowns().removeCooldown(Bannerhost.COMMAND_HORN.get())).run(() -> ann.interactOn(a, InteractionHand.MAIN_HAND)).check("again: he is picked", () -> Command.picked(ann) == 1, () -> Command.picked(ann))
         .run(() -> ann.getCooldowns().removeCooldown(Bannerhost.COMMAND_HORN.get())).run(() -> ann.interactOn(b, InteractionHand.MAIN_HAND)).check("on somebody else's: nothing", () -> as(b) == null, () -> "").run(() -> ann.getCooldowns().removeCooldown(Bannerhost.COMMAND_HORN.get())).run(() -> { ann.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); ann.interactOn(a, InteractionHand.MAIN_HAND); }).check("without the horn the click is his mod's", () -> Command.picked(ann) == 1, () -> Command.picked(ann));

        t.section("mixed: army screen").run(MixedTests::squad).pause(3).run(() -> { join(); a.hungry = true; Command.go(ann, at); ArmyMenu.open(ann); }).pause(25)
         .check("they are listed with their mod, state and own lines", () -> { var r = row(a); return ArmyMenu.collect(ann).rows().size() == 6 && r != null && r.squad() == 1 && r.guest().mod().equals("Bannerhost API example") && r.guest().lines().size() == 2 && r.guest().lines().get(0).getString().equals("hungry") && r.guest().lines().get(1).getString().equals("Level 7") && r.guest().opens() && r.guest().entity() == a.getId() && r.distance() >= 0; }, () -> row(a))
         .check("it survives the way to the client", () -> { var buf = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), level.registryAccess()); var d = ArmyMenu.collect(ann); d.write(buf); return ArmyMenu.Data.read(buf).equals(d) && buf.readableBytes() == 0; }, () -> "")
         .run(() -> { n = ForBannerhost.opened; menu().wish(ArmyMenu.Wish.SQUAD, id(a), 5, ""); menu().wish(ArmyMenu.Wish.PICK, id(b), 0, ""); }).check("squad and pick", () -> as(a).unit().squad == 5 && Command.picked(ann) == 1, () -> as(a).unit().squad)
         .run(() -> menu().wish(ArmyMenu.Wish.OPEN, id(a), 0, "")).check("the mod's own screen", () -> ForBannerhost.opened == n + 1, () -> ForBannerhost.opened).run(() -> ArmyMenu.open(ann)).pause(5).run(() -> { to(ann, 0, -60); menu().wish(ArmyMenu.Wish.OPEN, id(a), 0, ""); }).check("not from too far away", () -> ForBannerhost.opened == n + 1, () -> ForBannerhost.opened)
         .run(() -> { to(ann, 0, -4); paper = c.pack(); }).pause(3).run(() -> ArmyMenu.open(ann)).check("one who is packed is still listed", () -> { var r = ArmyMenu.collect(ann).rows().stream().filter(x -> x.guest() != null && x.guest().entity() < 0).findFirst().orElse(null); return r != null && r.distance() == ArmyMenu.NOWHERE && r.squad() == 1 && r.guest().state().getString().equals("Packed"); }, () -> ArmyMenu.collect(ann).rows())
         .run(() -> { ArmyMenu.open(ben); Command.army(ben, ann.getUUID()); ((ArmyMenu) ben.containerMenu).wish(ArmyMenu.Wish.DISMISS, id(a), 0, ""); ((ArmyMenu) ben.containerMenu).wish(ArmyMenu.Wish.SQUAD, id(a), 2, ""); ((ArmyMenu) ben.containerMenu).wish(ArmyMenu.Wish.OPEN, id(a), 0, ""); ((ArmyMenu) ben.containerMenu).wish(ArmyMenu.Wish.PICK, id(a), 0, ""); }).check("a stranger's forged messages do nothing", () -> as(a) != null && as(a).unit().squad == 5 && Command.picked(ben) == 0 && ForBannerhost.opened == n + 1, () -> "")
         .run(() -> { Command.grant(ann, 5, ben.getUUID(), "MixBen", Squad.ORDERS); Command.army(ben, ann.getUUID()); var m = (ArmyMenu) ben.containerMenu; m.wish(ArmyMenu.Wish.DISMISS, id(a), 0, ""); m.wish(ArmyMenu.Wish.SQUAD, id(a), 2, ""); }).check("somebody he is lent to sees him, but cannot dismiss or move him", () -> ArmyMenu.collect(ben).rows().size() == 1 && as(a) != null && as(a).unit().squad == 5, () -> ArmyMenu.collect(ben).rows())
         .run(() -> { ben.closeContainer(); menu().wish(ArmyMenu.Wish.DISMISS, id(a), 0, ""); }).check("Ann lets him go", () -> as(a) == null && a.isAlive() && has(a) == null, () -> "").run(() -> ann.closeContainer());
        t.section("mixed: settings").run(MixedTests::squad).pause(3).run(() -> { com.kuroneko87.bannerhost.Config.UNITS_NEVER.set(List.of(ForBannerhost.MERCENARY + " attack")); join(); enemy(0, 12); n = Command.attack(ann, foe); }).check("an order that the pack forbids is not offered", () -> n == 3 && all(m -> m.getTarget() == null), MixedTests::say)
         .run(() -> { com.kuroneko87.bannerhost.Config.UNITS_NEVER.set(List.of()); com.kuroneko87.bannerhost.Config.UNITS_COUNT.set(true); com.kuroneko87.bannerhost.Config.MAX_SOLDIERS.set((int) host().owned(ann.getUUID())); a = hire(0, -8, ann); theirs.add(a); }).check("the limit counts everybody if it shall", () -> BannerhostApi.get().enlist(ann, a) != null && host().owned(ann.getUUID()) >= 6, () -> host().owned(ann.getUUID()))
         .run(() -> { com.kuroneko87.bannerhost.Config.UNITS_COUNT.set(false); com.kuroneko87.bannerhost.Config.MAX_SOLDIERS.set(100); }).check("and otherwise only soldiers", () -> BannerhostApi.get().enlist(ann, a) == null, () -> "");
        t.section("mixed: courage").run(MixedTests::squad).pause(3).run(() -> { join(); Command.go(ann, at.offset(0, 0, 4)); ForBannerhost.heard.clear(); }).pause(80).run(() -> { mood = own.get(0).morale.value(); a.hurt(level.damageSources().genericKill(), 10000); })
         .check("a mercenary's death is felt by all", () -> ForBannerhost.heard.contains(MoraleMember.Occasion.COMRADE_FELL) && own.get(0).morale.value() < mood && b.courage < 50, () -> ForBannerhost.heard + " " + mood + " " + own.get(0).morale.value())
         .run(() -> own.get(1).hurt(level.damageSources().genericKill(), 10000)).check("and so is a soldier's", () -> ForBannerhost.heard.stream().filter(x -> x == MoraleMember.Occasion.COMRADE_FELL).count() == 4, () -> ForBannerhost.heard)
         .run(() -> { enemy(0, 14); foe.setHealth(1); foe.hurt(level.damageSources().mobAttack(b), 5); }).check("his kill cheers the others", () -> ForBannerhost.heard.contains(MoraleMember.Occasion.KILL) && ForBannerhost.heard.contains(MoraleMember.Occasion.KILL_NEARBY), () -> ForBannerhost.heard)
         .run(() -> b.courage = -10).check("who runs is counted as fleeing", () -> as(b).fleeing() && !as(b).marches() && Command.strength(ann, 1)[3] == 1, () -> Command.strength(ann, 1)[3]).run(() -> Command.regroup(ann)).check("and called back", () -> !as(b).fleeing() && ForBannerhost.heard.contains(MoraleMember.Occasion.RALLIED), () -> b.courage);
        t.section("mixed: events").run(() -> { clear(); NEWS.clear(); a = hire(0, 0, ann); theirs.add(a); take(ann, a, 1); n = NEWS.size(); }).check("nothing in the middle of it", () -> n == 0, () -> NEWS).pause(2).run(() -> tell2(guard(3, 0))).pause(2).run(() -> tell2(guard(3, 0))).pause(45).run(() -> tell2(guard(4, 0))).pause(2).run(() -> a.baton(at)).pause(25).run(() -> BannerhostApi.get().dismiss(ForBannerhost.MERCENARY, a.person)).pause(2)
         .check("each change once, afterwards, and nothing in between", () -> NEWS.equals(List.of("Joined", "OrderChanged guard", "OrderChanged guard", "OrderChanged none", "Left DISCHARGED")), () -> NEWS)
         .run(() -> { NEWS.clear(); b = hire(2, 0, ann); theirs.add(b); take(ann, b, 1); b.owner = ben.getUUID(); BannerhostApi.get().changed(ForBannerhost.MERCENARY, b.person); }).pause(2).check("sold", () -> NEWS.equals(List.of("Joined", "Left NEW_OWNER")), () -> NEWS);
        t.section("mixed: profiles from packs").run(() -> { clear(); dog = EntityType.WOLF.create(level); dog.tame(ann); dog.moveTo(spot(0, 0)); level.addFreshEntity(dog); BannerhostApi.get().enlist(ann, dog); Command.pick(ann, as(dog)); })
         .check("a pack can take an order away and choose place and room", () -> { n = Command.follow(ann); boolean no = n == 0; n = Command.guard(ann); return no && n == 1 && as(dog).row() == Member.SHIELDS && as(dog).room() == 2; }, () -> n + " " + as(dog).row() + " " + as(dog).room())
         .check("a wrong file is named and harms nobody", () -> { var e = com.kuroneko87.bannerhost.military.JsonRegistry.UNIT_PROFILES.lastErrors; return e.size() == 1 && e.get(0).contains("broken") && e.get(0).contains("general"); }, () -> com.kuroneko87.bannerhost.military.JsonRegistry.UNIT_PROFILES.lastErrors).run(() -> dog.discard());
        t.section("mixed: summoned").run(MixedTests::clear).run(() -> snow = Summons.summon(ann)).check("in the army at once, but not in the saved one", () -> as(snow) != null && Command.guard(ann) == 1 && roster.save().isEmpty(), () -> as(snow)).run(() -> snow.discard()).pause(2).check("gone is gone", () -> roster.units().isEmpty(), () -> roster.units().size());
        t.section("mixed: a treaty of their own").run(() -> { clear(); a = hire(0, 0, ann); b = hire(2, 0, ben); theirs.addAll(List.of(a, b)); BannerhostApi.get().enlist(ann, a); BannerhostApi.get().enlist(ben, b); Allegiance.setDiplomacy(Allegiance.side(ann), Allegiance.side(ben), Stance.ENEMY); }).check("holds between them alone", () -> { boolean war = Allegiance.stance(a, b) == Stance.ENEMY; Treaties.SIGNED.add(Set.of(ann.getUUID(), ben.getUUID())); boolean peace = Allegiance.stance(a, b) == Stance.NEUTRAL && Allegiance.stance(ann, ben) == Stance.ENEMY; Treaties.SIGNED.clear(); Allegiance.setDiplomacy(Allegiance.side(ann), Allegiance.side(ben), Stance.NEUTRAL); return war && peace; }, () -> "");
        t.section("mixed: every way of letting go").run(MixedTests::squad).pause(3).run(() -> { join(); Command.go(ann, at.offset(2, 0, 6)); }).pause(40).run(() -> { BannerhostApi.get().dismiss(ForBannerhost.MERCENARY, a.person); b.owner = ben.getUUID(); c.civilian = true; }).pause(30)
         .check("each lives his own life again", () -> all(m -> has(m) == null && ForBannerhost.slot(m) == null && m.getNavigation().isDone()) && as(a) == null && as(b) == null && as(c) != null && q().number == as(c).unit().squad, MixedTests::say)
         .run(() -> { clear(); for (var p : List.of(ann, ben, cal)) HostTests.leave(p); });
    }

    /** For a real game window: a mixed squad outlined, in line, and on the army screen. */
    static void pictures(Script t) {
        var v = new ServerPlayer[1];
        t.section("api pictures").run(() -> { v[0] = ClientScenes.viewer; level.setDayTime(6000); ann = v[0]; at = nextSite(); ben = HostTests.enter("PicBen", 40); cal = HostTests.enter("PicCal", 41); }).run(MixedTests::squad).pause(5).run(() -> { a.hungry = true; a.setCustomName(net.minecraft.network.chat.Component.literal("Aldric")); join(); ann.setGameMode(net.minecraft.world.level.GameType.CREATIVE); ann.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Bannerhost.COMMAND_HORN.get())); Command.go(ann, at.offset(0, 0, 4)); }).pause(100)
         .run(() -> { ann.getAbilities().flying = true; ann.onUpdateAbilities(); ann.teleportTo(level, at.getX() + 6, at.getY() + 2.5, at.getZ() + 9, 135, 22); }).pause(40);
        ClientScenes.picture(t, "mixed_line"); t.pause(20);
        t.run(() -> ArmyMenu.open(ann)).pause(40); ClientScenes.picture(t, "mixed_army");
        t.run(() -> { var rows = ArmyMenu.collect(ann).rows(); int i = 0; while (rows.get(i).guest() == null) i++; int y = 36 + i * 16 + 5; ClientScenes.CLIENT.add(() -> ClientScenes.eyes.click(60, y)); }).pause(20); ClientScenes.picture(t, "mixed_guest");
        t.run(() -> ClientScenes.CLIENT.add(() -> ClientScenes.eyes.click(250, 163))).pause(10); ClientScenes.picture(t, "mixed_really");
        t.run(() -> n = roster.units().size()).run(() -> ClientScenes.CLIENT.add(() -> ClientScenes.eyes.click(250, 163))).pause(20).check("two clicks let him go", () -> roster.units().size() == n - 1, () -> roster.units().size()).run(() -> ann.closeContainer());
        t.run(() -> { clear(); for (int i = 0; i < 3; i++) { var g = EntityType.IRON_GOLEM.create(level); g.setPlayerCreated(true); g.moveTo(spot(i * 3, 0)); level.addFreshEntity(g); giants.add(g); } for (int i = 0; i < 4; i++) own.add(PhaseOneTests.mine(i * 2, 3, Order.FREE)); }).pause(3).run(() -> { join(); Command.go(ann, at.offset(0, 0, 4)); }).pause(150).run(() -> ann.teleportTo(level, at.getX() + 7, at.getY() + 4, at.getZ() + 11, 140, 28)).pause(30);
        ClientScenes.picture(t, "giants_line");
        t.run(() -> { ArmyMenu.open(ann); }).pause(30).run(() -> { var rows = ArmyMenu.collect(ann).rows(); int i = 0; while (rows.get(i).guest() == null) i++; int y = 36 + i * 16 + 5; ClientScenes.CLIENT.add(() -> ClientScenes.eyes.click(60, y)); }).pause(20); ClientScenes.picture(t, "giant_guest");
        t.run(() -> ann.closeContainer());
    }

    // ---- the server is killed at any moment ----

    static final BlockPos YARD = new BlockPos(3000, -60, 4000);
    /** Checks what the last run left, does things at random with saves in between, and is killed. Run it again and again on the same world. */
    static void kill(Script t) {
        var seen = Path.of("world", "unit-kill.dat"); var dice = new Random(); var ends = 300 + dice.nextInt(500); var papers = new ArrayList<ItemStack>(); var count = new int[1];
        t.section("killed").run(() -> { at = YARD; roster = host().foreign; for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) level.setChunkForced((at.getX() >> 4) + x, (at.getZ() >> 4) + z, true); }).pause(120).run(() -> { ann = HostTests.enter("KillAnn", 0); at = YARD; }).pause(60);
        if (Files.exists(seen)) t.check("nobody is commanded twice, nobody whom the last save knew is forgotten", () -> {
            try {
                var last = NbtIo.read(seen).getCompound("On"); int here = 0;
                var bodies = new HashMap<UUID, Integer>(); for (var e : level.getAllEntities()) if (e instanceof Mercenary m && roster.unit(m) != null) bodies.merge(m.person, 1, Integer::sum);
                if (bodies.values().stream().anyMatch(x -> x > 1)) return false;
                for (var e : level.getAllEntities()) if (e instanceof Mercenary m && last.contains(m.person.toString())) { here++; var u = roster.unit(new com.kuroneko87.bannerhost.foreign.Unit.Key(ForBannerhost.MERCENARY, m.person)); if (u == null || u.state != UnitState.ACTIVE || u.squad != last.getInt(m.person.toString())) { note = m.person + " " + (u == null ? "missing" : u.state + " squad " + u.squad + " instead of " + last.getInt(m.person.toString())); return false; } }
                note = here + " of " + last.size() + " are here, " + roster.units().size() + " on the roster"; return here > 0;
            } catch (java.io.IOException e) { note = e.toString(); return false; }
        }, () -> note);
        for (int i = 0; i < 400; i++) t.run(() -> {
            var men = new ArrayList<Mercenary>(); for (var e : level.getAllEntities()) if (e instanceof Mercenary m && m.isAlive() && ann.getUUID().equals(m.owner)) men.add(m);
            var m = men.isEmpty() ? null : men.get(dice.nextInt(men.size()));
            switch (dice.nextInt(8)) {
                case 0, 1 -> { if (men.size() < 25) { var x = hire(dice.nextInt(20) - 10, dice.nextInt(20) - 10, ann); take(ann, x, 1 + dice.nextInt(8)); } }
                case 2 -> { if (m != null && men.size() > 8) { papers.add(m.pack()); Mercenary.Company.LOADED.remove(m.person); } }
                case 3 -> { if (!papers.isEmpty()) Mercenary.unpack(level, spot(dice.nextInt(16) - 8, dice.nextInt(16) - 8), papers.remove(0), ann.getUUID()); }
                case 4 -> { if (m != null && roster.unit(m) != null) tellOne(m, dice); }
                case 5 -> { if (m != null) m.baton(at.offset(dice.nextInt(9), 0, dice.nextInt(9))); }
                default -> {}
            }
            if (dice.nextInt(25) == 0) {
                var on = new CompoundTag(); for (var u : roster.units()) if (u.serves()) on.putInt(u.key.person().toString(), u.squad);
                boolean whole = dice.nextBoolean(); server.saveEverything(true, whole, true);
                if (whole) { var f = new CompoundTag(); f.put("On", on); try { NbtIo.write(f, seen); } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); } }
            }
            if (count[0]++ > 40 && server.getTickCount() > ends && Files.exists(seen) && dice.nextInt(20) == 0) { System.out.println("[BHTEST] KILLED at " + count[0]); Runtime.getRuntime().halt(137); }
        }).pause(1);
    }
    private static void tellOne(Mercenary m, Random dice) { roster.order(ann, roster.unit(m).key, guard(dice.nextInt(10), dice.nextInt(10))); }
    static String note = "";
}
