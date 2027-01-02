// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.board.BoardMenu;
import com.kuroneko87.bannerhost.Config;
import com.kuroneko87.bannerhost.economy.Market;
import com.kuroneko87.bannerhost.host.*;
import com.kuroneko87.bannerhost.item.CommandHornItem;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.*;

import static com.kuroneko87.bannerhost.Bannerhost.id;
import static com.kuroneko87.bannerhost.servertest.HostTests.*;
import static com.kuroneko87.bannerhost.servertest.MoraleTests.man;
import static com.kuroneko87.bannerhost.servertest.PhaseOneTests.*;
import static com.kuroneko87.bannerhost.servertest.ServerTests.*;

/** The advancements: each is given for what it says, and not for less. */
final class DeedTests {
    private static final String[] LAST = {"knight", "sellsword", "pikeman", "halberdier", "longbowman", "arbalestier"};
    private static final List<Soldier> men = new ArrayList<>(); private static Soldier one; private static String seen; private static LivingEntity foe; private static ServerPlayer other; private static RecruitmentTicket ticket;
    private record RecruitmentTicket(com.kuroneko87.bannerhost.board.RecruitmentBoard board, UUID who) {}

    private static List<AdvancementHolder> all() { return server.getAdvancements().getAllAdvancements().stream().filter(a -> a.id().getNamespace().equals("bannerhost") && a.value().display().isPresent()).toList(); }
    static boolean has(String id) { var a = server.getAdvancements().get(id(id)); return a != null && p.getAdvancements().getOrStartProgress(a).isDone(); }
    private static String got() { return all().stream().filter(a -> p.getAdvancements().getOrStartProgress(a).isDone()).map(a -> a.id().getPath()).sorted().toList().toString(); }
    private static Soldier served(String type, int service, double dx, double dz) { var s = man(type, type.equals("longbowman") ? "minecraft:bow" : type.equals("arbalestier") ? "minecraft:crossbow" : type.equals("pikeman") || type.equals("halberdier") ? "bannerhost:iron_pike" : "minecraft:iron_sword", null, dx, dz); s.service = service; men.add(s); return s; }
    private static void fresh(String name) { men.forEach(Entity::discard); men.clear(); at = nextSite(); leave(p); p = enter(name, 0); go(level, at.offset(0, 0, -5)); }
    private static void slay(Soldier by, int n) { for (int i = 0; i < n; i++) { var e = dummy(at, i % 10 - 4, 4 + i / 10); e.setHealth(1); e.hurt(level.damageSources().mobAttack(by), 5); } }
    private static void horn() { p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, item("bannerhost:command_horn")); p.getCooldowns().removeCooldown(p.getMainHandItem().getItem()); }

    static void add(Script t) {
        boolean wizards = mod("wizards"), paladins = mod("paladins"), archers = mod("archers"); int expected = 23 + (wizards || paladins || archers ? 1 : 0) + (wizards && paladins && archers ? 1 : 0);
        t.section("advancements").check("all are read, one tree, every text there", () -> all().size() == expected && all().stream().allMatch(a -> (a.value().parent().isEmpty() ? a.id().getPath().equals("root") : all().stream().anyMatch(b -> b.id().equals(a.value().parent().get())))
                && !a.value().display().get().getTitle().getString().startsWith("advancement.") && !a.value().display().get().getDescription().getString().startsWith("advancement.")), () -> all().size() + " of " + expected);

        t.section("first deeds").run(() -> { fresh("Novice"); }).pause(60).check("nothing for nothing", () -> got().equals("[]"), DeedTests::got)
         .run(() -> { var b = board(p, at, null); ticket = new RecruitmentTicket(b, want(b, "recruit")); BoardMenu.open(p, b); }).check("reading the board opens the page", () -> got().equals("[root]"), DeedTests::got)
         .run(() -> { p.closeContainer(); p.getInventory().add(new ItemStack(Items.GOLD_INGOT, 9)); Market.recruit(p, ticket.board, ticket.who); }).pause(90)
         .run(() -> one = host().loaded().stream().filter(s -> p.getUUID().equals(s.standing.owner)).findFirst().orElse(null)).check("the first soldier", () -> one != null && has("first_soldier") && !has("promotion") && !has("first_order") && one.origin.equals(id("recruit")), DeedTests::got)
         .run(() -> { horn(); CommandHornItem.sound(p, "follow", x -> 0); }).check("an order that nobody hears does not count", () -> !has("first_order"), DeedTests::got)
         .run(() -> { horn(); CommandHornItem.sound(p, "follow", Command::follow); }).check("an order", () -> has("first_order"), DeedTests::got)
         .run(() -> { one.experience = 39; var o = Market.accept(p, one, Market.Kind.PROMOTE, id("recruit_to_militia")); }).check("a refused promotion does not count", () -> !has("promotion"), DeedTests::got)
         .run(() -> { one.experience = 40; Market.accept(p, one, Market.Kind.PROMOTE, id("recruit_to_militia")); }).check("a promotion", () -> has("promotion") && one.intendedClass().equals(id("militia")) && one.origin.equals(id("recruit")), DeedTests::got)
         .run(() -> useOn(p, item("bannerhost:muster_banner"), at.below())).check("a rally point", () -> has("rally_point") && !has("stop_flight"), DeedTests::got)
         .run(() -> { one.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, item("minecraft:iron_sword")); var x = new String[]{"head", "helmet", "chest", "chestplate", "legs", "leggings"}; for (int i = 0; i < 6; i += 2) one.setItemSlot(net.minecraft.world.entity.EquipmentSlot.byName(x[i]), item("minecraft:iron_" + x[i + 1])); }).pause(90).check("three pieces of armor are not enough", () -> !has("dressed"), DeedTests::got)
         .run(() -> one.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, item("minecraft:iron_boots"))).pause(90).check("four are", () -> has("dressed"), DeedTests::got)
         .pause(400).run(() -> { one.morale.change(-200); MoraleTests.scare(5, 4); }).until(200, () -> one.morale.fleeing()).run(() -> { horn(); CommandHornItem.sound(p, "regroup", Command::regroup); }).check("calling back one who runs", () -> has("stop_flight"), () -> one.morale.fleeing() + " " + got())
         .run(() -> { MoraleTests.foes.forEach(Entity::discard); one.discard(); });

        t.section("an army").run(() -> { fresh("Collector"); for (int i = 0; i < 9; i++) served(i < 4 ? "knight" : i < 6 ? "spearman" : "archer", 0, i % 5 - 2, -3 - i / 5); }).pause(90)
         .check("nine are not ten", () -> !has("ten_soldiers") && has("final_class") && !has("veteran"), DeedTests::got)
         .run(() -> { var s = served("crossbowman", 300, 3, -3); }).pause(90).check("ten are", () -> has("ten_soldiers") && !has("fifty_soldiers"), DeedTests::got).check("300 service make a Veteran, no Elite", () -> has("veteran") && !has("elite"), DeedTests::got)
         .run(() -> { for (var s : men) host().entry(s.soldierId).squad = s.intendedClass().equals(id("crossbowman")) ? 2 : 1; }).pause(90).check("combined arms, but not in one squad", () -> !has("combined_arms"), DeedTests::got)
         .run(() -> host().entry(men.get(9).soldierId).squad = 1).pause(90).check("and in one squad", () -> has("combined_arms"), DeedTests::got)
         .run(() -> Command.grant(p, 1, new UUID(5, 5), "Friend", Squad.ORDERS)).check("a squad lent", () -> has("lend_squad"), DeedTests::got)
         .run(() -> men.get(0).kill()).pause(40).check("the death of an ordinary soldier", () -> !has("lost_veteran"), DeedTests::got).run(() -> men.get(9).kill()).pause(40).check("the death of a Veteran", () -> has("lost_veteran"), DeedTests::got)
         .run(() -> { for (int i = 0; i < 42; i++) served("militia", 0, i % 10 - 5, -6 - i / 10); }).pause(90).check("fifty, the dead not counted", () -> has("fifty_soldiers") && host().owned(p.getUUID()) == 50, () -> host().owned(p.getUUID()));

        t.section("the full host").run(() -> { fresh("Marshal2"); for (int i = 0; i < 6; i++) served(LAST[i], i == 3 ? 899 : 900, i - 3, -3); }).pause(90)
         .check("five Elites and one Veteran are not enough", () -> has("elite") && !has("full_host"), DeedTests::got)
         .run(() -> { men.get(0).service = 0; men.get(3).service = 900; }).pause(90).check("nor are all six, but never at once", () -> !has("full_host"), DeedTests::got)
         .run(() -> men.get(0).service = 900).pause(45).run(() -> men.get(1).remove(Entity.RemovalReason.UNLOADED_TO_CHUNK)).pause(2).check("one of them is far away", () -> host().live(men.get(1).soldierId) == null && host().entry(men.get(1).soldierId).alive(), () -> host().entry(men.get(1).soldierId).state)
         .pause(90).check("one Elite of each final class", () -> has("full_host"), DeedTests::got).check("with its experience, and no Recruit among them", () -> p.experienceLevel > 20 && !has("nobody_to_knight"), () -> p.experienceLevel)
         .run(() -> { men.get(0).origin = id("recruit"); }).pause(90).check("from nobody to knight", () -> has("nobody_to_knight"), DeedTests::got);

        t.section("what he once was").run(() -> { var tag = men.get(0).saveWithoutId(new CompoundTag()); one = com.kuroneko87.bannerhost.Bannerhost.SOLDIER.get().create(level); one.load(tag); }).check("is saved with him", () -> one.origin.equals(id("recruit")) && one.intendedClass().equals(id("knight")), () -> one.origin)
         .run(() -> { var tag = men.get(2).saveWithoutId(new CompoundTag()); tag.remove("Origin"); tag.remove("UUID"); tag.putUUID("SoldierId", UUID.randomUUID()); one = com.kuroneko87.bannerhost.Bannerhost.SOLDIER.get().create(level); one.load(tag); one.setPos(at.getX(), at.getY(), at.getZ() - 8); level.addFreshEntity(one); men.add(one); }).pause(5)
         .check("a soldier of an older world counts as what he is now", () -> id("pikeman").equals(one.origin) && host().entry(one.soldierId) != null, () -> one.origin);

        t.section("battles").run(() -> { fresh("Winner"); one = served("knight", 0, 0, 0); one.setNoAi(true); }).pause(5).run(() -> slay(one, 7)).pause(160).check("seven are no battle", () -> !has("victory"), DeedTests::got)
         .run(() -> slay(one, 8)).pause(160).check("eight are", () -> has("victory") && !has("no_losses") && !has("retreat") && !has("flank") && !has("garrison"), DeedTests::got)
         .run(() -> { var s = served("militia", 0, 2, 0); }).pause(5).run(() -> { slay(one, 20); men.get(1).kill(); }).pause(160).check("twenty, but one fell", () -> !has("no_losses"), DeedTests::got)
         .run(() -> { tweak(Config.VICTORY, 0); slay(one, 20); }).pause(160).check("twenty and nobody fell, also with the victory call switched off", () -> has("no_losses"), DeedTests::got).run(() -> tweak(Config.VICTORY, 8))
         .run(() -> { horn(); CommandHornItem.retreat(p); }).run(() -> slay(one, 8)).pause(160).check("falling back from nobody is no retreat", () -> !has("retreat"), DeedTests::got)
         .run(() -> Command.follow(p)).pause(5).run(() -> { foe = big(0, 6); one.setTarget(foe); seen = one.getTarget() + " " + one.isNoAi(); horn(); CommandHornItem.retreat(p); foe.discard(); }).pause(5).run(() -> slay(one, 8)).pause(160).check("a victory after a retreat", () -> has("retreat") && !has("flank"), () -> seen + " " + got())
         .run(() -> { host().entry(one.soldierId).squad = 1; Command.garrison(p, at); }).pause(5).run(() -> slay(one, 8)).pause(160).check("a garrison, but its lord stands beside it", () -> squadOne().duty == Squad.Duty.GARRISON && !has("garrison"), DeedTests::got)
         .run(() -> { one.setNoAi(true); go(level, at.offset(0, 0, -60)); }).pause(20).run(() -> slay(one, 8)).pause(160).check("and when he is away", () -> has("garrison"), () -> Math.round(one.distanceTo(p)) + " " + got())
         .run(() -> men.forEach(Entity::discard));
        t.section("from the side").run(() -> { fresh("Hannibal"); for (int i = 0; i < 6; i++) served("knight", 0, i - 2, -3); }).pause(5).run(() -> { foe = big(0, 14); foe.setHealth(6); Command.flank(p, foe); }).until(500, () -> !foe.isAlive()).run(() -> slay(men.get(0), 8)).pause(200)
         .check("a battle with a flank attack", () -> !foe.isAlive() && has("flank"), () -> foe.isAlive() + " " + got());
        t.section("the Nether").check("not yet", () -> !has("nether"), DeedTests::got).run(() -> { var s = men.get(0); host().entry(s.soldierId).dimension = "minecraft:the_nether"; s.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK); host().entry(s.soldierId).dimension = "minecraft:the_nether"; }).pause(90).check("a soldier in the Nether", () -> has("nether"), DeedTests::got)
         .run(() -> { men.forEach(Entity::discard); men.clear(); });
        if (wizards && paladins && archers) t.section("circle of masters").run(() -> { fresh("Magister"); for (var c : List.of("archmage", "priest", "paladin")) served(c, 900, men.size(), -3); }).pause(90).check("three are not four", () -> has("magic") && !has("masters"), DeedTests::got)
         .run(() -> served("ranger", 900, 4, -3)).pause(90).check("four masters", () -> has("masters") && !has("full_host"), DeedTests::got).run(() -> { men.forEach(Entity::discard); men.clear(); });
    }
    /** Pictures of the page: everything that is not hidden, except the last ones. */
    static void page(Script t) {
        t.section("the page").run(() -> { for (var a : all()) { var d = a.value().display().get(); var n = a.id().getPath(); if (!d.isHidden() && !n.equals("full_host") && !n.equals("fifty_soldiers") && !n.equals("masters")) for (var c : a.value().criteria().keySet()) ClientScenes.viewer.getAdvancements().award(a, c); } }).pause(40);
        int[] steps = {0, 20, -7, -20};
        for (int i = 0; i < steps.length; i++) { int k = i; t.run(() -> ClientScenes.CLIENT.add(() -> ClientScenes.eyes.advancements(steps[k]))).pause(15); ClientScenes.picture(t, "advancements" + k); t.pause(15); }
    }
    private static Squad squadOne() { return host().squad(p.getUUID(), 1); }
    private static boolean mod(String id) { return net.neoforged.fml.ModList.get().isLoaded(id); }
}
