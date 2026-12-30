// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.google.gson.*;
import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.compat.CompatManager;
import com.kuroneko87.bannerhost.host.*;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;

import java.nio.file.*;
import java.util.*;

import static com.kuroneko87.bannerhost.servertest.HostTests.*;
import static com.kuroneko87.bannerhost.servertest.IntegrationTests.mod;
import static com.kuroneko87.bannerhost.servertest.ServerTests.*;

/** What a long-lived world goes through: loading again and again, and mods that come and go. */
final class BetaTests {
    static Soldier s, u; static List<Soldier> men = new ArrayList<>(); static JsonObject then, now;

    static Soldier again(Soldier s) { var tag = s.saveWithoutId(new CompoundTag()); var u = Bannerhost.SOLDIER.get().create(level); u.load(tag); s.discard(); u.setUUID(UUID.randomUUID()); level.addFreshEntity(u); return u; }

    static void add(Script t) {
        for (var c : List.of("knight", "recruit", "militia")) t.section("loaded again").run(() -> { at = nextSite(); s = soldier(at, 0, 0, "t:red", "bannerhost:" + c, "minecraft:iron_sword", null); s.setHealth(11); }).pause(3).run(() -> { for (int i = 0; i < 3; i++) s = again(s); }).pause(12)
         .check("a wounded " + c + " is neither healed nor hurt by it", () -> s.getHealth() == 11, () -> s.getHealth()).run(() -> { s.setHealth(s.getMaxHealth()); s = again(s); }).pause(12).check("and one in full health stays so", () -> s.getHealth() == s.getMaxHealth(), () -> s.getHealth() + " of " + s.getMaxHealth()).run(() -> s.discard());
        t.run(() -> { at = nextSite(); s = soldier(at, 0, 0, "t:red", "bannerhost:knight", "minecraft:iron_sword", null); s.setHealth(20); }).pause(3).run(() -> { s = again(s); s.invulnerableTime = 0; s.hurt(level.damageSources().generic(), 6); }).pause(12).check("a blow in the first moment counts", () -> s.getHealth() == 14, () -> s.getHealth()).run(() -> s.discard());
    }

    // ---- mods come and go ----

    static final String[][] WHO = {{"archmage", "wizards:staff_netherite_fire", "wizards:arcane_robe_chest"}, {"priest", "paladins:ruby_holy_staff", "paladins:prior_robe_chest"}, {"paladin", "paladins:iron_mace", "paladins:paladin_armor_chest"}, {"ranger", "archers:composite_longbow", "archers:archer_armor_chest"},
            {"knight", "magistuarmory:steel_shortsword", "magistuarmory:knight_chestplate"}, {"halberdier", "spartan_weaponry_unofficial:iron_halberd", "minecraft:iron_chestplate"}, {"man_at_arms", "minecraft:iron_sword", "minecraft:iron_chestplate"}};
    static final Path FILE = Path.of("mods-come-and-go.json");

    static JsonObject facts(Soldier s) {
        var o = OldWorld.facts(s); o.remove("health");
        var x = new ArrayList<String>(); var tr = CompatManager.trinkets(); if (tr != null) for (int i = 0; i < tr.places(s).size(); i++) if (!tr.get(s, i).isEmpty()) x.add(tr.places(s).get(i) + " " + OldWorld.item(tr.get(s, i))); o.addProperty("trinkets", x.toString());
        var bag = new ArrayList<String>(); for (int i = 0; i < s.pack.getContainerSize(); i++) if (!s.pack.getItem(i).isEmpty()) bag.add(OldWorld.item(s.pack.getItem(i))); Collections.sort(bag); o.addProperty("pack", bag.toString()); // where in the pack does not matter
        return o;
    }
    static JsonObject all() { var o = new JsonObject(); host().loaded().stream().sorted(Comparator.comparing(s -> s.getName().getString())).forEach(s -> o.add(s.soldierId.toString(), facts(s))); return o; }
    static void write(Script t) {
        t.section("mods come and go, all there").run(() -> { at = OldWorld.PLACE; for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) level.setChunkForced((at.getX() >> 4) + x, (at.getZ() >> 4) + z, true); }).pause(60).run(() -> {
            p = enter("Collector", 0); men.clear(); int i = 0;
            for (var w : WHO) {
                var s = PhaseOneTests.mine(i % 4 * 2 - 3, 3 + i / 4 * 2, Order.FREE); s.setIntendedClass(Bannerhost.id(w[0])); s.setCustomName(Component.literal("Modded " + w[0])); s.experience = 11 * i; s.service = 350;
                s.setItemSlot(EquipmentSlot.MAINHAND, item(w[1])); s.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY); s.setItemSlot(EquipmentSlot.CHEST, item(w[2])); s.getMainHandItem().setDamageValue(5);
                // the pack holds modded things too, and a vanilla one that carries something of a mod
                for (var k : List.of("wizards:staff_frost", "magistuarmory:steel_zweihander", "spartan_weaponry_unofficial:iron_greatsword", "numismaticoverhaul:gold_coin", "minecraft:diamond")) s.pack.addItem(item(k));
                s.pack.addItem(IntegrationTests.strongRing()); var l = CompatManager.trinkets().places(s); CompatManager.trinkets().set(s, l.indexOf("ring"), IntegrationTests.strongRing());
                s.guardHere(); men.add(s); i++;
            } }).pause(45).run(() -> { int i = 0; for (var s : men) host().entry(s.soldierId).squad = 1 + i++ % 2; host().changed(); leave(p); }).pause(30)
         .run(() -> { try { Files.writeString(FILE, new GsonBuilder().setPrettyPrinting().create().toJson(all())); } catch (java.io.IOException e) { throw new RuntimeException(e); } }).check("written", () -> all().size() == WHO.length, () -> all().size());
    }
    static void load(Script t, String what) {
        t.section(what).run(() -> { try { then = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject(); } catch (java.io.IOException e) { throw new RuntimeException(e); } }).until(400, () -> host().loaded().size() >= then.size()).pause(30).run(() -> now = all())
         .check("everybody is there, once", () -> now.keySet().equals(then.keySet()) && host().loaded().size() == then.size(), () -> now.size() + " of " + then.size());
    }
    /** Names, classes, orders, squads and everything vanilla stay, whatever is missing. */
    static void without(Script t) {
        load(t, "mods come and go, some missing");
        t.check("who they are has not changed", () -> kept().isEmpty(), BetaTests::kept).check("each acts as something this game has", () -> host().loaded().stream().allMatch(s -> com.kuroneko87.bannerhost.military.ClassRegistry.available(s.activeClass())), () -> host().loaded().stream().map(s -> s.intendedClass().getPath() + " as " + s.activeClass().getPath()).toList())
         .note(() -> "missing items now: " + OldWorld.differences(then, now, "").stream().filter(d -> !d.contains("acts as")).count());
    }
    static List<String> kept() { return OldWorld.differences(then, now, "").stream().filter(d -> !d.matches(".*/(mainhand|chest|pack|trinkets|acts as).*") || d.contains("minecraft:diamond") && !d.substring(d.indexOf(" became ")).contains("minecraft:diamond")).toList(); }
    static void back(Script t) { load(t, "mods come and go, all back"); t.check("and has all of his things", () -> OldWorld.differences(then, now, "").isEmpty(), () -> OldWorld.differences(then, now, "")); }
}
