// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.*;

import static com.kuroneko87.bannerhost.servertest.ServerTests.*;

/** An army on a hill at sunset, for the main page of the wiki: gradlew runClient -PclientTest=army_picture, with an ordinary generated world (seed 87) as bhtest. docs/guide/img/army.jpg is view 2 with -Phill=-1080,-672. */
final class ArmyPicture {
    private ArmyPicture() {}
    record Place(int x, int z, double worth) {}
    private static final List<Soldier> ARMY = new ArrayList<>();
    private static int ground(int x, int z) { return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z); }

    /** Open slopes that rise to the west, where the sun sets, with nothing higher behind them. Read from the generator, without loading the land. */
    private static List<Place> hills() {
        var source = level.getChunkSource(); var gen = source.getGenerator(); var noise = source.randomState(); var found = new ArrayList<Place>();
        for (int x = -2400; x <= 2400; x += 24) for (int z = -2400; z <= 2400; z += 24) {
            var biome = gen.getBiomeSource().getNoiseBiome(x - 12 >> 2, 20, z >> 2, noise.sampler()); if (!biome.is(Biomes.PLAINS) && !biome.is(Biomes.MEADOW) && !biome.is(Biomes.SUNFLOWER_PLAINS)) continue;
            int low = gen.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, noise); if (low < 66) continue;
            int top = gen.getBaseHeight(x - 26, z, Heightmap.Types.WORLD_SURFACE_WG, level, noise); int rise = top - low; if (rise < 5 || rise > 13) continue;
            double rough = 0; int last = low; for (int d = 4; d <= 26; d += 4) { int h = gen.getBaseHeight(x - d, z, Heightmap.Types.WORLD_SURFACE_WG, level, noise); rough += Math.abs(h - last - rise * 4 / 26.0); last = h; }
            for (int s : new int[]{-10, 10}) for (int d : new int[]{6, 16, 26}) rough += .7 * Math.abs(gen.getBaseHeight(x - d, z + s, Heightmap.Types.WORLD_SURFACE_WG, level, noise) - (low + rise * d / 26.0));
            for (int d : new int[]{48, 80, 120}) rough += Math.max(0, gen.getBaseHeight(x - d, z, Heightmap.Types.WORLD_SURFACE_WG, level, noise) - top);
            found.add(new Place(x, z, rough));
        }
        found.sort(Comparator.comparingDouble(Place::worth)); var far = new ArrayList<Place>();
        for (var p : found) if (far.stream().allMatch(q -> Math.hypot(p.x - q.x, p.z - q.z) > 200)) far.add(p);
        return far;
    }

    private static void wear(Soldier s, String... parts) {
        var slots = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}; var names = new String[]{"helmet", "chestplate", "leggings", "boots"};
        for (int i = 0; i < 4; i++) if (parts[i] != null) {
            var it = item("minecraft:" + parts[i] + "_" + names[i]);
            if (parts[i].equals("leather") && i < 3) it.set(DataComponents.DYED_COLOR, new net.minecraft.world.item.component.DyedItemColor(0x8E1420, false)); // everyone in the colours of the host
            s.setItemSlot(slots[i], it);
        }
    }

    private static void stand(int x0, double d, double z, int n, String kind, Place p) {
        double x = x0 - d + .5; int y = ground((int) Math.floor(x), (int) Math.floor(z));
        boolean shield = kind.equals("knight"), bow = kind.equals("longbowman");
        var s = soldier(new BlockPos(0, y, 0), x - .5, z - .5, "t:red", "bannerhost:" + kind, shield ? "minecraft:iron_sword" : bow ? "minecraft:bow" : kind.equals("halberdier") ? "bannerhost:iron_halberd" : "bannerhost:iron_pike", shield ? "minecraft:shield" : null);
        s.setNoAi(true); s.setLook(n * 7 + n / 3); float turn = -90 + (n * 37 % 9 - 4) + (bow ? 30 : 0); s.setYRot(turn); s.setYHeadRot(turn + (bow ? 0 : n * 53 % 17 - 8)); s.setYBodyRot(turn); s.yBodyRotO = turn; s.yHeadRotO = s.getYHeadRot();
        if (shield) wear(s, n % 4 == 1 ? "chainmail" : "iron", "iron", n % 3 == 0 ? "chainmail" : "iron", "iron");
        else if (bow) { wear(s, n % 3 == 0 ? "chainmail" : n % 3 == 1 ? "leather" : null, "leather", n % 2 == 0 ? "leather" : null, "leather"); s.setXRot(-28); s.xRotO = -28; s.startUsingItem(InteractionHand.MAIN_HAND); }
        else wear(s, n % 3 == 2 ? "chainmail" : "iron", n % 2 == 0 ? "chainmail" : "leather", "leather", "leather");
        ARMY.add(s);
    }

    private static void banner(int x, int z) {
        int y = ground(x, z); for (int i = 0; i < 2; i++) level.setBlockAndUpdate(new BlockPos(x, y + i, z), Blocks.DARK_OAK_FENCE.defaultBlockState());
        var pos = new BlockPos(x, y + 2, z); level.setBlockAndUpdate(pos, Blocks.RED_BANNER.defaultBlockState().setValue(net.minecraft.world.level.block.BannerBlock.ROTATION, 12)); // towards the east
        var patterns = level.registryAccess().lookupOrThrow(Registries.BANNER_PATTERN); var b = new net.minecraft.world.level.block.entity.BannerPatternLayers.Builder();
        b.add(patterns.getOrThrow(net.minecraft.world.level.block.entity.BannerPatterns.RHOMBUS_MIDDLE), DyeColor.YELLOW); b.add(patterns.getOrThrow(net.minecraft.world.level.block.entity.BannerPatterns.TRIANGLES_BOTTOM), DyeColor.YELLOW); b.add(patterns.getOrThrow(net.minecraft.world.level.block.entity.BannerPatterns.STRIPE_TOP), DyeColor.YELLOW);
        var it = item("minecraft:red_banner"); it.set(DataComponents.BANNER_PATTERNS, b.build());
        if (level.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.BannerBlockEntity e) { e.applyComponentsFromItemStack(it); e.setChanged(); level.sendBlockUpdated(pos, e.getBlockState(), e.getBlockState(), 3); }
    }

    private static void army(Place p) {
        ARMY.forEach(net.minecraft.world.entity.Entity::discard); ARMY.clear(); int n = 0; level.getEntitiesOfClass(net.minecraft.world.entity.animal.Animal.class, new net.minecraft.world.phys.AABB(new BlockPos(p.x - 20, 80, p.z)).inflate(60)).forEach(net.minecraft.world.entity.Entity::discard);
        for (int x = p.x - 24; x <= p.x + 6; x++) for (int z = p.z - 14; z <= p.z + 14; z++) for (int y = ground(x, z) + 1; y >= ground(x, z); y--) { var q = new BlockPos(x, y, z); if (x < p.x - 6 && !level.getBlockState(q).isAir()) level.setBlock(q, Blocks.AIR.defaultBlockState(), 18); } // trampled
        for (int row = 0; row < 2; row++) for (int i = 0; i < 13 - row; i++) stand(p.x, 8 + row * 1.6, p.z + (i - 6 + row * .5) * 1.25 + .5, n++, "knight", p);
        for (int row = 0; row < 2; row++) for (int i = 0; i < 12; i++) stand(p.x, 12.6 + row * 2.2, p.z + (i - 5.5 + row * .5) * 1.5 + .5, n++, (i + row) % 5 == 2 ? "halberdier" : "pikeman", p);
        for (int row = 0; row < 2; row++) for (int i = 0; i < 12; i++) stand(p.x, 19 + row * 2.2, p.z + (i - 5.5 + row * .5) * 1.6 + .5, n++, "longbowman", p);
        for (int i : new int[]{-8, -3, 3, 8}) banner(p.x - 17, p.z + i);
    }

    private static void look(Place p, double back, double side, double up, float turn, float pitch) { ClientScenes.viewer.teleportTo(level, p.x + back, ground(p.x, p.z) + up, p.z + .5 + side, 90 + turn, pitch); }

    static void add(Script t) {
        var places = new ArrayList<Place>(); String only = System.getProperty("bannerhost.hill", ""); // "x,z" once one is chosen
        t.section("army picture").run(() -> { ClientScenes.viewer.setGameMode(GameType.SPECTATOR); level.setDayTime(12300); ClientScenes.CLIENT.add(() -> ClientScenes.eyes.wide()); if (only.isEmpty()) places.addAll(hills()); else { var k = only.split(","); places.add(new Place(Integer.parseInt(k[0]), Integer.parseInt(k[1]), 0)); } })
         .note(() -> places.size() + " hills " + places.stream().limit(8).toList());
        boolean choosing = only.isEmpty(); double[][] views = choosing ? new double[][]{{1, 9, 2.6, 24, 0, 12300}} : new double[][]{{1, 9, 2.6, 24, 0, 12300}, {-1, 13, 5, 34, 6, 12000}, {0, 12, 4, 32, 3, 12300}, {-6, 15, 5.5, 48, 9, 12000}, {3, 12, 6, 28, 8, 12300}, {1, 7, 3.4, 18, 2, 12150}};
        for (int i = 0; i < (choosing ? 4 : 1); i++) { int k = i;
            t.run(() -> { var p = places.get(k); level.getChunk(p.x >> 4, p.z >> 4); look(p, 0, 0, 4, 0, 0); }).pause(300).run(() -> army(places.get(k)));
            for (int j = 0; j < views.length; j++) { var v = views[j]; t.run(() -> { level.setDayTime((long) v[5]); look(places.get(k), v[0], v[1], v[2], (float) v[3], (float) v[4]); }).pause(j == 0 ? 300 : 100); ClientScenes.picture(t, "hill" + k + "_" + j); t.pause(20); }
        }
    }
}
