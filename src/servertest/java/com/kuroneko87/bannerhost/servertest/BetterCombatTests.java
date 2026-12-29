// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.combat.*;
import com.kuroneko87.bannerhost.net.Net;
import net.bettercombat.client.collision.*;
import net.bettercombat.api.WeaponAttributes;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

import java.util.*;

import static com.kuroneko87.bannerhost.servertest.ServerTests.*;

/** Compares our server-side swing with Better Combat's own classes and definitions. */
final class BetterCombatTests {
    static LivingEntity[] row = new LivingEntity[5];

    static void add(Script t) {
        t.section("bc geometry").run(() -> {
            var r = new Random(87);
            int same = 0, touching = 0, n = 40000;
            for (int i = 0; i < n; i++) {
                var shape = WeaponProfile.Shape.values()[r.nextInt(3)];
                double range = 2 + r.nextDouble() * 4, angle = List.of(0.0, 60.0, 120.0, 180.0, 360.0).get(r.nextInt(5));
                float xr = r.nextFloat() * 120 - 60, yr = r.nextFloat() * 360 - 180;
                Vec3 eye = new Vec3(r.nextDouble(), 65.6, r.nextDouble());
                double x = eye.x + (r.nextDouble() - .5) * 2.6 * range, y = 64 + r.nextDouble() * 2 - 1, z = eye.z + (r.nextDouble() - .5) * 2.6 * range;
                var box = new AABB(x - .3, y, z - .3, x + .3, y + 1.8, z + .3);
                boolean spin = angle > 180;
                var size = WeaponHitBoxes.createHitbox(WeaponAttributes.HitBoxShape.valueOf(shape.name()), range, spin);
                var obb = new OrientedBoundingBox(eye, size, xr, yr);
                if (!spin) obb = obb.offsetAlongAxisZ(size.z / 2);
                obb.updateVertex();
                var dist = CollisionHelper.distanceVector(eye, box);
                boolean theirs = (obb.intersects(box) || obb.contains(box.getCenter())) && dist.length() <= range
                        && (angle == 0 || CollisionHelper.angleBetween(box.getCenter().subtract(eye), obb.axisZ) <= angle / 2 || CollisionHelper.angleBetween(dist, obb.axisZ) <= angle / 2);
                boolean ours = SwingGeometry.touches(eye, xr, yr, shape, range, angle, box);
                if (theirs) touching++;
                if (ours == theirs) same++;
            }
            t.report(same >= n * 0.999, "same verdict as Better Combat's own hit test", same + " of " + n + ", " + touching + " touching");
        });

        t.section("bc weapons");
        for (var w : Map.of("iron_spear", List.of("spear", 4.0), "iron_pike", List.of("spear", 5.0), "iron_halberd", List.of("halberd", 3.75)).entrySet())
            t.run(() -> { at = nextSite(); a = soldier(at, 0, 0, "t:red", "bannerhost:militia", "bannerhost:" + w.getKey(), null); hold(a); }).pause(2)
             .check("Better Combat knows the " + w.getKey(), () -> { var p = WeaponProfiles.of(a.getMainHandItem(), a); return !p.source().equals("native") && w.getValue().get(0).equals(p.category()) && near(p.range(), (Double) w.getValue().get(1), 0.01) && !p.swings().isEmpty() && p.swings().stream().allMatch(s -> s.animation() != null); },
                     () -> { var p = WeaponProfiles.of(a.getMainHandItem(), a); return p.source() + ", " + p.category() + ", range " + p.range() + ", two-handed " + p.twoHanded() + ", " + p.swings().stream().map(WeaponProfile.Swing::animation).toList(); });
        for (var id : List.of("minecraft:iron_sword", "minecraft:iron_axe", "spartan_weaponry_unofficial:iron_pike", "spartan_weaponry_unofficial:iron_halberd", "spartan_weaponry_unofficial:iron_greatsword", "spartan_weaponry_unofficial:iron_rapier", "spartan_weaponry_unofficial:iron_dagger", "bannerhost:iron_pike")) {
            if (!BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(id))) { t.note(() -> id + " does not exist"); continue; }
            t.run(() -> { at = nextSite(); a = soldier(at, 0, 0, "t:red", "bannerhost:militia", id, null); hold(a); m = dummy(at, 0, 2); }).pause(160)
             .check(id, () -> {
                 var p = WeaponProfiles.of(a.getMainHandItem(), a);
                 double attack = a.getAttributeValue(Attributes.ATTACK_DAMAGE);
                 var h = hits(a, m);
                 // Every hit must be attack damage times one of the declared multipliers. Traits may add on top for some weapons, reported below.
                 return !h.isEmpty() && h.stream().allMatch(k -> p.swings().stream().anyMatch(s -> near(k.amount(), attack * s.damage() * (id.endsWith("rapier") ? 3 : 1), 0.05))); // the rapier trait triples damage to unarmoured targets
             }, () -> {
                 var p = WeaponProfiles.of(a.getMainHandItem(), a); var l = melee(a).last;
                 return p.source() + " range " + p.range() + " (reach attribute " + round(a.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE)) + "), two-handed " + p.twoHanded() + ", attack " + round(a.getAttributeValue(Attributes.ATTACK_DAMAGE))
                         + ", multipliers " + p.swings().stream().map(s -> round(s.damage())).toList() + ", dealt " + hits(a, m).stream().limit(5).map(h -> round(h.amount())).toList() + ", " + (l == null ? "no swing" : l.interval() + " tick swing, hit at " + l.windup() + ", " + l.animation()); });
        }

        t.section("bc rules").run(() -> { at = nextSite(); a = soldier(at, 0, 0, "t:red", "bannerhost:militia", "minecraft:iron_sword", null); hold(a);
              for (int i = 0; i < 3; i++) row[i] = dummy(at, (i - 1) * 0.9, 1.6); b = soldier(at, 1.2, 0.8, "t:red", "bannerhost:militia", null, null); hold(b); b.setNoAi(true); })
          .pause(80).check("one swing hits several enemies", () -> melee(a).last.hit().size() >= 2, () -> melee(a).last.hit().size() + " at once, dealing " + hits(a, null).stream().limit(3).map(h -> round(h.amount())).toList())
          .check("and spares the ally inside the arc", () -> hits(a, b).isEmpty(), () -> hits(a, b).size())
          .run(() -> { at = nextSite(); a = soldier(at, 0, 0, "t:red", "bannerhost:militia", "bannerhost:iron_pike", "minecraft:shield"); hold(a); m = dummy(at, 0, 5.7); })
          .until(100, () -> a.getTarget() != null).pause(10).check("a two-handed weapon rules out the shield", () -> !a.isBlocking() && WeaponProfiles.of(a.getMainHandItem(), a).twoHanded(), () -> "blocking " + a.isBlocking())
          .run(() -> { at = nextSite(); a = soldier(at, 0, 0, "t:red", "bannerhost:militia", "minecraft:iron_sword", "minecraft:wooden_sword"); hold(a); m = dummy(at, 0, 2); })
          .pause(120).check("two weapons alternate, each with its own damage and wear", () -> {
              var v = hits(a, m).stream().map(h -> round(h.amount())).distinct().toList();
              return v.size() >= 2 && a.getMainHandItem().getDamageValue() > 0 && a.getOffhandItem().getDamageValue() > 0 && near(a.getAttributeValue(Attributes.ATTACK_DAMAGE), 6, .01) && a.getMainHandItem().is(net.minecraft.world.item.Items.IRON_SWORD); },
              () -> hits(a, m).stream().limit(6).map(h -> round(h.amount())).toList() + ", wear " + a.getMainHandItem().getDamageValue() + "/" + a.getOffhandItem().getDamageValue() + ", attack afterwards " + a.getAttributeValue(Attributes.ATTACK_DAMAGE))
          .run(() -> { at = nextSite(); player = join("Watcher", at.offset(3, 0, 0)); a = soldier(at, 0, 0, "t:red", "bannerhost:militia", "minecraft:iron_sword", null); hold(a); m = dummy(at, 0, 2); sent(); })
          .pause(60).check("clients are told which animation to play", () -> sent().stream().anyMatch(p -> p instanceof ClientboundCustomPayloadPacket c && c.payload().type().id().getNamespace().equals("bannerhost")), () -> melee(a).last.animation())
          .run(() -> server.getPlayerList().remove(player));

        t.section("crowding").run(() -> { at = nextSite(); m = dummy(at, 0, 0); for (int i = 0; i < 5; i++) { double w = i * Math.PI * 2 / 5; row[i] = soldier(at, Math.cos(w) * 1.6, Math.sin(w) * 1.6, "t:red", "bannerhost:militia", "minecraft:iron_sword", null); hold(row[i]); } })
          .pause(200).note(() -> "5 swordsmen, 200 ticks: " + hits(null, m).size() + " hits landed, " + round(sum(hits(null, m))) + " damage");
    }

    static double round(double d) { return Math.round(d * 100) / 100.0; }
}
