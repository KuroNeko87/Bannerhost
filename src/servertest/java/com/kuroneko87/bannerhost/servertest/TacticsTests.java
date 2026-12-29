// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.Config;
import com.kuroneko87.bannerhost.combat.BowAction;
import com.kuroneko87.bannerhost.combat.Engagement;
import com.kuroneko87.bannerhost.economy.Market;
import com.kuroneko87.bannerhost.host.Command;
import com.kuroneko87.bannerhost.host.Order;
import com.kuroneko87.bannerhost.military.ClassRegistry;
import com.kuroneko87.bannerhost.military.JsonRegistry;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;

import java.util.*;

import static com.kuroneko87.bannerhost.servertest.HostTests.*;
import static com.kuroneko87.bannerhost.servertest.PhaseOneTests.*;
import static com.kuroneko87.bannerhost.servertest.ServerTests.*;
import static com.kuroneko87.bannerhost.servertest.SquadTests.*;

/** Archers and crossbows, covering fire and flank attacks. */
final class TacticsTests {
    static final List<Soldier> third = new ArrayList<>();
    static final Map<String, float[]> SHOTS = new LinkedHashMap<>();
    static double nearest; static long firstHit; static boolean loadedSeen; static String detail = ""; static Soldier s; static net.minecraft.world.phys.Vec3 start;

