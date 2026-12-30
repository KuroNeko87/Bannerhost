// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.Config;
import com.kuroneko87.bannerhost.combat.*;
import com.kuroneko87.bannerhost.compat.CompatManager;
import com.kuroneko87.bannerhost.compat.spellengine.SpellCastAction;
import com.kuroneko87.bannerhost.economy.*;
import com.kuroneko87.bannerhost.host.Order;
import com.kuroneko87.bannerhost.menu.SoldierMenu;
import com.kuroneko87.bannerhost.military.*;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.AABB;
import net.neoforged.fml.ModList;

import java.util.*;

import static com.kuroneko87.bannerhost.servertest.HostTests.*;
import static com.kuroneko87.bannerhost.servertest.ServerTests.*;

/** The delivered classes, equipment, trinkets and money of other mods, and what is left without them. */
final class IntegrationTests {
    static final List<String> MAGIC = List.of("apprentice", "battlemage", "archmage", "acolyte", "priest", "paladin", "ranger");
    static final Map<String, String> BRANCH = Map.of("recruit_to_apprentice", "wizards", "recruit_to_acolyte", "paladins", "man_at_arms_to_paladin", "paladins", "archer_to_ranger", "archers");
    static Soldier s, u; static float health; static double near; static List<ItemStack> kept;

    static boolean mod(String id) { return ModList.get().isLoaded(id); }
    static SpellCastAction action(Soldier s, String id) { return (SpellCastAction) s.controller.actions().stream().filter(x -> x.id().equals(id)).findFirst().orElseThrow(); }
    static int casts(Soldier s, String part) { return s.controller.actions().stream().filter(x -> x instanceof SpellCastAction && x.id().contains(part)).mapToInt(x -> ((SpellCastAction) x).released).sum(); }
    /** What somebody would really give him for this spell. */
    static String weapon(String spell) {
        return spell.contains("arcane") ? "wizards:staff_arcane" : spell.contains("fire") ? "wizards:staff_fire" : spell.contains("frost") ? "wizards:staff_frost" : spell.startsWith("archers") ? "archers:composite_longbow" : spell.contains("judgement") ? "paladins:iron_mace" : "paladins:holy_staff";
    }

