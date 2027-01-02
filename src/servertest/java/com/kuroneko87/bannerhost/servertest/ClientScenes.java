// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.compat.CompatManager;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.GameType;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import static com.kuroneko87.bannerhost.servertest.ServerTests.*;

/** Scenes for a real game window. The server side runs here; pictures and client checks are queued for the client. */
final class ClientScenes {
    /** Work for the client thread. Never blocks the server. */
    static final Queue<Runnable> CLIENT = new ConcurrentLinkedQueue<>();
    static volatile boolean finished;
    static ServerPlayer viewer;
    static int pictures;
    static com.kuroneko87.bannerhost.board.RecruitmentBoard board;

    interface Eyes { void picture(String name); boolean beaming(int entity); boolean animator(); String shown(); String unknown(); String screen(); void press(int button); String horn(com.kuroneko87.bannerhost.item.HornCall c); void openSquads(); default void click(int x, int y) {} default void type(String t) {} default void wide() {} default void advancements(int scroll) {} }
    static volatile Eyes eyes;

    private static final class Answer { volatile Boolean ok; volatile String text = "no answer from the client"; }

    static void ask(Script t, String name, Supplier<Boolean> question, Supplier<String> detail) {
        var a = new Answer();
        t.run(() -> CLIENT.add(() -> { try { a.text = detail.get(); a.ok = question.get(); } catch (Throwable e) { a.text = e.toString(); a.ok = false; } }))
         .until(100, () -> a.ok != null).check(name, () -> Boolean.TRUE.equals(a.ok), () -> a.text);
    }
    static void picture(Script t, String name) { t.run(() -> { String n = String.format(Locale.ROOT, "%02d_%s.png", ++pictures, name); CLIENT.add(() -> eyes.picture(n)); }); }
    static void picture(String name) { if (eyes == null) return; String n = String.format(Locale.ROOT, "%02d_%s.png", ++pictures, name); CLIENT.add(() -> eyes.picture(n)); }
    static boolean has(String id) { return BuiltInRegistries.ITEM.containsKey(net.minecraft.resources.ResourceLocation.parse(id)); }
    static String first(String... ids) { for (var i : ids) if (has(i)) return i; return null; }

    /** Plays the scenes on a server without a window, to check the scenes themselves. */
    static void rehearse() {
        join("Viewer", new net.minecraft.core.BlockPos(0, -60, 0));
        eyes = new Eyes() {
            @Override public void picture(String name) { script.print("NOTE picture " + name + (a == null ? "" : ", soldier " + (a.controller.current() == null ? "idle" : a.controller.current().id()) + " " + a.castInfo())); }
            @Override public boolean beaming(int entity) { return a.castInfo().contains("beam"); }
            @Override public boolean animator() { return false; }
            @Override public String shown() { return "[rehearsal]"; }
            @Override public String unknown() { return "[]"; }
            @Override public String screen() { return viewer.containerMenu instanceof com.kuroneko87.bannerhost.board.BoardMenu ? "BoardScreen (rehearsal)" : viewer.containerMenu instanceof com.kuroneko87.bannerhost.menu.CommandMenu ? "CommandScreen (rehearsal)" : "SoldierScreen (rehearsal: " + viewer.containerMenu.getClass().getSimpleName() + ")" + (viewer.containerMenu instanceof com.kuroneko87.bannerhost.menu.SoldierMenu x ? ", " + x.className().getString() : ""); }
            @Override public void openSquads() { com.kuroneko87.bannerhost.menu.CommandMenu.open(viewer); }
            @Override public String horn(com.kuroneko87.bannerhost.item.HornCall c) { return "rehearsal 48"; }
            @Override public void press(int button) { viewer.containerMenu.clickMenuButton(viewer, button); }
        };
    }

    static void scene() {
        at = nextSite();
        viewer.teleportTo(level, at.getX() + 5.5, at.getY() + 0.6, at.getZ() + 2.0, 90, 8);
        viewer.setGameMode(GameType.CREATIVE); viewer.getAbilities().flying = true; viewer.onUpdateAbilities();
    }

    static void waitForPlayer(Script t) {
        t.section("client").until(6000, () -> !server.getPlayerList().getPlayers().isEmpty()).run(() -> { viewer = server.getPlayerList().getPlayers().get(0); viewer.setGameMode(GameType.CREATIVE); })
         .pause(60).check("a real player is in the world", () -> viewer != null, () -> "");
    }