    static BowAction bow(Soldier s) { return (BowAction) s.controller.actions().stream().filter(a -> a instanceof BowAction).findFirst().orElseThrow(); }
    static Soldier shooter(String type, String weapon, double dx, double dz) { var x = mine(dx, dz, Order.FREE); x.setIntendedClass(Bannerhost.id(type)); x.setItemSlot(EquipmentSlot.MAINHAND, item(weapon)); x.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY); return x; }
    static double z(Entity e) { return e.getZ() - at.getZ(); }

    /** One shooter against a target at a distance: share of hits and mean damage. */
    static void range(Script t, String type, String weapon, int distance, double share) {
        String name = type + ", " + weapon.substring(weapon.indexOf(':') + 1) + ", " + distance + " blocks";
        t.run(() -> { at = nextSite(); go(level, at.offset(-6, 0, 0)); s = shooter(type, weapon, 0, 0); hold(s); foe = big(0, distance); loadedSeen = false; });
        for (int i = 0; i < 140; i++) t.pause(4).run(() -> loadedSeen |= s.getMainHandItem().has(DataComponents.CHARGED_PROJECTILES) && !s.getMainHandItem().get(DataComponents.CHARGED_PROJECTILES).isEmpty());
        t.run(() -> { foe.discard(); s.command(Order.FREE); }).pause(12)
         .check(name + ": hits", () -> { var h = hits(s, foe); int n = bow(s).shots; SHOTS.put(name, new float[]{n, h.size(), h.isEmpty() ? 0 : sum(h) / h.size()}); return n >= 7 && h.size() >= (n - 1) * share; },
                 () -> { var x = SHOTS.get(name); return (int) x[1] + " of " + (int) x[0] + " shots, " + round(x[2]) + " damage each"; });
    }
    static float damage(String start) { return SHOTS.entrySet().stream().filter(e -> e.getKey().startsWith(start)).map(e -> e.getValue()[2]).findFirst().orElse(0F); }

    /** How far and how hard they shoot. Also a test of its own beside mods that change arrows. */
    static void shooting(Script t) {
        t.section("shooting").run(() -> { if (p == null || p.isRemoved()) { at = nextSite(); p = enter("Bowmaster", 0); } });
        range(t, "militia", "minecraft:bow", 12, 0.6);
        range(t, "archer", "minecraft:bow", 12, 0.8);
        range(t, "archer", "minecraft:bow", 22, 0.6);
        range(t, "longbowman", "minecraft:bow", 30, 0.6);
        range(t, "crossbowman", "minecraft:crossbow", 12, 0.9);
        t.check("a crossbow is seen loaded, and is empty afterwards", () -> loadedSeen && !CrossbowItem.isCharged(s.getMainHandItem()), () -> loadedSeen);
        range(t, "crossbowman", "minecraft:crossbow", 22, 0.7);
        t.check("a crossbow hits harder than a bow, a longbowman harder than an archer", () -> damage("crossbowman") > damage("archer") * 1.3 && damage("longbowman") > damage("archer") * 1.05, () -> round(damage("archer")) + " archer, " + round(damage("longbowman")) + " longbowman, " + round(damage("crossbowman")) + " crossbowman");
    }

    static void add(Script t) {
        t.section("archers").run(() -> { at = nextSite(); leave(p); p = enter("Bowmaster", 0); go(level, at); })
         .check("the branch and its people are readable", () -> ClassRegistry.lastErrors.stream().allMatch(e -> e.startsWith("reloadtest:")) && JsonRegistry.POOLS.lastErrors.isEmpty() && JsonRegistry.PROMOTIONS.lastErrors.isEmpty() && JsonRegistry.LOADOUTS.lastErrors.isEmpty() && JsonRegistry.RECRUITMENTS.lastErrors.isEmpty()
                 && JsonRegistry.POOLS.values().containsKey(Bannerhost.id("archers")) && List.of("recruit", "hunter", "archer", "longbowman", "crossbowman", "arbalestier", "halberdier").stream().allMatch(c -> ClassRegistry.available(Bannerhost.id(c))), () -> ClassRegistry.lastErrors + " " + JsonRegistry.POOLS.lastErrors)
         .check("archers use bows, crossbowmen crossbows, neither a sword", () -> { var a = ClassRegistry.get(Bannerhost.id("archer")); var c = ClassRegistry.get(Bannerhost.id("crossbowman")); var h = EquipmentSlot.MAINHAND;
             return a.allows(h, item("minecraft:bow")) && !a.allows(h, item("minecraft:crossbow")) && !a.allows(h, item("minecraft:iron_sword")) && c.allows(h, item("minecraft:crossbow")) && !c.allows(h, item("minecraft:bow")); }, () -> "")
         .run(() -> { s = mine(0, 2, Order.FREE); s.setIntendedClass(Bannerhost.id("hunter")); s.experience = 100; p.getInventory().add(new ItemStack(Items.GOLD_INGOT, 9)); p.getInventory().add(new ItemStack(Items.STRING, 9)); p.getInventory().add(new ItemStack(Items.STICK, 9)); p.getInventory().add(new ItemStack(Items.IRON_INGOT, 9)); })
         .check("a hunter becomes an archer, his sword goes into the pack", () -> Market.accept(p, s, Market.Kind.PROMOTE, Bannerhost.id("hunter_to_archer")) == null && s.intendedClass().equals(Bannerhost.id("archer")) && s.getMainHandItem().isEmpty() && s.pack.countItem(Items.IRON_SWORD) == 1, () -> s.intendedClass() + " " + s.getMainHandItem())
         .check("he buys a bow and takes it in hand", () -> Market.accept(p, s, Market.Kind.LOADOUT, Bannerhost.id("bow")) == null && s.getMainHandItem().is(Items.BOW) && s.fightsAs() == Engagement.Kind.RANGED, () -> s.getMainHandItem())
         .run(() -> { s.setIntendedClass(Bannerhost.id("crossbowman")); s.stowForbiddenGear(); s.experience = 100; }).check("a crossbowman buys a crossbow and becomes an arbalestier", () -> Market.accept(p, s, Market.Kind.LOADOUT, Bannerhost.id("crossbow")) == null && Market.accept(p, s, Market.Kind.PROMOTE, Bannerhost.id("crossbowman_to_arbalestier")) == null && s.getMainHandItem().is(Items.CROSSBOW) && s.pack.countItem(Items.BOW) == 1 && s.fightsAs() == Engagement.Kind.RANGED, () -> s.intendedClass() + " " + s.getMainHandItem());

        shooting(t);
        t.run(() -> { at = nextSite(); go(level, at.offset(-6, 0, 0)); s = shooter("archer", "minecraft:bow", 0, 0); hold(s); foe = big(0, 10); b = mine(0, 5, Order.FREE); b.setNoAi(true); }).pause(80)
         .check("nobody shoots through a comrade", () -> bow(s).shots == 0, () -> bow(s).shots).run(() -> b.discard()).pause(60).check("and he shoots when the way is clear", () -> bow(s).shots > 0, () -> bow(s).shots)
         .run(() -> { foe.discard(); foe = big(4, 12); x = big(-4, 9); b = mine(4, 11, Order.FREE); b.setNoAi(true); ((Mob) foe).setTarget(b); s.setTarget(null); }).pause(20)
         .check("an archer helps a comrade in distress before he shoots at what is nearer", () -> s.getTarget() == foe, () -> s.getTarget() == x ? "the nearer one" : s.getTarget());

        t.section("covering fire").run(() -> { cover(); }).pause(5).run(() -> { Command.assign(p, 1); look(0); Command.go(p, at.offset(0, 0, 6)); }).until(200, () -> lined(first))
         .run(() -> foe = big(0, 15)).until(300, () -> first.subList(0, 5).stream().filter(s -> !hits(s, foe).isEmpty()).count() >= 3)
         .run(() -> { goal = at.offset(0, 0, -22); host().rally(p.getUUID(), Order.guard(level.dimension().location().toString(), goal)); HITS.clear(); Command.retreat(p); })
         .check("the fighters turn away, the archers stay and shoot", () -> first.subList(0, 5).stream().allMatch(s -> s.breakingOff() && !s.covering()) && first.subList(5, 8).stream().allMatch(s -> s.covering() && !s.breakingOff()), () -> first.stream().map(s -> s.covering() ? "covers" : s.breakingOff() ? "goes" : "?").toList())
         .until(200, () -> first.subList(5, 8).stream().noneMatch(Soldier::covering))
         .check("they go when the others have passed them", () -> first.subList(5, 8).stream().allMatch(Soldier::breakingOff) && first.subList(0, 5).stream().mapToDouble(TacticsTests::z).max().orElse(99) < first.subList(5, 8).stream().mapToDouble(TacticsTests::z).max().orElse(0) + 3, () -> first.stream().map(s -> Math.round(z(s))).toList())
         .pause(12).check("and have hit the enemy meanwhile", () -> first.subList(5, 8).stream().anyMatch(s -> !hits(s, foe).isEmpty()) && first.subList(0, 5).stream().allMatch(s -> hits(s, foe).isEmpty()), () -> hits(null, foe).size() + " hits")
         .until(500, () -> lined(first)).check("all of them line up at the rally point", () -> lined(first) && first.stream().allMatch(s -> s.distanceToSqr(goal.getCenter()) < 100), () -> offs(first))
         .run(() -> { host().rally(p.getUUID(), null); foe.discard(); go(level, at.offset(0, 0, -14)); look(0); Command.go(p, at.offset(0, 0, 6)); }).pause(12).until(600, () -> lined(first)).run(() -> foe = big(0, 15)).until(300, () -> first.stream().anyMatch(s -> s.getTarget() == foe)).pause(20)
         .run(() -> { go(level, at.offset(0, 0, -6)); detail = first.stream().map(s -> s.getTarget() != null).toList() + " "; Command.retreat(p); detail += first.stream().map(Soldier::covering).toList(); }).check("a second call takes the archers along at once", () -> first.stream().anyMatch(Soldier::covering) && Command.retreat(p) == 8 && first.stream().allMatch(s -> s.breakingOff() && !s.covering()), () -> first.stream().map(s -> s.breakingOff() + " " + s.covering()).toList() + " " + detail)
         .run(() -> { Command.follow(p); foe.setPos(first.get(5).getX(), at.getY(), first.get(5).getZ() + 10); }).until(100, () -> first.get(5).getTarget() == foe).run(() -> { first.get(5).cover(List.of(first.get(0)), at.offset(0, 0, -40).getCenter()); first.get(0).breakOff(); foe.setPos(first.get(5).getX(), at.getY(), first.get(5).getZ() + 3); }).pause(10)
         .check("an archer goes too when the enemy is upon him", () -> !first.get(5).covering(), () -> first.get(5).distanceTo(foe))
         .run(() -> { ServerTests.tweak(Config.COVER, 0); Command.follow(p); }).until(60, () -> first.stream().anyMatch(s -> s.getTarget() == foe)).run(() -> Command.retreat(p)).check("with cover_seconds at 0 everybody falls back at once", () -> first.stream().noneMatch(Soldier::covering), () -> first.stream().map(Soldier::covering).toList())
         .run(() -> ServerTests.tweak(Config.COVER, 8));

        t.section("flank attack").run(() -> { at = nextSite(); go(level, at); look(0); Command.selectNone(p); first.clear(); for (int i = 0; i < 6; i++) first.add(mine(i - 2, -3, Order.FREE)); }).pause(5)
         .run(() -> { Command.assign(p, 1); Command.guard(p); }).until(200, () -> lined(first)).run(() -> { Command.hold(p, true); foe = big(0, 26); nearest = 99; HITS.clear(); })
         .check("one squad goes round", () -> Command.flank(p, foe) == 6 && first.stream().allMatch(s -> s.goingRoundWhom() == foe && s.getTarget() == null), () -> first.get(0).goingRound());
        for (int i = 0; i < 400; i++) t.run(() -> { if (first.stream().allMatch(s -> s.goingRound() != null)) nearest = Math.min(nearest, first.stream().mapToDouble(s -> s.distanceTo(foe)).min().orElse(99)); if (nearest < 99 && first.stream().noneMatch(s -> s.goingRound() != null) && start == null) start = first.get(0).position(); }).until(1, () -> start != null);
        t.check("it keeps away until it is in position", () -> nearest > 7.5, () -> "nearest " + round((float) nearest)).pause(20)
         .check("and comes from the side", () -> start != null && Math.abs(start.x - foe.getX()) > 7 && start.z > foe.getZ() - 2, () -> start == null ? "still on the way" : round((float) (start.x - foe.getX())) + " aside, " + round((float) (start.z - foe.getZ())) + " behind")
         .until(200, () -> first.stream().filter(s -> melee(s).swings > 0).count() >= 4).check("then all of it attacks", () -> first.stream().filter(s -> melee(s).swings > 0).count() >= 4 && first.stream().allMatch(s -> s.getTarget() == foe || s.waitingFor() == foe), () -> first.stream().map(s -> hits(s, foe).size() + (s.getTarget() == foe ? " fights" : s.waitingFor() == foe ? " waits" : " " + s.getTarget()) + " " + round(s.distanceTo(foe)) + " " + (s.focus() == foe)).toList())
         .run(() -> foe.discard()).until(400, () -> lined(first)).check("and returns to its place", () -> lined(first), () -> offs(first))
         .run(() -> { foe = big(0, 26); Command.flank(p, foe); }).pause(30).check("another order calls it off", () -> Command.follow(p) == 6 && first.stream().allMatch(s -> s.goingRound() == null), () -> "").run(() -> foe.discard());

        t.section("attack from three sides").run(() -> { at = nextSite(); go(level, at); look(0); first.clear(); second.clear(); third.clear(); start = null;
              for (int i = 0; i < 5; i++) first.add(mine(i - 2, -3, Order.FREE)); }).pause(3).run(() -> { Command.assign(p, 1); for (int i = 0; i < 4; i++) second.add(mine(i + 4, -3, Order.FREE)); }).pause(3).run(() -> { Command.assign(p, 2); for (int i = 0; i < 4; i++) third.add(mine(-i - 4, -3, Order.FREE)); }).pause(3)
         .run(() -> { Command.assign(p, 3); Command.guard(p); }).pause(60).run(() -> { foe = big(0, 24); HITS.clear(); firstHit = 0; })
         .check("the first squad attacks, the others go round on different sides", () -> Command.flank(p, foe) == 13 && first.stream().allMatch(s -> s.focus() == foe) && second.stream().allMatch(s -> s.goingRound() != null && s.goingRound().x > foe.getX()) != second.stream().allMatch(s -> s.goingRound().x < foe.getX())
                 && Math.signum(second.get(0).goingRound().x - foe.getX()) == -Math.signum(third.get(0).goingRound().x - foe.getX()), () -> second.get(0).goingRound() + " " + third.get(0).goingRound())
         .until(500, () -> { boolean a = second.stream().noneMatch(s -> s.goingRound() != null), c = third.stream().noneMatch(s -> s.goingRound() != null); if (a != c) firstHit = -1; return a && c; })
         .check("both wings strike at the same moment", () -> firstHit == 0 && second.stream().allMatch(s -> s.focus() == foe) && third.stream().allMatch(s -> s.focus() == foe), () -> firstHit)
         .pause(30).check("while the first keeps him busy", () -> first.stream().anyMatch(s -> !hits(s, foe).isEmpty()), () -> hits(null, foe).size() + " hits").run(() -> foe.discard());

        t.section("struck from behind").run(() -> { at = nextSite(); go(level, at.offset(-6, 0, 0)); foe = big(0, 0); foe.setYRot(0); foe.setYBodyRot(0); foe.setYHeadRot(0); b = mine(0, 6, Order.FREE); b.setNoAi(true); ((Mob) foe).setTarget(b); a = mine(0, -2, Order.FREE); hold(a); }).pause(100)
         .check("an enemy busy with somebody else takes a quarter more", () -> !hits(a, foe).isEmpty() && near(hits(a, foe).get(0).amount(), 7.5, 0.01), () -> hits(a, foe).stream().map(Hit::amount).toList())
         .run(() -> { foe.setYRot(180); foe.setYBodyRot(180); foe.setYHeadRot(180); HITS.clear(); }).pause(60).check("not from the front", () -> !hits(a, foe).isEmpty() && hits(a, foe).stream().allMatch(h -> near(h.amount(), 6, 0.01)), () -> hits(a, foe).stream().map(Hit::amount).toList())
         .run(() -> { foe.setYRot(0); foe.setYBodyRot(0); ((Mob) foe).setTarget(a); HITS.clear(); }).pause(60).check("nor when he fights this very soldier", () -> !hits(a, foe).isEmpty() && hits(a, foe).stream().allMatch(h -> near(h.amount(), 6, 0.01)), () -> hits(a, foe).stream().map(Hit::amount).toList())
         .run(() -> { foe.discard(); leave(p); });
    }

    /** Five swords and three archers. */
    static void cover() {
        at = nextSite(); go(level, at); look(0); host().rally(p.getUUID(), null); Command.selectNone(p); first.clear(); start = null;
        for (int i = 0; i < 5; i++) first.add(mine(i - 2, -3, Order.FREE));
        for (int i = 0; i < 3; i++) first.add(shooter("archer", "minecraft:bow", i - 1, -5));
    }
    static double round(float f) { return Math.round(f * 100) / 100.0; }
}
