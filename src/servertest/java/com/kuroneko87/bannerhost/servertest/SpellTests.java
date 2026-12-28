// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.allegiance.Allegiance;
import com.kuroneko87.bannerhost.allegiance.Stance;
import com.kuroneko87.bannerhost.compat.spellengine.SpellCastAction;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.*;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;

import static com.kuroneko87.bannerhost.servertest.BetterCombatTests.round;
import static com.kuroneko87.bannerhost.servertest.ServerTests.*;

/** Real spells from Wizards and Paladins, cast by soldiers through Spell Engine. */
final class SpellTests {
    static SpellCastAction spell(Soldier s) { return (SpellCastAction) s.controller.actions().stream().filter(x -> x instanceof SpellCastAction).findFirst().orElseThrow(); }
    static void give(LivingEntity e, String attribute, double value) {
        var i = e.getAttribute(ForgeRegistries.ATTRIBUTES.getValue(new ResourceLocation(attribute)));
        if (i == null) throw new IllegalStateException("soldiers lack " + attribute);
        i.setBaseValue(value);
    }
    static float first, second; static int plain;

    static void attack(Script t, String type, String school, double distance, int wait, int least, String what) {
        t.section("spell " + type).run(() -> { at = nextSite(); a = soldier(at, 0, 0, "t:red", type, null, null); hold(a); give(a, "spell_power:" + school, 10); give(a, "spell_power:critical_chance", 0); m = dummy(at, 0, distance); })
         .until(wait, () -> spell(a).released > 0 && hits(a, m).size() >= least).pause(type.equals("fireballer") || type.equals("slasher") ? 25 : 2)
         .check(what, () -> spell(a).released > 0 && hits(a, m).size() >= least, () -> "cast " + spell(a).lastCastTicks + " ticks, " + spell(a).ticksFired + " channel ticks, " + hits(a, m).stream().filter(h -> !h.type().contains("onFire")).count()
                 + " hits, first " + (hits(a, m).isEmpty() ? "none" : round(hits(a, m).get(0).amount()) + " " + hits(a, m).get(0).type()) + ", total " + round(sum(hits(a, m))) + ", cooldown " + spell(a).lastCooldown + (spell(a).released > 0 ? "" : ", STUCK target " + a.getTarget() + " current " + a.controller.current() + " sight " + a.hasLineOfSight(m) + " gap " + com.kuroneko87.bannerhost.combat.MeleeAction.gap(a, m) + " alive " + a.isAlive() + " ticks " + a.tickCount + " pos " + a.position() + " enemy " + m.position()));
    }

