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

    static void add(Script t) {
        t.section("portraits").run(() -> level.setDayTime(6000)).run(ClientScenes::scene).run(() -> {
            for (int x = -3; x <= 12; x++) for (int z = -14; z <= 14; z++) { level.setBlockAndUpdate(at.offset(x, -1, z), Blocks.LIME_CONCRETE.defaultBlockState()); if (x == -3) for (int y = 0; y < 14; y++) level.setBlockAndUpdate(at.offset(x, y, z), Blocks.LIME_CONCRETE.defaultBlockState()); }
        }).pause(40);
        for (int i = 0; i < WHO.length; i++) {
            var w = WHO[i]; int look = i;
            t.run(() -> {
                if (a != null) a.discard();
                a = soldier(at, 0, 0, "t:red", "bannerhost:" + w[0], w[1], w[2]); a.setNoAi(true); a.setLook(look * 3 + look / 4); boolean shoots = w[1].endsWith("bow"); float turn = -90 + (shoots ? 62 : 24); a.setYRot(turn); a.setYHeadRot(shoots ? turn : turn + 6); a.setYBodyRot(turn); a.yBodyRotO = turn; a.yHeadRotO = a.getYHeadRot(); if (shoots) a.startUsingItem(net.minecraft.world.InteractionHand.MAIN_HAND);
                var slots = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}; var parts = new String[]{"helmet", "chestplate", "leggings", "boots"};
                for (int k = 0; k < 4; k++) if (w[3 + k] != null) a.setItemSlot(slots[k], item("minecraft:" + w[3 + k] + "_" + parts[k]));
                ClientScenes.viewer.teleportTo(level, at.getX() + 2.75, at.getY() - 0.05, at.getZ() + 0.5, 90, 14);
            }).pause(25);
            ClientScenes.picture(t, w[0]); t.pause(6);
        }
        t.run(() -> a.discard());
    }
}
