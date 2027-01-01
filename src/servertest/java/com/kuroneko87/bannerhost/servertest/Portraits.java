// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.block.Blocks;

import static com.kuroneko87.bannerhost.servertest.ServerTests.*;

/** One picture of a soldier of each class in front of a green wall, for tools/tree.py: gradlew runClient -PclientTest=portraits */
final class Portraits {
    private Portraits() {}
    /** Class, main hand, other hand, and the material of helmet, chestplate, leggings and boots. Typical, not prescribed. */
    private static final String[][] WHO = {
        {"recruit", "minecraft:stone_sword", null, null, null, null, null}, {"militia", "minecraft:iron_sword", null, null, "leather", null, "leather"},
        {"man_at_arms", "minecraft:iron_sword", "minecraft:shield", "chainmail", "chainmail", "chainmail", "iron"}, {"knight", "minecraft:iron_sword", "minecraft:shield", "iron", "iron", "iron", "iron"},
        {"sellsword", "minecraft:iron_sword", "minecraft:iron_sword", null, "iron", "chainmail", "iron"}, {"spearman", "bannerhost:iron_spear", null, "leather", "chainmail", "leather", "leather"},
        {"pikeman", "bannerhost:iron_pike", null, "iron", "iron", "leather", "leather"}, {"halberdier", "bannerhost:iron_halberd", null, "iron", "iron", "chainmail", "iron"},
        {"hunter", "minecraft:bow", null, null, null, "leather", "leather"}, {"archer", "minecraft:bow", null, null, "leather", "leather", "leather"}, {"longbowman", "minecraft:bow", null, "chainmail", "leather", "chainmail", "leather"},
        {"crossbowman", "minecraft:crossbow", null, "leather", "chainmail", "leather", "leather"}, {"arbalestier", "minecraft:crossbow", null, "iron", "chainmail", "iron", "iron"}};

    /** With Wizards, Paladins & Priests and Archers, for the second tree. The colour of the wall is one that the gear does not have. */
    private static final String[][] MAGIC = {
        {"apprentice", "wizards:wand_novice", null, null, "wizards:wizard_robe_chest", "wizards:wizard_robe_legs", "wizards:wizard_robe_feet"}, {"battlemage", "wizards:staff_fire", null, "wizards:wizard_robe_head", "wizards:wizard_robe_chest", "wizards:wizard_robe_legs", "wizards:wizard_robe_feet"},
        {"archmage", "wizards:staff_arcane", null, "wizards:arcane_robe_head", "wizards:arcane_robe_chest", "wizards:arcane_robe_legs", "wizards:arcane_robe_feet"}, {"acolyte", "paladins:acolyte_wand", null, null, "paladins:priest_robe_chest", "paladins:priest_robe_legs", "paladins:priest_robe_feet"},
        {"priest", "paladins:holy_staff", null, "paladins:priest_robe_head", "paladins:priest_robe_chest", "paladins:priest_robe_legs", "paladins:priest_robe_feet"}, {"paladin", "paladins:iron_mace", "paladins:iron_kite_shield", "paladins:paladin_armor_head", "paladins:paladin_armor_chest", "paladins:paladin_armor_legs", "paladins:paladin_armor_feet"},
        {"ranger", "archers:composite_longbow", null, "archers:archer_armor_head", "archers:archer_armor_chest", "archers:archer_armor_legs", "archers:archer_armor_feet"}};
    private static void wall(net.minecraft.world.level.block.Block of) { for (int x = -3; x <= 12; x++) for (int z = -14; z <= 14; z++) { level.setBlockAndUpdate(at.offset(x, -1, z), of.defaultBlockState()); if (x == -3) for (int y = 0; y < 14; y++) level.setBlockAndUpdate(at.offset(x, y, z), of.defaultBlockState()); } }

    static void add(Script t) {
        boolean magic = ClientScenes.has("wizards:staff_fire") && ClientScenes.has("paladins:holy_staff") && ClientScenes.has("archers:composite_longbow"); var all = magic ? MAGIC : WHO;
        t.section("portraits").run(() -> level.setDayTime(6000)).run(ClientScenes::scene).run(() -> wall(Blocks.LIME_CONCRETE)).pause(40);
        for (int i = 0; i < all.length; i++) {
            var w = all[i]; int look = magic ? i + 5 : i; if (w[0].equals("ranger")) t.run(() -> wall(Blocks.MAGENTA_CONCRETE)).pause(30);
            t.run(() -> {
                if (a != null) a.discard();
                a = soldier(at, 0, 0, "t:red", "bannerhost:" + w[0], w[1], w[2]); a.setNoAi(true); a.setLook(look * 3 + look / 4); boolean shoots = w[1].endsWith("bow"); float turn = -90 + (shoots ? 62 : 24); a.setYRot(turn); a.setYHeadRot(shoots ? turn : turn + 6); a.setYBodyRot(turn); a.yBodyRotO = turn; a.yHeadRotO = a.getYHeadRot(); if (shoots) a.startUsingItem(net.minecraft.world.InteractionHand.MAIN_HAND);
                var slots = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}; var parts = new String[]{"helmet", "chestplate", "leggings", "boots"};
                for (int k = 0; k < 4; k++) if (w[3 + k] != null) a.setItemSlot(slots[k], item(w[3 + k].contains(":") ? w[3 + k] : "minecraft:" + w[3 + k] + "_" + parts[k]));
                ClientScenes.viewer.teleportTo(level, at.getX() + 2.75, at.getY() - 0.05, at.getZ() + 0.5, 90, 14);
            }).pause(25);
            ClientScenes.picture(t, w[0]); t.pause(6);
        }
        t.run(() -> a.discard());
    }
}
