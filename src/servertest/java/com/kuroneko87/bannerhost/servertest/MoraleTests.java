// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.Config;
import com.kuroneko87.bannerhost.economy.Market;
import com.kuroneko87.bannerhost.host.Command;
import com.kuroneko87.bannerhost.host.Order;
import com.kuroneko87.bannerhost.military.*;
import com.kuroneko87.bannerhost.soldier.Morale;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;

import java.util.*;

import static com.kuroneko87.bannerhost.servertest.HostTests.*;
import static com.kuroneko87.bannerhost.servertest.PhaseOneTests.*;
import static com.kuroneko87.bannerhost.servertest.ServerTests.*;
import static com.kuroneko87.bannerhost.servertest.SquadTests.*;

/** The class tree, ranks, what single classes can do, and morale. */
final class MoraleTests {
    static final List<LivingEntity> foes = new ArrayList<>(); static Soldier s; static int seen; static float first0; static boolean flew;
    static ResourceLocation id(String n) { return Bannerhost.id(n); }
    static Soldier man(String type, String main, String off, double dx, double dz) { var x = mine(dx, dz, Order.FREE); x.setIntendedClass(id(type)); x.setItemSlot(EquipmentSlot.MAINHAND, item(main)); x.setItemSlot(EquipmentSlot.OFFHAND, off == null ? ItemStack.EMPTY : item(off)); x.setHealth(x.getMaxHealth()); return x; }
    static LivingEntity small(double dx, double dz) { var o = dummy(at, dx, dz); o.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20); o.setHealth(20); return o; }
    static void scare(int n, double z) { foes.clear(); for (int i = 0; i < n; i++) foes.add(dummy(at, i % 8 - 4, z + i / 8)); }
    static void slay(int n) { for (int i = 0; i < n; i++) { var e = dummy(at, i - 4, 4); e.setHealth(1); e.hurt(level.damageSources().mobAttack(s), 5); } }
    static double z(Entity e) { return e.getZ() - at.getZ(); }

    static void add(Script t) {
        t.section("class tree").run(() -> { at = nextSite(); leave(p); p = enter("Drillmaster", 0); go(level, at); p.getInventory().add(new ItemStack(Items.GOLD_INGOT, 64)); })
         .check("a path leads from the recruit to every class", () -> { var reached = new HashSet<>(Set.of(id("recruit"))); for (int i = 0; i < 9; i++) for (var x : JsonRegistry.PROMOTIONS.values().values()) if (reached.contains(x.from())) reached.add(x.to());
              return reached.containsAll(List.of("militia", "hunter", "man_at_arms", "spearman", "archer", "crossbowman", "knight", "sellsword", "pikeman", "halberdier", "longbowman", "arbalestier").stream().map(MoraleTests::id).toList()); }, () -> JsonRegistry.PROMOTIONS.values().size() + " promotions")
         .run(() -> { s = man("recruit", "minecraft:iron_sword", null, 2, 2); s.service = 250; s.experience = 40; })
         .check("a promotion spends experience, not service", () -> Market.accept(p, s, Market.Kind.PROMOTE, id("recruit_to_militia")) == null && s.experience == 0 && s.service == 250 && s.intendedClass().equals(id("militia")), () -> s.experience + " and " + s.service)
         .run(() -> { s.gainExperience(49); seen = Rank.idFor(s.service) == null ? 0 : 1; s.gainExperience(1); })
         .check("the rank comes with service alone", () -> seen == 0 && id("veteran").equals(Rank.idFor(s.service)) && s.experience == 50, () -> s.service + " " + Rank.idFor(s.service))
         .check("and stands before the class", () -> Rank.title(id("longbowman"), 300).toString().contains("rank.bannerhost.veteran") && Rank.title(id("longbowman"), 900).toString().contains("rank.bannerhost.elite") && !Rank.title(id("longbowman"), 299).toString().contains("rank."), () -> Rank.title(id("longbowman"), 900).getString())
         .run(() -> { var tag = new CompoundTag(); s.service = 777; s.saveWithoutId(tag); var x = Bannerhost.SOLDIER.get().create(level); x.load(tag); seen = x.service; })
         .check("service survives saving", () -> seen == 777, () -> seen)
         .run(() -> { s.setIntendedClass(id("knight")); s.experience = 30; var tag = new CompoundTag(); s.saveWithoutId(tag); tag.remove("Service"); tag.remove("Morale"); tag.putInt("DataVersion", 1); a = Bannerhost.SOLDIER.get().create(level); a.load(tag); })
         .check("a soldier from an older world keeps all and is credited what he must have learned", () -> a.soldierId.equals(s.soldierId) && a.intendedClass().equals(id("knight")) && a.experience == 30 && a.service == 230 && a.getMainHandItem().is(Items.IRON_SWORD), () -> a.intendedClass() + " " + a.experience + " " + a.service)
         .run(() -> { s.setIntendedClass(id("recruit")); s.experience = 250; })
         .check("a promotion takes its price and leaves the rest", () -> Market.accept(p, s, Market.Kind.PROMOTE, id("recruit_to_militia")) == null && s.experience == 210, () -> s.experience)
         .run(() -> { var items = net.minecraft.core.registries.BuiltInRegistries.ITEM; var all = new HashMap<net.minecraft.tags.TagKey<Item>, List<net.minecraft.core.Holder<Item>>>(); items.getTags().forEach(x -> all.put(x.getFirst(), x.getSecond().stream().toList()));
              var less = new HashMap<>(all); less.remove(net.minecraft.tags.ItemTags.SWORDS); items.bindTags(less);
              var k = ClassRegistry.get(id("man_at_arms")); var m = EquipmentSlot.MAINHAND; flew = !item("minecraft:iron_sword").is(net.minecraft.tags.ItemTags.SWORDS) && k.allows(m, item("minecraft:iron_sword")) && !k.allows(m, item("bannerhost:iron_pike")) && !k.allows(m, item("minecraft:stick"));
              items.bindTags(all); })
         .check("a sword is a sword even when another mod breaks the tag", () -> flew && item("minecraft:iron_sword").is(net.minecraft.tags.ItemTags.SWORDS), () -> flew)
         .run(() -> { at = nextSite(); a = man("man_at_arms", "minecraft:air", null, 0, 0); a.pack.setItem(4, item("minecraft:iron_sword")); }).pause(45)
         .check("in peace he keeps his hands free", () -> a.getMainHandItem().isEmpty(), () -> a.getMainHandItem()).run(() -> foe = big(0, 6)).until(80, () -> a.getMainHandItem().is(Items.IRON_SWORD))
         .check("with an enemy near he draws the sword from his pack", () -> a.getMainHandItem().is(Items.IRON_SWORD) && a.pack.countItem(Items.IRON_SWORD) == 0, () -> a.getMainHandItem()).run(() -> foe.discard())
         .check("pikemen carry no halberds, halberdiers nothing else", () -> { var k = ClassRegistry.get(id("pikeman")); var h = ClassRegistry.get(id("halberdier")); var m = EquipmentSlot.MAINHAND; return k.allows(m, item("bannerhost:iron_pike")) && !k.allows(m, item("bannerhost:iron_halberd")) && h.allows(m, item("bannerhost:iron_halberd")) && !h.allows(m, item("bannerhost:iron_pike")); }, () -> "")
         .check("boards offer recruits first, veterans only the hall", () -> { int green = 0, all = 0; for (var n : List.of("common", "spearmen", "swordsmen", "archers")) for (var e : JsonRegistry.POOLS.values().get(id(n)).open()) { var r = JsonRegistry.RECRUITMENTS.values().get(e.recruitment()); all += e.weight(); if (r.type().equals(id("recruit"))) green += e.weight(); if (r.service() > 0) return false; }
              return green * 10 >= all * 9 && JsonRegistry.POOLS.values().get(id("muster_hall")).open().stream().anyMatch(e -> JsonRegistry.RECRUITMENTS.values().get(e.recruitment()).service() >= 300); }, () -> "")
         .run(() -> { at = nextSite(); p.teleportTo(level, at.getX() + 0.5, at.getY(), at.getZ() + 3.5, 180, 0); board = board(p, at, null); who = want(board, "veteran_archer"); refused = Market.recruit(p, board, who); })
         .check("a hired veteran is one", () -> refused == null && army(p).stream().anyMatch(x -> x.service == 300 && x.intendedClass().equals(id("archer")) && x.getMainHandItem().is(Items.BOW)), () -> refused);

        // One dummy stands at the point, the next is pushed towards it.
        t.section("pike and halberd").run(() -> { at = nextSite(); go(level, at.offset(-8, 0, 0)); s = man("pikeman", "bannerhost:iron_pike", null, 0, 0); hold(s); foe = big(0, 3); HITS.clear(); }).until(200, () -> !hits(s, foe).isEmpty())
         .run(() -> { first0 = hits(s, foe).get(0).amount(); foe.discard(); foe = big(0, 14); HITS.clear(); });
        for (int i = 0; i < 90; i++) t.run(() -> { if (hits(s, foe).isEmpty() && foe.getZ() > s.getZ() + 1.5) { foe.setOldPosAndRot(); foe.setPos(foe.getX(), foe.getY(), foe.getZ() - 0.16); } }).pause(1);
        t.check("whoever runs into a pike takes half as much again and is slowed", () -> melee(s).braced > 0 && !hits(s, foe).isEmpty() && near(hits(s, foe).get(0).amount(), first0 * 1.5, 0.05) && foe.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), () -> first0 + " standing, " + hits(s, foe).stream().map(Hit::amount).toList() + ", at " + s.distanceTo(foe))
         .run(() -> { at = nextSite(); go(level, at.offset(-8, 0, 0)); s = man("halberdier", "bannerhost:iron_halberd", null, 0, 0); hold(s); foe = big(0, 2); x = big(1.2, 2); s.attack(foe); HITS.clear(); }).until(600, () -> melee(s).heavyBlows >= 2).pause(2)
         .check("every third blow of a halberd is heavy and strikes all in front", () -> hits(s, x).size() >= 2 && melee(s).swings / 3 == melee(s).heavyBlows, () -> melee(s).swings + " swings, " + melee(s).heavyBlows + " heavy, neighbour hit " + hits(s, x).size() + " times, " + hits(s, foe).stream().map(Hit::amount).toList())
         .run(() -> { foe.discard(); x.discard(); a = soldier(at, 0, 2, "t:blue", "bannerhost:man_at_arms", "minecraft:iron_sword", "minecraft:shield"); a.setNoAi(true); a.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500); a.setHealth(500); a.setYRot(180); a.setYHeadRot(180); s.attack(a); seen = melee(s).heavyBlows; });
        for (int i = 0; i < 300; i++) t.run(() -> { if (melee(s).heavyBlows == seen && !a.isUsingItem()) a.startUsingItem(InteractionHand.OFF_HAND); }).until(1, () -> melee(s).heavyBlows > seen);
        t.check("and beats a shield down", () -> melee(s).heavyBlows > seen && !a.isBlocking(), () -> a.isBlocking() + " " + melee(s).heavyBlows);

        t.section("sellsword").run(() -> { at = nextSite(); go(level, at.offset(-8, 0, 0)); s = man("sellsword", "minecraft:iron_sword", null, 0, 0); foe = big(0, 2); foe.getAttribute(Attributes.ARMOR).setBaseValue(20); hold(s); HITS.clear(); }).until(100, () -> hits(s, foe).size() >= 2)
         .check("two points of his blow ignore armour", () -> hits(s, foe).stream().anyMatch(h -> near(h.amount(), 2, 0.01)) && hits(s, foe).stream().anyMatch(h -> h.amount() < 1.9), () -> hits(s, foe).stream().map(Hit::amount).toList())
         .run(() -> { foe.discard(); foe = big(0, 2); HITS.clear(); }).until(100, () -> hits(s, foe).size() >= 2).check("without armour the whole is as strong as any sword", () -> near(hits(s, foe).get(0).amount() + hits(s, foe).get(1).amount(), 6, 0.01), () -> hits(s, foe).stream().map(Hit::amount).toList())
         .run(() -> { foe.discard(); s.discard(); s = man("sellsword", "minecraft:iron_sword", null, 6, 0); foe = big(6, 5); });
        for (int i = 0; i < 40; i++) t.pause(8).run(() -> { if (melee(s).leaps == 0) s.setPos(at.getX() + 6.5, at.getY(), at.getZ() + 0.5); });
        t.check("he leaps at an enemy", () -> melee(s).leaps > 0, () -> melee(s).leaps).check("and lands beside him", () -> s.distanceTo(foe) < 4, () -> s.distanceTo(foe))
         .run(() -> { b = man("man_at_arms", "minecraft:iron_sword", null, -6, 0); foe.discard(); foe = big(-6, 5); }).pause(60).check("others do not", () -> melee(b).leaps == 0, () -> melee(b).leaps);

        t.section("morale").run(() -> { at = nextSite(); go(level, at.offset(60, 0, 0)); s = man("militia", "minecraft:iron_sword", null, 0, 0); hold(s); }).pause(45)
         .check("alone and at peace he is steady", () -> s.morale.mood() == Morale.Mood.STEADY && s.morale.value() == 0, () -> s.morale.value())
         .run(() -> { for (int i = 0; i < 6; i++) hold(man("militia", "minecraft:iron_sword", null, i - 3, -3)); go(level, at.offset(0, 0, -6)); }).pause(45).check("comrades and his leader give him courage", () -> s.morale.value() == 28, () -> s.morale.value())
         .run(() -> s.morale.change(40)).pause(25).check("an eager soldier strikes harder and learns more, only a little", () -> s.morale.mood() == Morale.Mood.EAGER && near(s.getAttributeValue(Attributes.ATTACK_DAMAGE), 7, 0.01) && s.morale.learning() == 1, () -> s.morale.value() + ", " + s.getAttributeValue(Attributes.ATTACK_DAMAGE))
         .run(() -> { at = nextSite(); go(level, at.offset(60, 0, 0)); s = man("militia", "minecraft:iron_sword", null, 0, 0); a = man("militia", "minecraft:iron_sword", null, 40, 0); a.service = 900; hold(s); hold(a); for (int i = 0; i < 2; i++) { small(i * 2 - 1, 8); small(39 + i * 2, 8); } }).pause(45)
         .check("enemies frighten everybody", () -> s.morale.value() <= -10 && s.morale.value() >= -13 && a.morale.value() <= -10 && a.morale.value() >= -13, () -> s.morale.value() + " and " + a.morale.value());

        t.section("an elite soldier against all odds").run(() -> { at = nextSite(); go(level, at.offset(0, 0, -4)); s = man("man_at_arms", "minecraft:iron_sword", null, 0, 0); s.service = 2074; s.guardHere(); for (int i = 0; i < 20; i++) s.morale.change(10); seen = Math.round(s.morale.carried()); s.morale.change(-46); scare(5, 7); }).pause(45)
         .check("a winning streak lifts him only so far", () -> seen == 45, () -> seen).check("unhurt and with his leader near he stands", () -> !s.morale.fleeing(), () -> s.morale.value())
         .run(() -> s.setHealth(s.getMaxHealth() * 0.4F)).until(60, () -> s.morale.fleeing()).check("badly outnumbered and wounded even he runs", () -> s.morale.fleeing(), () -> s.morale.value()).run(() -> foes.forEach(Entity::discard))
         .run(() -> { at = nextSite(); go(level, at.offset(0, 0, -4)); s = man("man_at_arms", "minecraft:iron_sword", null, 0, 0); s.service = 2074; s.guardHere(); for (int i = 0; i < 20; i++) s.morale.change(10); scare(5, 7); s.setHealth(s.getMaxHealth() * 0.2F); }).until(60, () -> s.morale.fleeing()).check("near death also after a winning streak", () -> s.morale.fleeing(), () -> s.morale.value()).run(() -> foes.forEach(Entity::discard))
         .run(() -> { s = man("recruit", "minecraft:iron_sword", null, 9, 0); s.service = 0; foe = small(9, 4); foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000); foe.setHealth(1000); for (int i = 0; i < 100; i++) s.learnFrom(foe, 5); seen = s.service; x = small(9, 5); for (int i = 0; i < 100; i++) s.learnFrom(x, 5); })
         .check("one enemy teaches only so much, a big one more", () -> seen == 80 && s.service - seen >= 20 && s.service - seen <= 30, () -> seen + " and " + (s.service - seen)).run(() -> { foe.discard(); x.discard(); s.discard(); });

        t.section("slimes").run(() -> { at = nextSite(); go(level, at.offset(60, 0, 0)); s = man("recruit", "minecraft:iron_sword", null, 0, 0); s.setNoAi(true); seen = 0;
              for (int size : new int[]{4, 2, 2, 2, 1, 1, 1, 1, 1, 1, 1, 1, 1}) { var e = EntityType.SLIME.create(level); e.setSize(size, true); e.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 3.5); for (int i = 0; i < 5; i++) s.learnFrom(e, 5); com.kuroneko87.bannerhost.host.Battles.died(e, s); } })
         .check("a slime with all its pieces teaches little more than one enemy", () -> s.service >= 20 && s.service <= 40, () -> s.service).check("and is no heroic deed", () -> s.morale.carried() > 0 && s.morale.carried() <= 20, () -> s.morale.carried());

        t.section("breaking").run(() -> { at = nextSite(); host().rally(p.getUUID(), null); go(level, at.offset(0, 0, -30)); s = man("militia", "minecraft:iron_sword", null, 0, 0); s.guardHere(); scare(5, 7); s.morale.change(-30); s.setHealth(8); }).until(100, () -> s.morale.fleeing())
         .check("a wounded man alone against many breaks and runs", () -> s.morale.fleeing() && s.getTarget() == null, () -> s.morale.value()).pause(60)
         .check("away from the enemy", () -> foes.stream().allMatch(e -> e.distanceTo(s) > 11), () -> s.blockPosition().subtract(at).toShortString())
         .until(600, () -> !s.morale.fleeing()).check("when he is safe he comes to himself", () -> !s.morale.fleeing(), () -> s.morale.value() + " " + s.blockPosition().subtract(at).toShortString())
         .run(() -> foes.forEach(Entity::discard)).until(400, () -> s.distanceToSqr(at.getCenter()) < 9).check("and returns to his post", () -> s.distanceToSqr(at.getCenter()) < 9, () -> s.blockPosition().subtract(at).toShortString())

         .run(() -> { at = nextSite(); goal = at.offset(-20, 0, -4); host().rally(p.getUUID(), Order.guard(level.dimension().location().toString(), goal)); go(level, at.offset(-6, 0, -6)); s = man("militia", "minecraft:iron_sword", null, 0, 0); scare(5, 7); s.morale.change(-50); s.setHealth(9); }).until(100, () -> s.morale.fleeing()).until(120, () -> s.distanceToSqr(goal.getCenter()) < 80)
         .check("he runs to the rally point if there is one", () -> s.morale.fleeing() && s.distanceToSqr(goal.getCenter()) < 80, () -> s.blockPosition().subtract(at).toShortString())
         .run(() -> { Command.selectNone(p); go(level, s.blockPosition().offset(3, 0, 0)); flew = s.morale.fleeing(); s.setHealth(20); }).pause(21).check("the horn rallies him, however many there are", () -> flew && Command.regroup(p) == 1 && !s.morale.fleeing(), () -> flew + " " + s.morale.value())
         .run(() -> { s.setHealth(9); s.morale.change(-100); foes.forEach(e -> e.setPos(s.getX() + foes.indexOf(e) - 2, s.getY(), s.getZ() + 8)); }).pause(200).run(() -> { s.setHealth(9); s.morale.change(-100); foes.forEach(e -> e.setPos(s.getX() + foes.indexOf(e) - 2, s.getY(), s.getZ() + 8)); }).until(60, () -> s.morale.fleeing()).check("called again too soon, it does not help", () -> s.morale.fleeing() && Command.regroup(p) == 1 && s.morale.fleeing(), () -> s.morale.value())
         .run(() -> { ServerTests.tweak(Config.ROUT, false); s.discard(); s = man("militia", "minecraft:iron_sword", null, 0, 0); foes.forEach(e -> e.setPos(at.getX() + foes.indexOf(e) - 2, at.getY(), at.getZ() + 7)); hold(s); s.morale.change(-90); }).pause(45).check("with soldiers_flee off he stays", () -> !s.morale.fleeing() && s.morale.mood() == Morale.Mood.SHAKEN, () -> s.morale.value())
         .run(() -> { ServerTests.tweak(Config.ROUT, true); ServerTests.tweak(Config.MORALE, false); }).pause(3).check("with morale off nothing changes him", () -> s.morale.mood() == Morale.Mood.STEADY && near(s.getAttributeValue(Attributes.ATTACK_DAMAGE), 6, 0.01) && !s.morale.fleeing(), () -> s.morale.mood())
         .run(() -> { ServerTests.tweak(Config.MORALE, true); foes.forEach(Entity::discard); host().rally(p.getUUID(), null); })

         .run(() -> { at = nextSite(); go(level, at.offset(0, 0, -30)); s = man("militia", "minecraft:iron_sword", null, 0, 0); for (var o : BlockPos.betweenClosed(at.offset(-2, 0, -2), at.offset(2, 2, 2))) if (Math.abs(o.getX() - at.getX()) == 2 || Math.abs(o.getZ() - at.getZ()) == 2) level.setBlock(o, Blocks.STONE.defaultBlockState(), 2);
              scare(4, 5); foe = big(1, 1); s.morale.change(-100); s.setHealth(9); flew = false; });
        for (int i = 0; i < 160; i++) t.run(() -> { if (s.morale.fleeing() && !s.morale.atBay()) s.hurt(level.damageSources().mobAttack(foe), 0.01F); flew |= s.morale.fleeing() && s.morale.atBay() && s.getTarget() != null; }).pause(1);
        t.check("driven into a corner he fights", () -> flew, () -> s.morale.fleeing() + " " + s.getTarget());

        t.section("deaths and food").run(() -> { at = nextSite(); go(level, at.offset(60, 0, 0)); s = man("militia", "minecraft:iron_sword", null, 0, 0); a = man("militia", "minecraft:iron_sword", null, 3, 0); b = man("militia", "minecraft:iron_sword", null, -3, 0); for (var x : List.of(s, a, b)) x.setNoAi(true); }).pause(3)
         .run(() -> { foe = dummy(at, 0, 4); foe.setHealth(1); foe.hurt(level.damageSources().mobAttack(s), 5); }).check("a kill lifts the killer, and those who see it a little", () -> !foe.isAlive() && s.morale.carried() == 10 && a.morale.carried() == 3, () -> s.morale.carried() + " and " + a.morale.carried())
         .run(() -> { a.service = 300; b.kill(); }).check("the death of a comrade weighs less on a veteran", () -> near(s.morale.carried(), 2, 0.01) && near(a.morale.carried(), -3, 0.01), () -> s.morale.carried() + " and " + a.morale.carried())
         .run(() -> { go(level, at.offset(1, 0, 0)); p.getInventory().clearContent(); p.setItemInHand(InteractionHand.MAIN_HAND, item("minecraft:bread")); p.setShiftKeyDown(true); s.setHealth(10); s.morale.change(-20); first0 = s.morale.carried(); p.interactOn(s, InteractionHand.MAIN_HAND); })
         .check("a meal heals him and cheers him up", () -> s.getHealth() == 15 && near(s.morale.carried(), first0 + 15, 0.01) && p.getMainHandItem().isEmpty(), () -> s.getHealth() + ", " + first0 + " to " + s.morale.carried())
         .run(() -> { p.setItemInHand(InteractionHand.MAIN_HAND, item("minecraft:rotten_flesh")); first0 = s.morale.carried(); p.interactOn(s, InteractionHand.MAIN_HAND); }).check("rotten flesh does not", () -> near(s.morale.carried(), first0 - 30, 0.01), () -> first0 + " to " + s.morale.carried())
         .run(() -> { var tag = new CompoundTag(); s.saveWithoutId(tag); var x = Bannerhost.SOLDIER.get().create(level); x.load(tag); first0 = x.morale.carried(); p.setShiftKeyDown(false); p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); }).check("what he carries survives saving", () -> near(first0, s.morale.carried(), 0.01), () -> first0);

        t.section("victory").run(() -> { at = nextSite(); leave(p); p = enter("Victor", 0); go(level, at.offset(0, 0, -5)); s = man("knight", "minecraft:iron_sword", null, 0, 0); s.setNoAi(true); }).pause(5).run(() -> { sent(); slay(8); }).pause(140).run(() -> heard = sent())
         .check("a won fight has its call, once", () -> calls().equals(List.of("bannerhost:horn.victory")), SquadTests::calls)
         .run(() -> { slay(3); sent(); }).pause(140).run(() -> heard = sent()).check("a skirmish has none", () -> calls().isEmpty(), SquadTests::calls)
         .run(() -> leave(p));
    }
}
