// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.Config;
import com.kuroneko87.bannerhost.allegiance.Allegiance;
import com.kuroneko87.bannerhost.allegiance.Stance;
import com.kuroneko87.bannerhost.monster.MonsterTargeting;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.*;

import static com.kuroneko87.bannerhost.servertest.ServerTests.*;

/** Which creatures attack a soldier that has done nothing to them. */
final class MonsterTests {
    static boolean seen;
    static Mob x; static LivingEntity v;

    /** A creature 6 blocks from a soldier that stands still and never strikes first. */
    static Mob face(EntityType<? extends Mob> type) {
        at = nextSite();
        a = soldier(at, 0, 0, "t:red", "bannerhost:militia", null, null); a.setNoAi(true); a.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(500); a.setHealth(500);
        return spawn(type, 0, 6);
    }
    static Mob spawn(EntityType<? extends Mob> type, double dx, double dz) {
        var m = type.create(level);
        m.moveTo(at.getX() + 0.5 + dx, at.getY(), at.getZ() + 0.5 + dz, 180, 0);
        if (type == EntityType.SKELETON) m.setItemSlot(EquipmentSlot.MAINHAND, item("minecraft:bow"));
        if (m instanceof Slime s) s.setSize(2, true);
        m.setPersistenceRequired();
        level.addFreshEntity(m);
        return TestMonsters.really(m);
    }

    static void hunts(Script t, EntityType<? extends Mob> type, boolean harms) {
        t.run(() -> x = face(type)).until(600, () -> (x = TestMonsters.really(x)).getTarget() == a && (!harms || harmed()))
         .check(EntityType.getKey(type) + " attacks a soldier", () -> x.getTarget() == a && (!harms || harmed()), () -> (x.getTarget() == a ? "targets him" : x + " at " + Math.sqrt(x.distanceToSqr(a)) + ", removed " + x.isRemoved() + ", ai " + !x.isNoAi() + ", goals " + x.targetSelector.getAvailableGoals().stream().map(g -> g.getPriority() + " " + g.getGoal().getClass().getSimpleName()).toList() + ", target " + x.getTarget()) + ", " + hits(x, a).size() + " hits, effects " + a.getActiveEffects().stream().map(i -> i.getDescriptionId()).toList());
    }
    /** Struck, or splashed: a witch often opens with slowness or poison. */
    static boolean harmed() { return !hits(x, a).isEmpty() || !a.getActiveEffects().isEmpty(); }
    static long since;
    static void slimes(Script t) {
        for (int i = 0; i < 25; i++) t.run(() -> { x = face(EntityType.SLIME); since = level.getGameTime(); }).until(1000, () -> harmed())
            .note(() -> "after " + (level.getGameTime() - since) + " ticks, hits " + hits(x, a).size() + ", distance " + Math.round(x.distanceTo(a) * 10) / 10.0 + ", soldier health " + a.getHealth());
    }
    static void ignores(Script t, EntityType<? extends Mob> type, String why) {
        t.run(() -> x = face(type)).pause(100).check(EntityType.getKey(type) + " leaves him alone" + why, () -> x.getTarget() == null && hits(x, a).isEmpty(), () -> "target " + x.getTarget());
    }
    static void setting(Script t, Runnable change) { t.run(() -> { change.run(); MonsterTargeting.forget(); }).pause(45).run(MonsterTargeting::forget); }

    static void add(Script t) {
        t.section("monsters");
        hunts(t, EntityType.ZOMBIE, true); hunts(t, EntityType.SKELETON, true); hunts(t, EntityType.PILLAGER, false); hunts(t, EntityType.VINDICATOR, true); hunts(t, EntityType.SLIME, true); hunts(t, EntityType.WITCH, true); hunts(t, EntityType.SPIDER, true);
        t.run(() -> level.setDayTime(6000)).pause(5); ignores(t, EntityType.SPIDER, " in daylight, as it does with players"); t.run(() -> level.setDayTime(18000)).pause(5);

        t.section("monsters keep their habits").run(() -> { x = face(EntityType.ZOMBIE); }).pause(1)
         .check("their own goals are all there, soldiers come last", () -> {
             var g = x.targetSelector.getAvailableGoals(); var mine = g.stream().filter(w -> w.getGoal() == MonsterTargeting.goalOf(x)).findFirst().orElseThrow();
             return g.stream().filter(w -> w.getGoal() instanceof NearestAttackableTargetGoal).count() >= 4 && g.stream().allMatch(w -> w == mine || w.getPriority() < mine.getPriority()); }, () -> x.targetSelector.getAvailableGoals().stream().map(w -> w.getPriority() + " " + w.getGoal().getClass().getSimpleName()).toList())
         .run(() -> { x = face(EntityType.ZOMBIE); player = HostTests.enter("Bait", 12); player.getAbilities().invulnerable = false; player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); }).pause(80)
         .check("a visible player is preferred to a nearer soldier", () -> x.getTarget() == player, () -> x.getTarget())
         .run(() -> { HostTests.leave(player); x = face(EntityType.ZOMBIE); v = EntityType.VILLAGER.create(level); v.moveTo(at.getX() + 9, at.getY(), at.getZ() + 6); ((Mob) v).setNoAi(true); level.addFreshEntity(v); v = TestMonsters.really((Mob) v); ((Mob) v).setNoAi(true); }).pause(100)
         .check("and so is a villager", () -> x.getTarget() != null && !(x.getTarget() instanceof Soldier), () -> x.getTarget());

