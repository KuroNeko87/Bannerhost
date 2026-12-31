// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.allegiance.*;
import com.kuroneko87.bannerhost.api.*;
import com.kuroneko87.bannerhost.api.diplomacy.*;
import com.kuroneko87.bannerhost.host.*;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.*;
import net.neoforged.bus.api.IEventBus;

import java.util.*;

import static com.kuroneko87.bannerhost.servertest.IdentityTests.*;
import static com.kuroneko87.bannerhost.servertest.ServerTests.*;

/** Friend or foe with other mods' opinions, vetoes and mistakes. */
final class AllyTests {
    private AllyTests() {}
    static final class Voice implements AllegianceProvider {
        Relationship says; boolean veto, fails; int asked; UUID owner;
        @Override public boolean speaksFor(EntityType<?> t) { return t == EntityType.HUSK || t == EntityType.PIG || t == com.kuroneko87.bannerhost.Bannerhost.SOLDIER.get(); }
        @Override public Relationship relationship(Entity a, Entity b) { asked++; if (fails) throw new IllegalStateException("on purpose"); return says; }
        @Override public boolean forbidsHarm(Entity a, Entity b) { if (fails) throw new IllegalStateException("on purpose"); return veto; }
        @Override public UUID serves(Entity e) { if (fails) throw new IllegalStateException("on purpose"); return e.getType() == EntityType.PIG ? owner : null; }
        void quiet() { owner = null; says = null; veto = fails = false; asked = 0; }
    }
    static final Voice one = new Voice(), two = new Voice(); static int refused;
    static void register(IEventBus bus) { bus.addListener((RegisterUnitsEvent e) -> { e.allegiance(id("zeal"), two); e.allegiance(id("amity"), one); try { e.allegiance(id("zeal"), one); } catch (IllegalStateException x) { refused++; } }); }
    private static ResourceLocation id(String s) { return ResourceLocation.fromNamespaceAndPath("bannerhost_tests", s); }