    static void add(Script t) {
        t.section("integration data").check("every item of an installed mod exists", () -> wrongItems().isEmpty(), IntegrationTests::wrongItems)
         .check("every class of the tree has promotions that lead somewhere", () -> JsonRegistry.PROMOTIONS.values().values().stream().allMatch(x -> ClassRegistry.exists(x.from()) && ClassRegistry.exists(x.to())), () -> JsonRegistry.PROMOTIONS.values().size())
         .check("no data file was refused", () -> ClassRegistry.lastErrors.stream().allMatch(e -> e.startsWith("reloadtest:")) /* broken on purpose by an earlier test */ && JsonRegistry.LOADOUTS.lastErrors.isEmpty() && JsonRegistry.RECRUITMENTS.lastErrors.isEmpty() && JsonRegistry.PROMOTIONS.lastErrors.isEmpty() && JsonRegistry.POOLS.lastErrors.isEmpty(), () -> ClassRegistry.lastErrors + " " + JsonRegistry.LOADOUTS.lastErrors + " " + JsonRegistry.POOLS.lastErrors);

        BRANCH.forEach((id, m) -> {
            var x = Bannerhost.id(id);
            t.run(() -> { at = nextSite(); leave(p); p = enter("Archon", 1); s = PhaseOneTests.mine(0, 2, Order.FREE); s.setIntendedClass(JsonRegistry.PROMOTIONS.values().get(x).from()); s.experience = 200; p.getInventory().add(new ItemStack(Items.GOLD_INGOT, 20)); })
             .check(id + (mod(m) ? " is offered" : " is not offered without " + m), () -> Market.offers(p, s).stream().anyMatch(o -> o.id().equals(x)) == mod(m), () -> Market.offers(p, s).stream().map(o -> o.id().getPath()).toList());
            if (mod(m)) t.check(id + " works", () -> Market.accept(p, s, Market.Kind.PROMOTE, x) == null && s.intendedClass().equals(JsonRegistry.PROMOTIONS.values().get(x).to()) && s.activeClass().equals(s.intendedClass()), () -> s.intendedClass() + " as " + s.activeClass());
            t.run(() -> s.discard());
        });
        t.check("halls look for them only with their mods", () -> { var open = RecruitmentPool.get(Bannerhost.id("muster_hall")).open().stream().map(e -> e.recruitment().getPath()).toList(); return open.contains("battlemage") == mod("wizards") && open.contains("paladin") == mod("paladins") && open.contains("ranger") == mod("archers") && open.contains("epic_knights_man_at_arms") == mod("magistuarmory") && open.contains("recruit"); }, () -> RecruitmentPool.get(Bannerhost.id("muster_hall")).open().size());

        t.check("and recruits stay the most frequent there", () -> hallShare() > 0.5, IntegrationTests::hallShare);

        t.section("without equipment for sale").run(() -> { at = nextSite(); leave(p); p = enter("Smith", 1); tweak(Config.SELL_EQUIPMENT, false); s = PhaseOneTests.mine(0, 2, Order.FREE); s.setIntendedClass(Bannerhost.id("man_at_arms")); s.experience = 200; p.getInventory().add(new ItemStack(Items.GOLD_BLOCK, 9)); p.getInventory().add(new ItemStack(Items.IRON_INGOT, 64)); })
         .check("a soldier offers promotions and nothing else", () -> { var o = Market.offers(p, s); return o.size() >= 2 && o.stream().allMatch(x -> x.kind() == Market.Kind.PROMOTE); }, () -> Market.offers(p, s).stream().map(o -> o.id().getPath()).toList())
         .check("and asking anyway does not help", () -> Market.accept(p, s, Market.Kind.LOADOUT, Bannerhost.id("iron_armor")) != null && p.getInventory().countItem(Items.IRON_INGOT) == 64, () -> "")
         .check("nobody brings metal", () -> metal().isEmpty(), IntegrationTests::metal).check("everybody can use what he brings", () -> wrongItems().isEmpty(), IntegrationTests::wrongItems)
         .run(() -> { board = board(p, at, null); men.clear(); for (var x : List.of("recruit_with_spear", "recruit_with_sword")) { var id = want(board, x); t.report(Market.recruit(p, board, id) == null, x + " hired", ""); } }).pause(5)
         .check("they come with stone in their hands", () -> { var l = army(p).stream().filter(x -> x != s).map(x -> BuiltInRegistries.ITEM.getKey(x.getMainHandItem().getItem()).toString()).sorted().toList(); return l.equals(List.of("bannerhost:stone_spear", "minecraft:stone_sword")); }, () -> army(p).stream().map(x -> x.getMainHandItem()).toList())
         .run(() -> { tweak(Config.SELL_EQUIPMENT, true); }).check("switched on again all is as before", () -> Market.offers(p, s).stream().anyMatch(o -> o.kind() == Market.Kind.LOADOUT) && JsonRegistry.RECRUITMENTS.values().get(Bannerhost.id("recruit_with_sword")).stacks().get(0).is(Items.IRON_SWORD), () -> "").run(() -> army(p).forEach(Entity::discard));
        t.section("recipes").check("polearms are made of ingots, or of forged heads with Overgeared", () -> { for (var n : List.of("iron_spear", "iron_pike", "iron_halberd")) { var a = server.getRecipeManager().byKey(Bannerhost.id(n)); var b = server.getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("overgeared", "bannerhost/" + n)); if (a.isPresent() == mod("overgeared") || b.isPresent() != mod("overgeared")) return false; } return server.getRecipeManager().byKey(Bannerhost.id("stone_spear")).isPresent(); }, () -> server.getRecipeManager().getRecipes().stream().map(r -> r.id()).filter(r -> r.getNamespace().equals("bannerhost")).toList());

        if (mod("overgeared")) t.check("the forged heads make them in a grid", () -> crafted("spear").equals("iron_spear") && crafted("pike").equals("iron_pike") && crafted("halberd").equals("iron_halberd"), () -> crafted("spear") + " " + crafted("pike") + " " + crafted("halberd"));