        t.run(() -> x = face(EntityType.ZOMBIE)).until(200, () -> x.getTarget() == a)
         .run(() -> { seen = x.getTarget() == a; player = HostTests.enter("Late", 12); player.getAbilities().invulnerable = false; player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); }).until(200, () -> x.getTarget() == player)
         .check("a zombie hunting a soldier turns to a player who arrives", () -> seen && x.getTarget() == player, () -> seen + ", " + x.getTarget()).run(() -> HostTests.leave(player));

        t.section("neutral creatures");
        ignores(t, EntityType.ENDERMAN, ""); ignores(t, EntityType.ZOMBIFIED_PIGLIN, ""); ignores(t, EntityType.WOLF, ""); ignores(t, EntityType.IRON_GOLEM, "");
        t.run(() -> { x = face(EntityType.ENDERMAN); a.setNoAi(false); a.setItemSlot(EquipmentSlot.MAINHAND, item("minecraft:iron_sword")); }).pause(100)
         .check("soldiers do not start a fight with a calm enderman", () -> a.getTarget() == null && hits(a, x).isEmpty(), () -> a.getTarget())
         .run(() -> { x = face(EntityType.ZOMBIFIED_PIGLIN); a.setNoAi(false); b = soldier(at, 2, 0, "t:red", "bannerhost:militia", "minecraft:iron_sword", null); x.hurt(level.damageSources().mobAttack(b), 1); }).pause(10).run(() -> x.hurt(level.damageSources().mobAttack(b), 1)).pause(1)
         .run(() -> x.setTarget(b)).pause(80).check("but they answer one that attacks them", () -> !hits(b, x).isEmpty() && Allegiance.stance(b, x) == Stance.ENEMY, () -> hits(b, x).size() + " hits, " + Allegiance.stance(b, x));

        t.section("monster settings"); ignores(t, EntityType.CREEPER, " by default"); ignores(t, TestMonsters.HISSER.get(), " by default");
        setting(t, () -> ServerTests.tweak(Config.CREEPERS, true)); hunts(t, EntityType.CREEPER, false); hunts(t, TestMonsters.HISSER.get(), true); setting(t, () -> ServerTests.tweak(Config.CREEPERS, false));
        setting(t, () -> ServerTests.tweak(Config.MONSTER_DENY, List.of("minecraft:zombie", "#minecraft:skeletons"))); ignores(t, EntityType.ZOMBIE, " when denied by name"); ignores(t, EntityType.SKELETON, " when denied by tag"); hunts(t, EntityType.HUSK, true); setting(t, () -> ServerTests.tweak(Config.MONSTER_DENY, List.of()));
        setting(t, () -> ServerTests.tweak(Config.MONSTERS, false)); ignores(t, EntityType.ZOMBIE, " when switched off"); setting(t, () -> ServerTests.tweak(Config.MONSTERS, true));

        t.section("monsters from other mods"); hunts(t, TestMonsters.PLAIN.get(), true); ignores(t, TestMonsters.SPECIAL.get(), " while it has its own targeting code");
        setting(t, () -> ServerTests.tweak(Config.MONSTER_ALLOW, List.of("bannerhost_tests:special"))); hunts(t, TestMonsters.SPECIAL.get(), true); setting(t, () -> ServerTests.tweak(Config.MONSTER_ALLOW, List.of()));
        ignores(t, TestMonsters.PICKY.get(), " and does not crash when its rules only fit players");

        // Real modded monsters, when their mods are installed. Every hostile type is tried once.
        t.section("real modded monsters").run(() -> {
            if (PackTests.counted() || ServerTests.mode().startsWith("pack_rest")) return; // each has been tried already
            for (var e : BuiltInRegistries.ENTITY_TYPE.entrySet()) {
                var ns = e.getKey().location().getNamespace();
                if (Set.of("minecraft", "bannerhost", "bannerhost_tests", "forge", "spell_engine").contains(ns)) continue;
                Entity m; try { m = e.getValue().create(level); } catch (RuntimeException z) { continue; }
                if (m instanceof Enemy && m instanceof Mob) REAL.add(e.getValue());
            }
            for (var r : REAL) report(t, r);
        }).pause(1);
    }
    static final List<EntityType<?>> REAL = new ArrayList<>();
    @SuppressWarnings("unchecked")
    static void report(Script t, EntityType<?> r) {
        t.next(s -> s.run(() -> { x = face((EntityType<? extends Mob>) r); }).until(160, () -> (x = TestMonsters.really(x)).getTarget() == a)
            .note(() -> EntityType.getKey(r) + ": " + (x.getTarget() == a ? "hunts soldiers" : "does not, target " + x.getTarget()) + (MonsterTargeting.goalOf(x) != null ? ", through our goal" : ", own targeting code left alone")));
    }
}