    static void add(Script t) {
        t.section("client scenes").run(() -> level.setDayTime(6000));
        var weapons = new LinkedHashMap<String, String>();
        weapons.put("minecraft:iron_sword", "minecraft:shield"); weapons.put("bannerhost:iron_pike", null); weapons.put("bannerhost:iron_halberd", null);
        for (var w : new String[]{first("spartan_weaponry_unofficial:iron_greatsword"), first("magistuarmory:iron_zweihander"), first("magistuarmory:iron_bastardsword")}) if (w != null) weapons.put(w, null);
        weapons.forEach((w, off) -> {
            String name = w.substring(w.indexOf(':') + 1);
            t.run(() -> { scene(); a = soldier(at, 0, 0, "t:red", "bannerhost:man_at_arms", w, off); hold(a); m = dummy(at, 0, 2.2); }).pause(30).until(100, () -> a.controller.current() != null);
            for (int i = 0; i < 5; i++) { picture(t, name + "_" + i); t.pause(3); }
            t.check(name + " hits", () -> !hits(a, m).isEmpty(), () -> hits(a, m).size() + " hits");
        });
        if (!CompatManager.has("weapon_profiles") && !CompatManager.has("spell_casting")) ask(t, "no animation library is touched", () -> !eyes.animator(), () -> "animator " + eyes.animator());

        String plate = first("magistuarmory:knight_chestplate", "minecraft:iron_chestplate"), set = plate.replace("_chestplate", "");
        t.run(() -> { scene(); for (int i = 0; i < 4; i++) { var s = soldier(at, 0, i * 1.2, "t:red", "bannerhost:militia", i % 2 == 0 ? "minecraft:iron_sword" : "bannerhost:iron_pike", i % 2 == 0 ? first("magistuarmory:iron_heatershield", "minecraft:shield") : null); s.setNoAi(true); s.setYRot(-90); s.setYHeadRot(-90); s.setYBodyRot(-90);
              s.setItemSlot(EquipmentSlot.HEAD, item(set + "_helmet")); s.setItemSlot(EquipmentSlot.CHEST, item(set + "_chestplate")); s.setItemSlot(EquipmentSlot.LEGS, item(set + "_leggings")); s.setItemSlot(EquipmentSlot.FEET, item(set + "_boots")); } }).pause(30);
        picture(t, "armoured_line");

        t.section("client archers").run(() -> { scene(); a = soldier(at, 1, 0.3, "t:red", "bannerhost:crossbowman", "minecraft:crossbow", null); b = soldier(at, -0.6, 1.8, "t:red", "bannerhost:longbowman", "minecraft:bow", null); hold(a); hold(b); m = dummy(at, 0, 12); m.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 12.5); }).until(100, () -> a.isUsingItem() && b.isUsingItem()).pause(8);
        picture(t, "loading_and_drawing"); t.until(100, () -> net.minecraft.world.item.CrossbowItem.isCharged(a.getMainHandItem())).pause(4); picture(t, "crossbow_aimed");
        t.until(100, () -> !hits(a, m).isEmpty()).check("the crossbowman hits", () -> !hits(a, m).isEmpty(), () -> hits(a, m).size() + " hits");