    static void add(Script t) {
        for (int i = 0; i < Integer.getInteger("bannerhost.repeat", 0); i++) attack(t, "fireballer", "fire", 9, 160, 1, "repeat");
        attack(t, "scorcher", "fire", 6, 120, 1, "direct spell: Fire Scorch");
        attack(t, "fireballer", "fire", 9, 160, 1, "projectile spell: Fireball");
        attack(t, "exploder", "arcane", 2.5, 120, 1, "area spell: Arcane Explosion");
        attack(t, "beamer", "arcane", 8, 260, 10, "channelled beam: Arcane Beam");
        attack(t, "breather", "fire", 4, 260, 5, "channelled cone: Fire Breath");
        attack(t, "slasher", "fire", 5, 160, 1, "charged spell at full charge: Fire Slash");

        t.section("spell visuals").run(() -> { at = nextSite(); a = soldier(at, 0, 0, "t:red", "beamer", null, null); hold(a); give(a, "spell_power:arcane", 10); m = dummy(at, 0, 6); })
          .until(160, () -> spell(a).ticksFired > 2)
          .check("Spell Engine recognises the casting soldier", () -> ((Object) a) instanceof net.spell_engine.internals.casting.SpellCaster.Entity e && e.isBeaming(), () -> a.castInfo())
          .until(200, () -> a.castInfo().isEmpty()).check("and that it stopped", () -> ((Object) a) instanceof net.spell_engine.internals.casting.SpellCaster.Entity e && !e.isCastingSpell(), () -> "'" + a.castInfo() + "'");

        t.section("spell scaling").run(() -> { at = nextSite(); a = soldier(at, 0, 0, "t:red", "scorcher", null, null); hold(a); give(a, "spell_power:fire", 10); give(a, "spell_power:critical_chance", 0); m = dummy(at, 0, 6); })
          .until(160, () -> spell(a).released > 0).pause(2).run(() -> { first = hits(a, m).get(0).amount(); plain = spell(a).lastCastTicks; HITS.clear(); give(a, "spell_power:fire", 20); give(a, "spell_power:haste", 150); m.clearFire(); })
          .until(160, () -> spell(a).lastCastTicks != plain && spell(a).released > 1).pause(2).run(() -> second = (float) hits(a, m).stream().filter(h -> !h.type().contains("ire") || h.amount() > 1.5).mapToDouble(h -> h.amount()).max().orElse(0))
          .check("twice the power, twice the damage", () -> near(second / first, 2, 0.1), () -> first + " then " + second)
          .check("50% haste shortens the cast by a third", () -> near(spell(a).lastCastTicks, plain / 1.5, 1.1), () -> plain + " then " + spell(a).lastCastTicks + " ticks");

        t.section("spell cooldown").run(() -> { at = nextSite(); a = soldier(at, 0, 0, "t:red", "exploder", null, null); hold(a); give(a, "spell_power:arcane", 10); m = dummy(at, 0, 2.5); })
          .until(120, () -> spell(a).released > 0).pause(150).check("still waiting after 150 ticks", () -> spell(a).released == 1, () -> spell(a).released + " casts, cooldown " + spell(a).lastCooldown)
          .until(120, () -> spell(a).released > 1).check("casts again afterwards", () -> spell(a).released == 2, () -> spell(a).released);

        t.section("spell interruption").run(() -> { at = nextSite(); a = soldier(at, 0, 0, "t:red", "scorcher", null, null); hold(a); give(a, "spell_power:fire", 10); m = dummy(at, 0, 6); })
          .until(60, () -> a.controller.current() == spell(a)).pause(8).run(() -> { before = spell(a).released; a.hurt(level.damageSources().mobAttack(m), 6); })
          .check("a heavy hit breaks the cast", () -> spell(a).interrupted == 1 && spell(a).released == before && a.controller.current() == null, () -> spell(a).interrupted + " interrupted, " + spell(a).released + " released")
          .run(() -> { a.setHealth(a.getMaxHealth()); a.invulnerableTime = 0; }).until(80, () -> a.controller.current() == spell(a)).pause(4).run(() -> { a.invulnerableTime = 0; a.hurt(level.damageSources().mobAttack(m), 1); })
          .check("a scratch does not", () -> spell(a).interrupted == 1, () -> spell(a).interrupted)
          .run(() -> a.stun(20)).pause(2).check("a stun does", () -> spell(a).interrupted == 2, () -> spell(a).interrupted);

        t.section("spell allegiance").run(() -> { at = nextSite(); Allegiance.setDiplomacy("t:red", "t:blue", Stance.ENEMY);
              a = soldier(at, 0, 0, "t:red", "exploder", null, null); b = soldier(at, 1.5, 0, "t:red", "bannerhost:militia", null, null); c = soldier(at, 0, 2, "t:blue", "bannerhost:militia", null, null); d = soldier(at, -1.5, 0, "t:green", "bannerhost:militia", null, null);
              for (var s : List.of(a, b, c, d)) hold(s); for (var s : List.of(b, c, d)) s.setNoAi(true); give(a, "spell_power:arcane", 10); })
          .until(120, () -> spell(a).released > 0).pause(3)
          .check("area spell hits an enemy soldier whose owner is offline", () -> !hits(a, c).isEmpty(), () -> hits(a, c).size() + " hits")
          .check("spares the ally", () -> hits(a, b).isEmpty(), () -> hits(a, b).size()).check("spares the neutral", () -> hits(a, d).isEmpty(), () -> hits(a, d).size())
          .run(() -> { at = nextSite(); a = soldier(at, 0, 0, "t:red", "scorcher", null, null); b = soldier(at, 0, 3, "t:red", "bannerhost:militia", null, null); hold(a); hold(b); b.setNoAi(true); m = dummy(at, 0, 6); })
          .pause(100).check("will not cast through an ally", () -> spell(a).released == 0, () -> spell(a).released);

        t.section("healing").run(() -> { at = nextSite(); Allegiance.setDiplomacy("t:red", "t:blue", Stance.ENEMY);
              a = soldier(at, 0, 0, "t:red", "healer", null, null); b = soldier(at, 3, 3, "t:red", "bannerhost:militia", null, null); c = soldier(at, -3, 3, "t:red", "bannerhost:militia", null, null); d = soldier(at, 0, 5, "t:blue", "bannerhost:militia", null, null);
              for (var s : List.of(a, b, c, d)) { hold(s); s.setNoAi(s != a); } give(a, "spell_power:healing", 6); }).pause(2).run(() -> { b.setHealth(15); c.setHealth(6); d.setHealth(4); })
          .until(80, () -> spell(a).released > 0).pause(2)
          .check("heals the most wounded ally first", () -> c.getHealth() > 6 && b.getHealth() == 15, () -> "6 to " + c.getHealth() + ", other ally " + b.getHealth())
          .check("never the enemy", () -> d.getHealth() == 4, () -> d.getHealth())
          .run(() -> { at = nextSite(); a = soldier(at, 0, 0, "t:red", "healer", null, null); d = soldier(at, 1.5, 0, "t:red", "healer", null, null); b = soldier(at, 3, 4, "t:red", "bannerhost:militia", null, null); c = soldier(at, -3, 4, "t:red", "bannerhost:militia", null, null);
              for (var s : List.of(a, b, c, d)) hold(s); b.setNoAi(true); c.setNoAi(true); give(a, "spell_power:healing", 6); give(d, "spell_power:healing", 6); b.setHealth(5); c.setHealth(6); })
          .until(60, () -> spell(a).released > 0 && spell(d).released > 0).pause(2).check("two healers choose different patients", () -> b.getHealth() > 5 && c.getHealth() > 6, () -> b.getHealth() + " and " + c.getHealth())
          .run(() -> { at = nextSite(); a = soldier(at, 0, 0, "t:red", "circle", null, null); hold(a); give(a, "spell_power:healing", 6); b = soldier(at, 2, 0, "t:red", "bannerhost:militia", null, null); c = soldier(at, -2, 0, "t:red", "bannerhost:militia", null, null); b.setNoAi(true); c.setNoAi(true); b.setHealth(5); c.setHealth(5); })
          .pause(60).check("the group heal waits for three wounded", () -> spell(a).released == 0, () -> spell(a).released)
          .run(() -> a.setHealth(5)).until(60, () -> spell(a).released > 0).pause(2).check("then heals all of them", () -> a.getHealth() > 5 && b.getHealth() > 5 && c.getHealth() > 5, () -> a.getHealth() + ", " + b.getHealth() + ", " + c.getHealth());

        t.section("spell cost").run(() -> { at = nextSite(); a = soldier(at, 0, 0, "t:red", "paid_soldier", null, null); hold(a); m = dummy(at, 0, 6); })
          .pause(60).check("no shards, no spell", () -> spell(a).released == 0 && spell(a).refusedForCost > 0, () -> spell(a).released)
          .run(() -> a.pack.addItem(new ItemStack(Items.AMETHYST_SHARD, 2))).pause(150).check("two shards buy two casts", () -> spell(a).released == 2 && a.pack.isEmpty(), () -> spell(a).released + " casts, " + a.pack.countItem(Items.AMETHYST_SHARD) + " left")
          .run(() -> { at = nextSite(); var supply = new SimpleContainer(9); supply.addItem(new ItemStack(Items.AMETHYST_SHARD, 3)); a = soldier(at, 0, 0, "t:red", "paid_squad", null, null); b = soldier(at, 2, 0, "t:red", "paid_squad", null, null); a.squadSupply = b.squadSupply = supply; hold(a); hold(b); m = dummy(at, 1, 6); })
          .pause(160).check("a squad shares its supply without overspending", () -> spell(a).released + spell(b).released == 3 && ((SimpleContainer) a.squadSupply).isEmpty(), () -> spell(a).released + " + " + spell(b).released + " casts from 3 shards");

        t.section("spell sync").run(() -> { at = nextSite(); player = join("Watcher", at.offset(4, 0, 4)); announce(player, "spell_engine:main"); a = soldier(at, 0, 0, "t:red", "fireballer", null, null); hold(a); give(a, "spell_power:fire", 10); m = dummy(at, 0, 9); })
          .pause(20).run(() -> sent()).until(160, () -> spell(a).released > 0).pause(15).run(() -> seen = sent())
          .check("a watching client receives the projectile", () -> seen.stream().anyMatch(p -> p instanceof ClientboundAddEntityPacket e && BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getNamespace().equals("spell_engine")
                  || p instanceof ClientboundCustomPayloadPacket c && c.getIdentifier().toString().equals("fml:play")), () -> seen.stream().map(p -> p.getClass().getSimpleName()).distinct().toList())
          .run(() -> { at = nextSite(); player.teleportTo(level, at.getX() + 4, at.getY(), at.getZ() + 4, 0, 0); level.getChunkSource().move(player); a = soldier(at, 0, 0, "t:red", "exploder", null, null); hold(a); give(a, "spell_power:arcane", 10); m = dummy(at, 0, 2.5); })
          .pause(20).run(() -> sent()).note(() -> "client has the channel: " + net.spell_engine.forge.network.ForgeNetwork.canSendToPlayer(player) + ", trackers " + net.spell_engine.Platform.tracking(a).size())
          .until(160, () -> spell(a).released > 0).pause(5).run(() -> seen = sent())
          .note(() -> "packets " + seen.stream().map(p -> p.getClass().getSimpleName()).distinct().toList())
          .check("and the release and impact effects", () -> seen.stream().anyMatch(p -> p instanceof ClientboundCustomPayloadPacket c && c.getIdentifier().getNamespace().equals("spell_engine")), () -> seen.stream().filter(p -> p instanceof ClientboundCustomPayloadPacket).map(p -> ((ClientboundCustomPayloadPacket) p).getIdentifier().toString()).distinct().toList())
          .run(() -> server.getPlayerList().remove(player));
    }
    static List<Object> seen = List.of();
}
