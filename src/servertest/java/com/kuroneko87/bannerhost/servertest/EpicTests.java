// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.combat.WeaponProfiles;
import com.kuroneko87.bannerhost.compat.CompatManager;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.fml.ModList;
import net.minecraft.core.registries.BuiltInRegistries;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

import static com.kuroneko87.bannerhost.servertest.ServerTests.*;

/** What Epic Knights equipment does in a soldier's hands. No Epic Knights class is referenced. */
final class EpicTests {
    static final List<String> MODS = List.of("magistuarmory", "magistuarmoryaddon", "antiquelegacy", "darkagesarmory", "slavicarmory", "epicknights_open_helms");
    static double two(double d) { return Math.round(d * 100) / 100.0; }

    /** Epic Knights' own two-handed rating, read reflectively. 0 means one-handed. */
    static int rating(Item i, String getter) {
        try {
            var type = i.getClass().getField("type").get(i);
            return ((Number) type.getClass().getMethod(getter).invoke(type)).intValue();
        } catch (ReflectiveOperationException | ClassCastException e) { return 0; }
    }

    static void add(Script t) {
        if (!ModList.get().isLoaded("magistuarmory")) return;
        boolean bc = CompatManager.has("weapon_profiles");
        t.section("epic knights census").run(() -> {
            at = nextSite(); a = soldier(at, 0, 0, "t:red", "bannerhost:militia", null, null); a.setNoAi(true);
        }).pause(3).run(() -> {
            var csv = new StringBuilder("item,kind,attack,speed,reach attribute,profile,range,two-handed,own rating,piercing,armour\n");
            for (var mod : MODS) {
                int weapons = 0, noData = 0, armour = 0, shields = 0, ranged = 0, other = 0; var disagree = new ArrayList<String>(); var missing = new ArrayList<String>();
                for (var e : BuiltInRegistries.ITEM.entrySet()) {
                    var id = e.getKey().location(); var i = e.getValue();
                    if (!id.getNamespace().equals(mod)) continue;
                    var s = new ItemStack(i); String kind;
                    if (i instanceof ArmorItem ar) { armour++; kind = "armour " + ar.getEquipmentSlot().getName(); }
                    else if (s.canPerformAction(ItemAbilities.SHIELD_BLOCK) && i instanceof ShieldItem) { shields++; kind = "shield"; }
                    else if (i instanceof ProjectileWeaponItem) { ranged++; kind = "ranged"; }
                    else if (i instanceof SwordItem || i instanceof DiggerItem) { weapons++; kind = "weapon"; }
                    else { other++; continue; }
                    a.setItemSlot(EquipmentSlot.MAINHAND, s); var mods = com.kuroneko87.bannerhost.combat.Wielding.modifiers(s, EquipmentSlot.MAINHAND);
                    if (kind.equals("weapon")) a.getAttributes().addTransientAttributeModifiers(mods);
                    var p = WeaponProfiles.of(a.getMainHandItem(), a);
                    if (kind.equals("weapon")) {
                        int own = rating(i, "getTwoHanded");
                        if (bc && p.source().equals("native")) { noData++; missing.add(id.getPath()); }
                        else if (bc && own > 1 != p.twoHanded()) disagree.add(id.getPath() + "(" + own + ")");
                        csv.append(String.join(",", id.toString(), kind, "" + two(a.getAttributeValue(Attributes.ATTACK_DAMAGE)), "" + two(a.getAttributeValue(Attributes.ATTACK_SPEED)), "" + two(a.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE)),
                                p.source(), "" + two(p.range()), "" + p.twoHanded(), "" + own, "" + rating(i, "getArmorPiercing"), "")).append('\n');
                    } else csv.append(id).append(',').append(kind).append(",,,,,,,,,").append(i instanceof ArmorItem ar ? ar.getDefense() : "").append('\n');
                    a.getAttributes().removeAttributeModifiers(mods); a.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                }
                t.print("NOTE " + mod + ": " + weapons + " weapons, " + armour + " armour pieces, " + shields + " shields, " + ranged + " ranged, " + other + " other"
                        + (bc ? "; without Better Combat data " + noData + " " + missing.stream().limit(6).toList() + "; two-handed disagreements " + disagree.size() + " " + disagree.stream().limit(8).toList() : ""));
            }
            Files.writeString(Path.of("epic-knights-census.csv"), csv.toString());
        });