        t.section("two hands").run(() -> { at = nextSite(); s = soldier(at, 0, 0, "t:red", "bannerhost:halberdier", "bannerhost:iron_halberd", "minecraft:shield"); hold(s); m = dummy(at, 0, 5); m.setNoAi(true); }).pause(15)
         .check("a halberd is two-handed, with or without Better Combat", () -> WeaponProfiles.of(s.getMainHandItem(), s).twoHanded(), () -> WeaponProfiles.of(s.getMainHandItem(), s).source())
         .check("so the shield stays down", () -> !s.isUsingItem(), () -> s.isUsingItem()).run(() -> { s.setItemSlot(EquipmentSlot.MAINHAND, item("minecraft:iron_sword")); }).until(60, () -> s.isUsingItem()).check("with a sword he raises it", () -> s.isUsingItem(), () -> s.controller.current()).run(() -> { s.discard(); m.discard(); });
        // The other way round it is a matter of taste: packs add lances and javelins to the tag, and with Better Combat its own word counts anyway.
        t.check("the tag knows all two-handed weapons of Better Combat", () -> disagree().stream().noneMatch(x -> x.endsWith(" two")), () -> disagree().stream().filter(x -> x.endsWith(" two")).toList()).note(() -> "one-handed for Better Combat only: " + disagree().stream().filter(x -> x.endsWith(" one")).count());