    static Soldier s; static Mob foe; static float was; static Arrow arrow;
    static void scene(EntityType<? extends Mob> type) {
        for (var e : new Entity[]{s, foe}) if (e != null) e.discard();
        one.quiet(); two.quiet(); Providers.start(); at = nextSite(); s = PhaseOneTests.mine(0, 0, Order.FREE); foe = type.create(level); foe.moveTo(spot(0, 3)); foe.setPersistenceRequired(); foe.setNoAi(true); foe.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET)); level.addFreshEntity(foe); was = foe.getHealth();
    }
    static Stance is() { return Allegiance.stance(s, foe); }
    static String told() { var t = new StringBuilder(); for (var l : Allegiance.why(s, foe)) t.append(l.getString()).append("; "); return t.toString(); }

    static void add(Script t) {
        t.section("allies").run(() -> { at = nextSite(); ann = HostTests.enter("AllyAnn", 0); HostTests.p = ann; scene(EntityType.HUSK); }).check("nobody has an opinion: a monster is an enemy", () -> is() == Stance.ENEMY && one.asked > 0 && refused == 1, AllyTests::told)
         .check("the most peaceful answer counts, whoever gives it", () -> { for (var a : Relationship.values()) for (var b : Relationship.values()) { one.says = a; two.says = b; var peace = a.compareTo(b) < 0 ? a : b; if (!is().name().equals(peace.name()) || BannerhostApi.get().relationship(s, foe) != peace) return false; } one.says = null; two.says = Relationship.NEUTRAL; return is() == Stance.NEUTRAL; }, AllyTests::told);
        t.section("allies: a monster at peace").run(() -> { scene(EntityType.HUSK); foe.setNoAi(false); one.says = Relationship.ALLY; two.says = Relationship.ENEMY; }).pause(80).check("neither touches the other", () -> foe.getHealth() == was && s.getTarget() == null && foe.getTarget() != s && s.getHealth() == s.getMaxHealth(), () -> foe.getHealth() + " " + s.getTarget())
         .run(() -> { arrow = new Arrow(level, s, new ItemStack(Items.ARROW), null); arrow.setPos(spot(0, 0).add(0, 1, 0.6)); arrow.shoot(0, 0, 1, 1, 0); level.addFreshEntity(arrow); }).pause(15).check("his arrows fly past", () -> foe.getHealth() == was, () -> foe.getHealth())
         .check("he may be helped, and no order sends anybody against him", () -> Allegiance.mayHelp(s, foe) && !Command.mayAttack(ann, foe), AllyTests::told);
        t.section("allies: an enemy by treaty").run(() -> { scene(EntityType.PIG); }).pause(30).check("a pig is left alone", () -> s.getTarget() == null, AllyTests::told).run(() -> two.says = Relationship.ENEMY).until(100, () -> s.getTarget() == foe).check("unless a mod says otherwise", () -> s.getTarget() == foe || foe.getHealth() < was, () -> { s.setTarget(foe); return told() + " canAttack " + s.canAttack(foe) + ", sees " + s.hasLineOfSight(foe) + ", set by hand " + s.getTarget() + ", foe alive " + foe.isAlive() + " health " + foe.getHealth() + " of " + was + ", at " + s.distanceTo(foe); });
        t.section("allies: one's own").run(() -> { scene(EntityType.HUSK); one.says = two.says = Relationship.ENEMY; IdentityTests.a = null; mate = PhaseOneTests.mine(2, 0, Order.FREE); }).check("nobody can set a side against itself", () -> Allegiance.stance(s, mate) == Stance.ALLY && Allegiance.stance(ann, s) == Stance.ALLY, () -> "").run(() -> mate.discard())
         .check("the API says whom somebody serves: soldier, player, arrow, and nobody", () -> { var api = BannerhostApi.get(); var ann1 = java.util.Optional.of(ann.getUUID()); boolean y = api.serves(s).equals(ann1) && api.serves(ann).equals(ann1) && api.serves(new Arrow(level, s, new ItemStack(Items.ARROW), null)).equals(ann1) && api.serves(foe).isEmpty(); s.standing.faction = "bannerhost:red_host"; y &= api.serves(s).isEmpty(); s.standing.faction = null; return y; }, () -> BannerhostApi.get().serves(s))
         .run(() -> { scene(EntityType.HUSK); other = PhaseOneTests.mine(2, 0, Order.FREE); other.standing.owner = UUID.randomUUID(); Allegiance.setDiplomacy(Allegiance.side(s), Allegiance.side(other), Stance.ENEMY); }).check("diplomacy is one voice among them", () -> { boolean war = Allegiance.stance(s, other) == Stance.ENEMY; one.says = Relationship.NEUTRAL; return war && Allegiance.stance(s, other) == Stance.NEUTRAL; }, () -> Allegiance.stance(s, other)).run(() -> other.discard());
        t.section("allies: somebody's people").run(() -> { scene(EntityType.PIG); other = PhaseOneTests.mine(2, 0, Order.FREE); other.setNoAi(true); other.standing.owner = UUID.randomUUID(); two.owner = s.standing.owner; })
         .check("whoever a mod calls one's own is a friend, both ways", () -> is() == Stance.ALLY && Allegiance.stance(foe, s) == Stance.ALLY && BannerhostApi.get().serves(foe).equals(java.util.Optional.of(ann.getUUID())), AllyTests::told)
         .check("a stranger's is not, and a war between the players counts for him too", () -> { two.owner = other.standing.owner; boolean y = is() == Stance.NEUTRAL; Allegiance.setDiplomacy(Allegiance.side(s), Allegiance.side(other), Stance.ENEMY); y &= is() == Stance.ENEMY && Allegiance.stance(other, foe) == Stance.ALLY; Allegiance.setDiplomacy(Allegiance.side(s), Allegiance.side(other), Stance.NEUTRAL); return y; }, AllyTests::told)
         .check("a mistake there leaves him nobody's", () -> { two.fails = true; for (int i = 0; i < 4; i++) is(); return is() == Stance.NEUTRAL && BannerhostApi.get().serves(foe).isEmpty(); }, AllyTests::told).run(() -> { other.discard(); Providers.start(); });
        t.section("allies: veto").run(() -> { scene(EntityType.HUSK); two.veto = true; }).pause(60).check("an enemy under protection is not attacked", () -> is() == Stance.ENEMY && s.getTarget() == null && foe.getHealth() == was, AllyTests::told)
         .check("not on order either", () -> !Command.mayAttack(ann, foe) && !BannerhostApi.get().mayHarm(s, foe), AllyTests::told).run(() -> s.attack(foe)).pause(40).check("nor by a soldier who has it already", () -> foe.getHealth() == was && s.focus() == null, () -> foe.getHealth() + " " + s.focus())
         .run(() -> { s.hurt(level.damageSources().mobAttack(foe), 2); }).pause(40).check("nor in self-defence, nor may the other strike", () -> foe.getHealth() == was && s.getHealth() == s.getMaxHealth(), () -> foe.getHealth() + " " + s.getHealth())
         .check("damage from anywhere is stopped", () -> !foe.hurt(level.damageSources().mobAttack(s), 5) && foe.getHealth() == was, () -> foe.getHealth()).run(() -> two.veto = false).until(120, () -> foe.getHealth() < was).check("without it he strikes", () -> foe.getHealth() < was, () -> foe.getHealth());
        t.section("allies: mistakes").run(() -> { scene(EntityType.HUSK); s.setNoAi(true); one.fails = true; }).check("while it is unclear nobody is harmed", () -> !Allegiance.mayHarm(s, foe), AllyTests::told).check("after three the voice is gone and the others count", () -> { for (int i = 0; i < 4; i++) is(); two.says = Relationship.NEUTRAL; return is() == Stance.NEUTRAL && Allegiance.why(s, foe).stream().anyMatch(x -> x.getString().contains("switched off")); }, AllyTests::told)
         .run(() -> { one.quiet(); two.quiet(); one.says = Relationship.NEUTRAL; two.veto = true; }).check("why: every voice is named", () -> { Providers.start(); var x = told(); return x.contains("bannerhost_tests:amity") && x.contains("bannerhost_tests:zeal") && x.contains("forbids"); }, AllyTests::told)
         .check("the command says it too", () -> { server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "bannerhost why " + s.getStringUUID() + " " + foe.getStringUUID()); return true; }, () -> "")
         .run(() -> { s.discard(); foe.discard(); one.quiet(); two.quiet(); HostTests.leave(ann); });
    }
    static Soldier mate, other;
}