        // Four strangers beside a board, then its list, then the one who was hired.
        t.section("client board").run(() -> { scene(); board = HostTests.board(viewer, at.offset(0, 0, 1), null, 90); })
         .run(() -> { for (int i = 0; i < 8; i++) { var s = soldier(at, i < 4 ? 0 : -2, 3.2 + i % 4 * 1.1, "t:red", "bannerhost:militia", null, null); s.setNoAi(true); s.setLook(i * 2 + i / 4); s.setYRot(-90); s.setYHeadRot(-90); s.setYBodyRot(-90); } }).pause(30);
        picture(t, "recruits_and_board");
        t.run(() -> { scene(); board = HostTests.board(viewer, at, null); viewer.teleportTo(level, at.getX() + 1, at.getY(), at.getZ() + 3.2, 180, 8); }).pause(20); picture(t, "recruitment_board");
        t.run(() -> { HostTests.want(board, "recruit"); viewer.getInventory().clearContent(); viewer.setGameMode(GameType.SURVIVAL); viewer.getInventory().add(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLD_INGOT, 2)); HostTests.click(viewer, at); }).pause(20);
        picture(t, "board_screen"); ask(t, "the board's screen is open", () -> eyes.screen().contains("BoardScreen"), () -> eyes.screen());
        t.run(() -> CLIENT.add(() -> eyes.press(0))).pause(25)
         .check("pressing Hire brings a soldier", () -> HostTests.army(viewer).size() == 1 && HostTests.money(viewer) == 16, () -> HostTests.army(viewer).size() + " soldiers, gold " + HostTests.money(viewer));
        picture(t, "board_after_hiring");
        t.run(() -> { viewer.closeContainer(); viewer.getInventory().clearContent(); }).pause(5);

        t.section("client screen")
         .run(() -> { a = HostTests.army(viewer).get(0); a.teleportTo(at.getX() + 1.5, at.getY(), at.getZ() + 1.5); a.guardHere(); a.setIntendedClass(com.kuroneko87.bannerhost.Bannerhost.id("militia")); a.experience = 100; a.service = 300; a.setItemSlot(EquipmentSlot.MAINHAND, item("bannerhost:iron_spear")); a.setItemSlot(EquipmentSlot.CHEST, item("minecraft:iron_chestplate")); a.receive(item("minecraft:bread"));
              viewer.teleportTo(level, at.getX() + 5, at.getY() + 0.6, at.getZ() + 1.5, 90, 8); viewer.getInventory().add(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLD_INGOT, 3)); viewer.setGameMode(GameType.SURVIVAL);
              com.kuroneko87.bannerhost.menu.SoldierMenu.open(viewer, a); }).pause(20);
        picture(t, "soldier_screen");
        ask(t, "the soldier's screen is open", () -> eyes.screen().contains("SoldierScreen"), () -> eyes.screen());
        t.pause(5).run(() -> CLIENT.add(() -> eyes.press(HostTests.offer((com.kuroneko87.bannerhost.menu.SoldierMenu) viewer.containerMenu, "militia_to_spearman")))).pause(25)
         .check("pressing the button promotes and takes 3 nuggets", () -> a.intendedClass().getPath().equals("spearman") && HostTests.money(viewer) == 24, () -> a.intendedClass() + ", gold " + HostTests.money(viewer));
        ask(t, "and the screen shows the new class", () -> eyes.screen().endsWith(", " + com.kuroneko87.bannerhost.military.Rank.title(a.intendedClass(), a.service).getString()), () -> eyes.screen());
        picture(t, "after_promotion");
        t.pause(5).run(() -> { viewer.closeContainer(); viewer.setGameMode(GameType.CREATIVE); viewer.getInventory().clearContent(); }).pause(10);

        for (var c : com.kuroneko87.bannerhost.item.HornCall.values()) ask(t, "the call " + c.name().toLowerCase(Locale.ROOT) + " has a file and fades over the set distance", () -> eyes.horn(c).endsWith(" 48"), () -> eyes.horn(c));
        t.section("client squads").run(() -> { scene(); viewer.setGameMode(GameType.CREATIVE); viewer.getAbilities().flying = false; viewer.onUpdateAbilities(); viewer.teleportTo(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0); HostTests.p = viewer; HostTests.army(viewer).forEach(net.minecraft.world.entity.Entity::discard);
              for (int i = 0; i < 8; i++) SquadTests.of(viewer, i % 4 - 2, -3 - i / 4); for (int i = 0; i < 3; i++) { var s = SquadTests.of(viewer, i, -6); s.setItemSlot(EquipmentSlot.MAINHAND, item("minecraft:bow")); s.setItemSlot(EquipmentSlot.OFFHAND, net.minecraft.world.item.ItemStack.EMPTY); }
              viewer.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, item("bannerhost:command_horn")); }).pause(10)
         .run(() -> { com.kuroneko87.bannerhost.host.Command.assign(viewer, 1); com.kuroneko87.bannerhost.host.Command.select(viewer, 1); }).pause(120)
         .run(() -> { com.kuroneko87.bannerhost.host.Command.guard(viewer); viewer.teleportTo(level, at.getX() + 5, at.getY() + 3, at.getZ() + 5, 140, 25); viewer.getAbilities().flying = true; viewer.onUpdateAbilities(); }).pause(40);
        picture(t, "squad_line_outlined");
        t.run(() -> CLIENT.add(() -> eyes.openSquads())).pause(20);
        picture(t, "squad_screen"); ask(t, "the squad screen is open", () -> eyes.screen().contains("CommandScreen"), () -> eyes.screen());
        t.run(() -> CLIENT.add(() -> eyes.press(com.kuroneko87.bannerhost.menu.CommandMenu.FORMATION + com.kuroneko87.bannerhost.military.Formation.SQUARE.ordinal()))).pause(15)
         .check("a button of it changes the formation", () -> HostTests.host().squad(viewer.getUUID(), 1).formation == com.kuroneko87.bannerhost.military.Formation.SQUARE, () -> HostTests.host().squad(viewer.getUUID(), 1).formation)
         .run(() -> viewer.closeContainer()).pause(100);
        picture(t, "squad_square");
        t.run(() -> { HostTests.p = viewer; HostTests.army(viewer).stream().skip(3).forEach(net.minecraft.world.entity.Entity::discard); for (int i = 0; i < 9; i++) { var x = PhaseOneTests.mine(-6 - i % 3, i / 3, com.kuroneko87.bannerhost.host.Order.FREE); x.setCustomName(net.minecraft.network.chat.Component.literal(List.of("Aldous", "Beatrice", "Corwin", "Dunstan", "Edith", "Frideswide", "Godwin", "Hamon", "Isolde").get(i))); if (i == 1) { x.service = 400; x.setHealth(6); } if (i == 2) x.morale.change(-45); }
              HostTests.enter("Lieutenant", 0); viewer.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, item("bannerhost:command_horn")); }).pause(10)
         .run(() -> { HostTests.army(viewer).stream().filter(z -> HostTests.host().squadOf(z) == null).limit(4).forEach(z -> HostTests.host().entry(z.soldierId).squad = 2); com.kuroneko87.bannerhost.host.Command.selectNone(viewer); com.kuroneko87.bannerhost.host.Command.select(viewer, 1); com.kuroneko87.bannerhost.host.Command.point(viewer, at.offset(8, 0, 0)); com.kuroneko87.bannerhost.host.Command.point(viewer, at.offset(8, 0, 8)); com.kuroneko87.bannerhost.host.Command.patrol(viewer); CLIENT.add(() -> eyes.openSquads()); }).pause(20);
        picture(t, "squad_screen_patrol");
        t.run(() -> CLIENT.add(() -> eyes.press(com.kuroneko87.bannerhost.menu.CommandMenu.ARMY))).pause(50); picture(t, "army_all"); ask(t, "the army screen is open", () -> eyes.screen().contains("ArmyScreen"), () -> eyes.screen());
        t.run(() -> CLIENT.add(() -> eyes.click(60, 36 + 16 + 5))).pause(10); picture(t, "army_soldier");
        t.run(() -> CLIENT.add(() -> eyes.click(14 + 18 + 6, 24))).pause(5).run(() -> CLIENT.add(() -> { eyes.click(230, 38); eyes.type("Northern Gate Guards"); })).pause(5).run(() -> CLIENT.add(() -> eyes.click(210, 114))).pause(30); picture(t, "army_squad"); t.pause(5);
        t.check("clicks give the squad a name and another player a right", () -> { var q = HostTests.host().squad(viewer.getUUID(), 1); return q.name.equals("Northern Gate Guards") && q.rights.values().stream().anyMatch(g -> g.bits() == com.kuroneko87.bannerhost.host.Squad.ORDERS); }, () -> HostTests.host().squad(viewer.getUUID(), 1).name + " " + HostTests.host().squad(viewer.getUUID(), 1).rights)
         .run(() -> { viewer.closeContainer(); CLIENT.add(() -> eyes.openSquads()); }).pause(20); picture(t, "squad_screen_named"); t.pause(26); picture(t, "squad_screen_slid"); t.pause(26); picture(t, "squad_screen_slid2"); t.pause(5).run(() -> viewer.closeContainer()).pause(5);
        t.run(() -> { com.kuroneko87.bannerhost.host.Command.selectNone(viewer); viewer.getInventory().clearContent(); HostTests.army(viewer).forEach(net.minecraft.world.entity.Entity::discard); }).pause(5);

        if (!CompatManager.has("spell_casting")) return;
        if (has("wizards:staff_fire") && has("paladins:holy_staff")) {
            t.section("client casters").run(() -> { scene(); viewer.teleportTo(level, at.getX() + 5.0, at.getY() + 1.0, at.getZ() + 6.0, 150, 12);
                  String[][] who = {{"battlemage", "wizards:staff_fire", "wizards:wizard_robe"}, {"priest", "paladins:holy_staff", "paladins:priest_robe"}, {"paladin", "paladins:iron_mace", "paladins:paladin_armor"}, {"ranger", "archers:composite_longbow", "archers:archer_armor"}};
                  for (int i = 0; i < 4; i++) { var x = soldier(at, i * 1.6 - 1, 0, "t:red", "bannerhost:" + who[i][0], who[i][1], i == 2 ? "paladins:iron_kite_shield" : null); hold(x); x.setYRot(0); x.setYBodyRot(0); x.setYHeadRot(0); for (var part : List.of("head", "chest", "legs", "feet")) if (has(who[i][2] + "_" + part)) x.receive(item(who[i][2] + "_" + part)); x.equipFromPack(); if (i == 0) a = x; if (i == 1) b = x; }
                  c = soldier(at, 2, 2.5, "t:red", "bannerhost:militia", null, null); c.setNoAi(true); }).pause(30);
            picture(t, "casters"); t.run(() -> c.setHealth(4)).until(60, () -> !b.castInfo().isEmpty()).pause(6); picture(t, "priest_casts"); t.until(80, () -> b.castInfo().isEmpty()).pause(4); picture(t, "priest_heals"); t.check("the priest heals", () -> c.getHealth() > 4, () -> c.getHealth())
             .run(() -> { m = dummy(at, -1, 9); }).until(100, () -> !a.castInfo().isEmpty()).pause(10); picture(t, "battlemage_casts"); t.pause(20).run(() -> m.discard());
        }
        if (CompatManager.has("trinkets")) {
            t.section("client trinkets").run(() -> { scene(); HostTests.p = viewer; viewer.getInventory().clearContent(); viewer.getInventory().add(IntegrationTests.strongRing()); if (com.kuroneko87.bannerhost.economy.Money.installed() != null) com.kuroneko87.bannerhost.economy.Money.installed().set(viewer, 5000); a = PhaseOneTests.mine(0, 3, com.kuroneko87.bannerhost.host.Order.FREE); a.setIntendedClass(com.kuroneko87.bannerhost.Bannerhost.id("recruit")); a.experience = 60; a.setCustomName(net.minecraft.network.chat.Component.literal("Osbert")); }).pause(20)
             .run(() -> com.kuroneko87.bannerhost.menu.SoldierMenu.open(viewer, a)).pause(20).run(() -> CLIENT.add(() -> eyes.click(16, 184 + 22 + 8))).pause(5).run(() -> CLIENT.add(() -> eyes.click(8 + 18 + 8, 114 + 8))).pause(15); picture(t, "trinkets");
            t.pause(5).check("clicks put a ring on him", () -> IntegrationTests.worn(a) == 1, () -> IntegrationTests.worn(a) + " worn").run(() -> { viewer.closeContainer(); a.discard(); }).pause(5);
        }
        String staff = first("wizards:staff_fire", "wizards:staff_arcane", "minecraft:stick"), wand = first("paladins:holy_wand", "paladins:acolyte_wand", "minecraft:stick");
        t.section("client spells").run(() -> { scene(); a = soldier(at, 0, -2, "t:red", "fireballer", staff, null); hold(a); SpellTests.give(a, "spell_power:fire", 10); m = dummy(at, 0, 6); })
         .until(200, () -> a.controller.current() == SpellTests.spell(a)).check("Fireball is being cast", () -> !a.castInfo().isEmpty(), () -> a.castInfo()).pause(8);
        picture(t, "fireball_cast"); t.until(100, () -> SpellTests.spell(a).released > 0).pause(1); picture(t, "fireball_release"); t.pause(3); picture(t, "fireball_flight"); t.pause(12); picture(t, "fireball_hit");
        t.check("Fireball hits", () -> !hits(a, m).isEmpty(), () -> hits(a, m).size() + " hits")
         .run(() -> { scene(); a = soldier(at, 0, -2, "t:red", "beamer", staff, null); hold(a); SpellTests.give(a, "spell_power:arcane", 10); m = dummy(at, 0, 6); })
         .until(200, () -> SpellTests.spell(a).ticksFired > 3);
        t.pause(20); picture(t, "beam_start"); ask(t, "the client sees the beam", () -> eyes.beaming(a.getId()), () -> "cast " + a.castInfo()); t.pause(10); picture(t, "beam_middle");
        t.until(200, () -> a.castInfo().isEmpty()).pause(10); picture(t, "beam_ended"); ask(t, "and sees it end", () -> !eyes.beaming(a.getId()), () -> "");
        t.run(() -> { scene(); a = soldier(at, 0, -1, "t:red", "healer", wand, null); b = soldier(at, 0, 4, "t:red", "bannerhost:militia", "minecraft:iron_sword", null); hold(a); hold(b); b.setNoAi(true); SpellTests.give(a, "spell_power:healing", 6); b.setHealth(5); })
         .until(200, () -> a.controller.current() == SpellTests.spell(a)).pause(8); picture(t, "heal_cast"); t.until(100, () -> SpellTests.spell(a).released > 0).pause(2); picture(t, "heal_effect");
        t.check("the ally is healed", () -> b.getHealth() > 5, () -> "5 to " + b.getHealth());
        ask(t, "the client played animations", () -> !eyes.shown().equals("[]"), () -> eyes.shown()); ask(t, "and knew all of them", () -> eyes.unknown().equals("[]"), () -> eyes.unknown());
    }
}