        if (!mod("wizards")) t.section("without the RPG Series").run(() -> { at = nextSite(); s = soldier(at, 0, 0, "t:red", "bannerhost:archmage", "minecraft:iron_sword", null); u = soldier(at, 3, 0, "t:red", "bannerhost:paladin", "minecraft:iron_sword", null); })
              .check("an archmage fights as militia and stays an archmage", () -> s.activeClass().getPath().equals("militia") && s.intendedClass().getPath().equals("archmage"), () -> s.activeClass()).check("a paladin as a man at arms", () -> u.activeClass().getPath().equals("man_at_arms"), () -> u.activeClass()).run(() -> { s.discard(); u.discard(); });
        if (CompatManager.has("spell_casting") && mod("wizards") && mod("paladins") && mod("archers")) magic(t);
        if (mod("spartan_weaponry_unofficial")) for (var w : List.of("arbalestier heavy_crossbow_iron_strengthened", "longbowman longbow_iron_strengthened"))
            t.section("Spartan " + w.split(" ")[1]).run(() -> { at = nextSite(); s = soldier(at, 0, 0, "t:red", "bannerhost:" + w.split(" ")[0], "spartan_weaponry_unofficial:" + w.split(" ")[1], null); hold(s); m = dummy(at, 0, 14); }).until(300, () -> hits(s, m).size() >= 2).check("hits at 14 blocks", () -> hits(s, m).size() >= 2, () -> hits(s, m).size() + " hits, " + s.getMainHandItem() + " " + s.controller.current()).run(() -> { s.discard(); m.discard(); });
        if (CompatManager.has("trinkets")) trinkets(t);
        if (CompatManager.has("money")) money(t);
        else t.section("money").check("prices are in gold alone", () -> !new Cost.Coins(4, Map.of(ResourceLocation.parse("minecraft:gold_nugget"), 1)).describe().getString().contains("or"), () -> "").run(() -> leave(p));
    }

    /** The datapack from docs/examples, copied into the world as it is. */
    static void example(Script t) {
        var guard = ResourceLocation.parse("town_guard:guard");
        t.section("example datapack").check("loads without a complaint", () -> ClassRegistry.exists(guard) && ClassRegistry.lastErrors.isEmpty() && JsonRegistry.PROMOTIONS.lastErrors.isEmpty() && JsonRegistry.LOADOUTS.lastErrors.isEmpty() && JsonRegistry.RECRUITMENTS.lastErrors.isEmpty() && JsonRegistry.POOLS.lastErrors.isEmpty() && JsonRegistry.RANKS.lastErrors.isEmpty(), () -> ClassRegistry.lastErrors + " " + ClassRegistry.exists(guard))
         .check("ordinary boards have its people", () -> { var x = RecruitmentPool.get(RecruitmentPool.DEFAULT); return x.places() == 4 && x.minutes() == 10 && x.open().stream().anyMatch(e -> e.recruitment().equals(guard)); }, () -> RecruitmentPool.get(RecruitmentPool.DEFAULT))
         .run(() -> { at = nextSite(); p = enter("Mayor", 1); s = PhaseOneTests.mine(0, 2, Order.FREE); s.setIntendedClass(Bannerhost.id("militia")); s.experience = 60; p.getInventory().add(new ItemStack(Items.EMERALD, 10)); p.getInventory().add(new ItemStack(Items.OAK_PLANKS, 8)); })
         .check("the promotion costs six emeralds", () -> Market.accept(p, s, Market.Kind.PROMOTE, ResourceLocation.parse("town_guard:militia_to_guard")) == null && p.getInventory().countItem(Items.EMERALD) == 4 && s.activeClass().equals(guard) && s.getMaxHealth() == 28, () -> s.activeClass() + " " + s.getMaxHealth())
         .check("his equipment four and any planks", () -> Market.accept(p, s, Market.Kind.LOADOUT, ResourceLocation.parse("town_guard:watchman")) == null && p.getInventory().isEmpty(), () -> p.getInventory().countItem(Items.EMERALD))
         .check("rules for slots hold", () -> { var c = ClassRegistry.get(guard); return !c.allows(EquipmentSlot.HEAD, item("minecraft:golden_helmet")) && c.allows(EquipmentSlot.HEAD, item("minecraft:iron_helmet")) && !c.allows(EquipmentSlot.OFFHAND, item("minecraft:iron_sword")) && c.allows(EquipmentSlot.MAINHAND, item("bannerhost:iron_pike")); }, () -> "")
         .check("there is a rank above Elite", () -> Rank.idFor(2000).getPath().equals("captain") && Rank.idFor(1000).getPath().equals("elite"), () -> Rank.idFor(2000))
         .check("a trident takes both hands, a halberd still does", () -> item("minecraft:trident").is(WeaponProfiles.TWO_HANDED) && item("bannerhost:iron_halberd").is(WeaponProfiles.TWO_HANDED), () -> "")
         .check("the pyromancer needs his mod", () -> ClassRegistry.available(ResourceLocation.parse("town_guard:pyromancer")) == (mod("wizards") && CompatManager.has("spell_casting")), () -> "").run(() -> s.discard());
        if (mod("wizards") && CompatManager.has("spell_casting")) t.run(() -> { at = nextSite(); s = soldier(at, 0, 0, "t:red", "town_guard:pyromancer", "wizards:staff_fire", null); hold(s); m = dummy(at, 0, 8); }).pause(80).check("he does not cast without runes", () -> casts(s, "fire") == 0, () -> casts(s, "fire"))
         .run(() -> s.receive(new ItemStack(item("runes:fire_stone").getItem(), 2))).pause(200).check("and once for each rune he has", () -> casts(s, "fire") == 2 && s.pack.countItem(item("runes:fire_stone").getItem()) == 0, () -> casts(s, "fire") + " casts").run(() -> { s.discard(); m.discard(); });
        t.run(() -> leave(p));
    }

    static String crafted(String what) {
        var l = new ArrayList<ItemStack>(); l.add(item("overgeared:iron_spear_head")); if (what.equals("halberd")) l.add(item("overgeared:iron_axe_head")); for (int i = 0; i < (what.equals("pike") ? 3 : 2); i++) l.add(new ItemStack(Items.STICK)); while (l.size() < 9) l.add(ItemStack.EMPTY);
        var in = net.minecraft.world.item.crafting.CraftingInput.of(3, 3, l);
        return server.getRecipeManager().getAllRecipesFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING).stream().filter(r -> r.value().matches(in, level)).map(r -> BuiltInRegistries.ITEM.getKey(r.value().assemble(in, level.registryAccess()).getItem()).getPath()).toList().toString().replaceAll("[\\[\\]]", "");
    }
    static double hallShare() { double green = 0, all = 0; for (var e : RecruitmentPool.get(Bannerhost.id("muster_hall")).open()) { all += e.weight(); if (JsonRegistry.RECRUITMENTS.values().get(e.recruitment()).type().getPath().equals("recruit")) green += e.weight(); } return green / all; }
    static List<String> wrongItems() {
        var out = new ArrayList<String>();
        JsonRegistry.LOADOUTS.values().forEach((id, x) -> x.items().forEach(i -> { if (mod(i.getNamespace()) && !BuiltInRegistries.ITEM.containsKey(i)) out.add(id + " " + i); }));
        JsonRegistry.RECRUITMENTS.values().forEach((id, x) -> x.brings().forEach(i -> { if (mod(i.getNamespace()) && !BuiltInRegistries.ITEM.containsKey(i)) out.add(id + " " + i); }));
        // And whoever is offered it must be able to use it.
        JsonRegistry.LOADOUTS.values().forEach((id, x) -> { if (x.available()) for (var c : x.classes()) for (var i : x.stacks()) if (Wielding.isWeapon(i) && !ClassRegistry.get(c).allows(EquipmentSlot.MAINHAND, i)) out.add(c + " may not hold " + i); });
        JsonRegistry.RECRUITMENTS.values().forEach((id, x) -> { if (x.available()) { boolean armed = false; for (var i : x.stacks()) { if (Wielding.isWeapon(i) || BowAction.shoots(i)) { armed = true; if (!ClassRegistry.get(x.type()).allows(EquipmentSlot.MAINHAND, i)) out.add(id + " may not hold " + i); } } if (!armed && !x.brings().isEmpty()) out.add(id + " has no weapon"); } });
        return out;
    }
    static List<String> metal() { var out = new ArrayList<String>(); JsonRegistry.RECRUITMENTS.values().forEach((id, x) -> x.brings().forEach(i -> { if (id.getNamespace().equals("bannerhost") && i.getPath().matches(".*(iron|steel|gold|diamond|netherite|chain|norman|composite).*")) out.add(id + " " + i); })); return out; }
    static List<String> disagree() {
        if (!CompatManager.has("weapon_profiles")) return List.of();
        var out = new ArrayList<String>(); var who = soldier(at, 9, 9, "t:red", "bannerhost:militia", null, null);
        for (var i : BuiltInRegistries.ITEM) { var from = BuiltInRegistries.ITEM.getKey(i).getNamespace();
            // Spartan's weapon data for Better Combat is a mod of its own, and spartan_compat calls hammers and spears one-handed that Spartan calls two-handed.
            if (from.equals("spartan_weaponry_unofficial") && !mod("spartan_bc") || from.equals("spartan_compat")) continue;
            var x = new ItemStack(i); var w = WeaponProfiles.of(x, who); if (Wielding.isWeapon(x) && w.source().equals("bettercombat") && w.twoHanded() != x.is(WeaponProfiles.TWO_HANDED)) out.add(BuiltInRegistries.ITEM.getKey(i) + (w.twoHanded() ? " two" : " one")); }
        who.discard(); return out;
    }

    // ---- magic ----

    static void magic(Script t) {
        for (var c : MAGIC) for (var use : ClassRegistry.get(Bannerhost.id(c)).spells()) {
            var id = use.id().toString();
            if (use.use().equals("attack")) t.section("delivered spell").run(() -> { at = nextSite(); s = soldier(at, 0, 0, "t:red", "bannerhost:" + c, weapon(id), null); hold(s); m = dummy(at, 0, id.contains("explosion") || id.contains("nova") ? 3 : id.contains("breath") ? 4 : 8); s.controller.setActions(List.of(action(s, id))); })
                 .until(300, () -> action(s, id).released > 0 && !hits(s, m).isEmpty()).check(c + " casts " + id + " and it hits", () -> action(s, id).released > 0 && !hits(s, m).isEmpty(), () -> action(s, id).released + " casts, " + hits(s, m).size() + " hits, " + Math.round(sum(hits(s, m)) * 10) / 10.0 + " damage, " + s.getMainHandItem()).run(() -> { s.discard(); m.discard(); });
            else t.section("delivered spell").run(() -> { at = nextSite(); s = soldier(at, 0, 0, "t:red", "bannerhost:" + c, weapon(id), null); hold(s); men.clear(); for (int i = -1; i < 2; i++) { var x = soldier(at, i * 2, 3, "t:red", "bannerhost:militia", null, null); x.setNoAi(true); x.setHealth(5); men.add(x); } s.controller.setActions(List.of(action(s, id))); })
                 .until(200, () -> action(s, id).released > 0).pause(3).check(c + " casts " + id + " and it heals", () -> action(s, id).released > 0 && men.stream().filter(x -> x.getHealth() > 5).count() >= use.minWounded(), () -> men.stream().map(x -> x.getHealth()).toList()).run(() -> { s.discard(); men.forEach(Entity::discard); });
        }

        t.section("power").run(() -> { at = nextSite(); s = soldier(at, 0, 0, "t:red", "bannerhost:ranger", "archers:composite_longbow", null); u = soldier(at, 2, 0, "t:red", "bannerhost:battlemage", null, null); }).pause(3)
         .note(() -> { var b = new StringBuilder(); for (var id : List.of("archers:rain_of_arrows", "wizards:fireball", "wizards:frostbolt", "paladins:judgement")) { var h = net.spell_engine.api.spell.registry.SpellRegistry.from(level).getHolder(ResourceLocation.parse(id)).orElseThrow().value().school; b.append(id).append(" gap ").append(MeleeAction.gap(s, u)).append(" range ").append(net.spell_engine.internals.SpellParameters.getRange(s, net.spell_engine.api.spell.registry.SpellRegistry.from(level).getHolder(ResourceLocation.parse(id)).orElseThrow())).append(' ').append(h.id).append(" ranger ").append(net.spell_power.api.SpellPower.getSpellPower(h, s).baseValue()).append(" mage ").append(net.spell_power.api.SpellPower.getSpellPower(h, u).baseValue()).append("; "); }
              for (var a : BuiltInRegistries.ATTRIBUTE.holders().toList()) if (a.key().location().getNamespace().contains("ranged")) b.append(a.key().location()).append(s.getAttribute(a) == null ? " absent " : " " + s.getAttributeValue(a) + " "); b.append(Wielding.modifiers(s.getMainHandItem(), EquipmentSlot.MAINHAND)); return b.toString(); }).run(() -> { s.discard(); u.discard(); });

        t.section("battlemage").run(() -> { at = nextSite(); s = soldier(at, 0, 0, "t:red", "bannerhost:battlemage", "wizards:staff_fire", null); m = PhaseOneTests.big(0, 22); hold(m); near = 99; });
        for (int i = 0; i < 40; i++) t.pause(10).run(() -> near = Math.min(near, s.distanceTo(m)));
        t.check("with a fire staff he casts fire and nothing else", () -> casts(s, "fire") >= 3 && casts(s, "frost") + casts(s, "arcane") == 0, () -> casts(s, "fire") + " fire, " + casts(s, "frost") + " frost, " + casts(s, "arcane") + " arcane")
         .check("from a distance", () -> near > 9, () -> Math.round(near) + " blocks")
         .run(() -> s.setItemSlot(EquipmentSlot.MAINHAND, item("wizards:staff_frost"))).pause(30).run(() -> { before = casts(s, "fire"); }).pause(200).check("with a frost staff frost", () -> casts(s, "frost") >= 2 && casts(s, "fire") <= before + 1, () -> casts(s, "frost") + " frost, fire " + before + " to " + casts(s, "fire"))
         .run(() -> { s.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY); s.pack.removeAllItems(); }).pause(80).run(() -> { before = casts(s, ""); }).pause(100).check("without a staff nothing", () -> casts(s, "") == before, () -> casts(s, "") - before).run(() -> { s.discard(); m.discard(); });

        t.section("paladin").run(() -> { at = nextSite(); s = soldier(at, 0, 0, "t:red", "bannerhost:paladin", "paladins:iron_mace", "paladins:iron_kite_shield"); for (var x : List.of("head", "chest", "legs", "feet")) s.receive(item("paladins:paladin_armor_" + x)); s.equipFromPack(); m = PhaseOneTests.big(0, 14); hold(m); u = soldier(at, 2, 4, "t:red", "bannerhost:militia", null, null); u.setNoAi(true); })
         .until(300, () -> hits(s, m).stream().filter(h -> !h.type().contains("spell")).count() >= 3 && casts(s, "judgement") > 0).check("he closes in, strikes with his mace and calls judgement", () -> s.distanceTo(m) < 5 && casts(s, "judgement") > 0, () -> s.distanceTo(m) + " blocks, " + casts(s, "judgement") + " judgements, " + hits(s, m).stream().map(h -> h.type()).distinct().toList())
         .run(() -> { u.setPos(s.getX() + 2, s.getY(), s.getZ() - 2); u.setHealth(4); }).until(200, () -> casts(s, "flash_heal") > 0).pause(2).check("and heals a comrade who is nearly dead", () -> u.getHealth() > 4, () -> u.getHealth()).run(() -> { s.discard(); m.discard(); u.discard(); });

        t.section("priest").run(() -> { at = nextSite(); s = soldier(at, 0, 0, "t:red", "bannerhost:priest", "paladins:holy_staff", null); s.setHealth(8); }).until(160, () -> s.getHealth() > 10).check("heals himself too", () -> s.getHealth() > 10, () -> s.getHealth())
         .run(() -> { men.clear(); for (int i = -1; i < 2; i++) { var x = soldier(at, i * 2, 3, "t:red", "bannerhost:man_at_arms", "minecraft:iron_sword", null); x.setHealth(10); men.add(x); } m = PhaseOneTests.big(0, 9); hold(m); }).pause(200)
         .check("keeps a fighting squad alive, first the group, then one by one", () -> men.stream().allMatch(x -> x.getHealth() > 12) && casts(s, "circle") > 0 && casts(s, "heal") > 0, () -> men.stream().map(x -> x.getHealth()).toList() + " circle " + casts(s, "circle") + ", heal " + casts(s, "heal"))
         .run(() -> men.forEach(Entity::discard)).until(200, () -> casts(s, "holy_shock") > 0).check("with nobody to heal he strikes", () -> casts(s, "holy_shock") > 0, () -> casts(s, "holy_shock")).run(() -> { s.discard(); m.discard(); men.forEach(Entity::discard); });

        t.section("ranger").run(() -> { at = nextSite(); s = soldier(at, 0, 0, "t:red", "bannerhost:ranger", "archers:composite_longbow", null); m = PhaseOneTests.big(0, 13); hold(m); }).pause(300).check("shoots, and lets arrows rain", () -> casts(s, "rain") > 0 && hits(s, m).stream().filter(h -> h.type().contains("arrow")).count() >= 3, () -> casts(s, "rain") + " rain, " + casts(s, "magic_arrow") + " magic arrows, hits " + hits(s, m).stream().map(h -> h.type()).distinct().toList()).run(() -> { s.discard(); m.discard(); });
    }
    static final List<Soldier> men = new ArrayList<>();

    // ---- trinkets ----

    static ItemStack strongRing() { return CuriosTests.ring(); }
    static int ringSlot(SoldierMenu m) { for (int i = 0; i < m.slots.size(); i++) if (m.slots.get(i) instanceof SoldierMenu.TrinketSlot x && x.place.equals("ring")) return i; return -1; }
    static void trinkets(Script t) {
        t.section("trinkets").run(() -> { at = nextSite(); leave(p); p = enter("Jeweller", 1); s = PhaseOneTests.mine(0, 2, Order.FREE); }).pause(5).run(() -> { SoldierMenu.open(p, s); health = s.getMaxHealth(); p.getInventory().clearContent(); p.getInventory().add(strongRing()); p.getInventory().add(new ItemStack(Items.STICK)); })
         .check("his screen has places for them", () -> p.containerMenu instanceof SoldierMenu m && m.extra >= 4 && ringSlot(m) > 0, () -> ((SoldierMenu) p.containerMenu).extra)
         .check("a stick does not fit", () -> !p.containerMenu.getSlot(ringSlot((SoldierMenu) p.containerMenu)).mayPlace(new ItemStack(Items.STICK)), () -> "")
         .run(() -> p.containerMenu.quickMoveStack(p, slotOf((SoldierMenu) p.containerMenu, Items.GOLD_NUGGET))).pause(5).check("a click puts the ring on, and it counts", () -> CompatManager.trinkets().places(s).size() == ((SoldierMenu) p.containerMenu).extra && s.getMaxHealth() == health + 6 && p.getInventory().countItem(Items.GOLD_NUGGET) == 0, () -> health + " to " + s.getMaxHealth())
         .run(() -> p.containerMenu.quickMoveStack(p, ringSlot((SoldierMenu) p.containerMenu))).pause(5).check("another takes it off", () -> s.getMaxHealth() == health && p.getInventory().countItem(Items.GOLD_NUGGET) == 1, () -> s.getMaxHealth())
         .run(() -> p.containerMenu.quickMoveStack(p, slotOf((SoldierMenu) p.containerMenu, Items.GOLD_NUGGET))).pause(5).run(() -> { p.closeContainer(); var tag = s.saveWithoutId(new CompoundTag()); u = Bannerhost.SOLDIER.get().create(level); u.load(tag); s.discard(); u.setUUID(UUID.randomUUID()); level.addFreshEntity(u); }).pause(10)
         .check("saved and loaded he still wears it", () -> u.isAlive() && u.getMaxHealth() == health + 6 && worn(u) == 1, () -> u.isAlive() + " " + u.getMaxHealth() + ", worn " + worn(u))
         .run(() -> { level.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(12)).forEach(Entity::discard); u.hurt(level.damageSources().genericKill(), 9999); }).pause(5).check("when he dies it is on the ground", () -> lying(Items.GOLD_NUGGET) == 1, () -> lying(Items.GOLD_NUGGET))
         .run(() -> { at = nextSite(); p.teleportTo(level, at.getX(), at.getY(), at.getZ(), 0, 0); s = PhaseOneTests.mine(0, 2, Order.FREE); }).pause(5).run(() -> { var l = CompatManager.trinkets().places(s); CompatManager.trinkets().set(s, l.indexOf("ring"), strongRing()); SoldierMenu.open(p, s); }).pause(6).run(() -> press(p, SoldierMenu.DISMISS)).pause(6).run(() -> press(p, SoldierMenu.DISMISS)).pause(5)
         .check("dismissed he leaves it behind", () -> !s.isAlive() && lying(Items.GOLD_NUGGET) == 1, () -> s.isAlive() + " " + lying(Items.GOLD_NUGGET)).run(() -> leave(p));
    }
    static long worn(Soldier s) { var x = CompatManager.trinkets(); int n = 0; for (int i = 0; i < x.places(s).size(); i++) if (!x.get(s, i).isEmpty()) n++; return n; }
    static int lying(Item i) { return level.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(12), e -> e.getItem().is(i)).stream().mapToInt(e -> e.getItem().getCount()).sum(); }

    // ---- money ----

    static Cost.Coins price(int n) { return new Cost.Coins(n, Map.of(ResourceLocation.parse("minecraft:gold_nugget"), 1, ResourceLocation.parse("minecraft:gold_ingot"), 9)); }
    static String coins() { var i = p.getInventory(); return Money.installed().of(p) + " in the purse, " + i.countItem(item("numismaticoverhaul:gold_coin").getItem()) + "/" + i.countItem(item("numismaticoverhaul:silver_coin").getItem()) + "/" + i.countItem(item("numismaticoverhaul:bronze_coin").getItem()) + " coins, " + i.countItem(Items.GOLD_NUGGET) + " nuggets"; }
    static boolean pay(Cost c) { var x = Purse.of(p); if (!c.take(x)) return false; x.commit(p); return true; }
    static void money(Script t) {
        t.section("money").run(() -> { at = nextSite(); leave(p); p = enter("Banker", 1); p.getInventory().clearContent(); Money.installed().set(p, 1000); })
         .check("a price is shown in both", () -> price(9).describe().getString().contains("silver") && price(9).describe().getString().contains("or"), () -> price(9).describe().getString())
         .check("paid from the purse", () -> pay(price(4)) && coins().startsWith("800 "), IntegrationTests::coins)
         .run(() -> { p.getInventory().add(new ItemStack(item("numismaticoverhaul:gold_coin").getItem(), 1)); p.getInventory().add(new ItemStack(Items.GOLD_NUGGET, 7)); })
         .check("the rest from coins, with change", () -> pay(price(20)) && coins().equals("0 in the purse, 0/98/0 coins, 7 nuggets"), IntegrationTests::coins)
         .check("then from gold", () -> { p.getInventory().clearContent(); p.getInventory().add(new ItemStack(Items.GOLD_NUGGET, 7)); return pay(price(5)) && coins().endsWith(" 2 nuggets"); }, IntegrationTests::coins)
         .check("too little is nothing", () -> !pay(price(5)) && coins().endsWith(" 2 nuggets"), IntegrationTests::coins)
         .check("a price can be in this money alone", () -> { Money.installed().set(p, 100); return !pay(new Cost.Numismatic(101)) && pay(new Cost.Numismatic(60)) && Money.installed().of(p) == 40; }, IntegrationTests::coins)
         .check("an unexpected failure gives all back", () -> { var a = Purse.of(p); var b = Purse.of(p); new Cost.Numismatic(30).take(b); b.commit(p); long low = Money.installed().of(p); a.commit(p); return low == 10 && Money.installed().of(p) == 40; }, IntegrationTests::coins)
         .run(() -> { tweak(Config.MONEY_RATE, 0); Money.installed().set(p, 5000); }).check("the setting can switch it off", () -> !price(9).describe().getString().contains("silver") && !pay(price(9)), IntegrationTests::coins).run(() -> tweak(Config.MONEY_RATE, 50))
         .run(() -> { s = PhaseOneTests.mine(0, 2, Order.FREE); s.setIntendedClass(Bannerhost.id("recruit")); s.experience = 40; }).pause(3)
         .check("a promotion and equipment can be bought with it", () -> Market.accept(p, s, Market.Kind.PROMOTE, Bannerhost.id("recruit_to_militia")) == null && Money.installed().of(p) == 4900, IntegrationTests::coins).run(() -> { s.discard(); leave(p); });
    }
}