        t.section("epic knights in use");
        for (var id : List.of("magistuarmory:iron_bastardsword", "magistuarmory:iron_warhammer", "magistuarmory:iron_pike", "magistuarmory:iron_heavywarhammer", "magistuarmory:iron_estoc"))
            if (BuiltInRegistries.ITEM.containsKey(net.minecraft.resources.ResourceLocation.parse(id)))
            t.run(() -> { at = nextSite(); a = soldier(at, 0, 0, "t:red", "bannerhost:militia", id, null); hold(a); m = dummy(at, 0, 2);
                    for (var p : Map.of(EquipmentSlot.CHEST, "minecraft:iron_chestplate", EquipmentSlot.LEGS, "minecraft:iron_leggings").entrySet()) m.setItemSlot(p.getKey(), item(p.getValue())); })
             .pause(80).check(id + " against iron armour", () -> !hits(a, m).isEmpty(), () -> "attack " + two(a.getAttributeValue(Attributes.ATTACK_DAMAGE)) + ", piercing " + rating(a.getMainHandItem().getItem(), "getArmorPiercing") + "%, "
                     + hits(a, m).stream().limit(4).map(h -> two(h.amount()) + " " + h.type()).toList());

        t.run(() -> { at = nextSite(); a = soldier(at, 0, 0, "t:red", "bannerhost:militia", "minecraft:iron_sword", "magistuarmory:iron_heatershield"); hold(a); m = dummy(at, 0, 5.5); })
         .until(100, () -> a.getTarget() != null).pause(10).check("a heater shield is raised", () -> a.isBlocking(), () -> a.getOffhandItem())
         .run(() -> { var arrow = new Arrow(level, m, new ItemStack(Items.ARROW), null); arrow.setPos(a.getX(), a.getEyeY() - 0.2, a.getZ() + 3); arrow.shoot(0, 0, -1, 2, 0); level.addFreshEntity(arrow); }).pause(20)
         .check("and stops an arrow", () -> hits(null, a).isEmpty(), () -> "damage " + sum(hits(null, a)) + ", shield wear " + a.getOffhandItem().getDamageValue())
         .run(() -> { at = nextSite(); a = soldier(at, 0, 0, "t:red", "bannerhost:militia", null, null); a.setNoAi(true);
             a.setItemSlot(EquipmentSlot.HEAD, item("magistuarmory:knight_helmet")); a.setItemSlot(EquipmentSlot.CHEST, item("magistuarmory:knight_chestplate")); a.setItemSlot(EquipmentSlot.LEGS, item("magistuarmory:knight_leggings")); a.setItemSlot(EquipmentSlot.FEET, item("magistuarmory:knight_boots")); }).pause(3)
         .check("a knight set protects", () -> a.getArmorValue() >= 15, () -> a.getArmorValue() + " armour, toughness " + two(a.getAttributeValue(Attributes.ARMOR_TOUGHNESS)))
         .run(() -> { at = nextSite(); a = soldier(at, 0, 0, "t:red", "bannerhost:militia", "magistuarmory:longbow", null); hold(a); m = dummy(at, 0, 12); }).pause(140)
         .check("a longbow shoots", () -> !hits(a, m).isEmpty(), () -> a.getMainHandItem() + " " + hits(a, m).stream().limit(3).map(h -> two(h.amount())).toList())
         .run(() -> { at = nextSite(); a = soldier(at, 0, 0, "t:red", "bannerhost:militia", "magistuarmory:iron_zweihander", "minecraft:shield"); hold(a); m = dummy(at, 0, 5.9); }).until(100, () -> a.getTarget() != null).pause(20)
         .check("a zweihander rules out the shield", () -> !a.isBlocking() || !bc, () -> "blocking " + a.isBlocking() + (bc ? "" : ", known gap without Better Combat"));
    }
}
