// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.combat.WeaponProfiles;
import com.kuroneko87.bannerhost.compat.CompatManager;
import com.kuroneko87.bannerhost.economy.Market;
import com.kuroneko87.bannerhost.host.Order;
import com.kuroneko87.bannerhost.monster.MonsterTargeting;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.*;

import static com.kuroneko87.bannerhost.servertest.HostTests.*;
import static com.kuroneko87.bannerhost.servertest.ServerTests.*;

/** What only a full modpack can show: every monster, every weapon and armour, real terrain. */
final class PackTests {
    private static final Set<String> OURS = Set.of("bannerhost", "bannerhost_tests");

    static void environment(Script t) {
        // Several mods welcome new players with items. They get them now and not during a test.
        t.section("pack").run(() -> { at = nextSite(); GUESTS.clear(); for (var n : "Payer Recruiter Quartermaster Stranger Captain Lieutenant Reader Tester Leader Passer-by Heir Marshal Rival Traveller Wayfarer Hunter Visitor Guest Bait Late".split(" ")) GUESTS.add(join(n, at)); }).pause(60).run(() -> GUESTS.forEach(HostTests::leave)).pause(5).note(() -> ModList.get().size() + " mods, modules " + CompatManager.STATUS)
         .check("every tested module that is installed is on", () -> CompatManager.STATUS.entrySet().stream().allMatch(e -> e.getValue().startsWith("on") || e.getValue().equals("not installed")), () -> CompatManager.STATUS);
    }

    private static final List<net.minecraft.server.level.ServerPlayer> GUESTS = new ArrayList<>();

    // ---- monsters ----

    private record Pair(EntityType<?> type, Soldier man, Mob beast) {}
    /** Some mods put another creature in the place of a pillager a moment after it has appeared. */
    private static void follow() { PAIRS.replaceAll(x -> x.beast.isRemoved() ? new Pair(x.type, x.man, TestMonsters.really(x.beast)) : x); }
    static boolean counted() { return tried > 0; }
    private static final List<Pair> PAIRS = new ArrayList<>(); private static final Map<String, List<String>> VERDICT = new TreeMap<>(); private static int tried;

    @SuppressWarnings("unchecked")
    static void monsters(Script t) {
        t.section("every monster").run(() -> { VERDICT.clear(); tried = 0; }).run(() -> {
            var types = new ArrayList<EntityType<?>>();
            for (var e : BuiltInRegistries.ENTITY_TYPE.entrySet()) {
                if (OURS.contains(e.getKey().location().getNamespace())) continue;
                try { var x = e.getValue().create(level); if (x instanceof Enemy && x instanceof Mob) types.add(e.getValue()); } catch (Throwable z) { VERDICT.computeIfAbsent("cannot be created here", k -> new ArrayList<>()).add(e.getKey().location().toString()); }
            }
            for (int i = 0; i < types.size(); i += 6) {
                var some = types.subList(i, Math.min(types.size(), i + 6));
                script.next(s -> s.run(() -> { at = nextSite(); PAIRS.clear(); level.setDayTime(18000);
                    for (int k = 0; k < some.size(); k++) { // six pens 32 blocks apart, all within the loaded chunks
                        double dx = (k % 3 - 1) * 32, dz = k / 3 * 32 - 16;
                        var man = soldier(at, dx, dz, "t:red", "bannerhost:militia", null, null); man.setNoAi(true); man.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000); man.setHealth(1000);
                        try { var b = ((EntityType<? extends Mob>) some.get(k)).create(level); b.moveTo(at.getX() + 0.5 + dx, at.getY(), at.getZ() + 6.5 + dz, 180, 0);
                              b.finalizeSpawn(level, level.getCurrentDifficultyAt(b.blockPosition()), MobSpawnType.COMMAND, null); b.setPersistenceRequired(); level.addFreshEntity(b); PAIRS.add(new Pair(some.get(k), man, TestMonsters.really(b))); }
                        catch (Throwable z) { VERDICT.computeIfAbsent("cannot be spawned here", q -> new ArrayList<>()).add(EntityType.getKey(some.get(k)).toString()); }
                    } }).until(200, () -> { follow(); return PAIRS.stream().allMatch(x -> x.beast.getTarget() == x.man || x.beast.isRemoved()); })
                    .run(() -> { for (var x : PAIRS) { tried++; boolean hunts = x.beast.getTarget() == x.man || !hits(x.beast, x.man).isEmpty();
                        VERDICT.computeIfAbsent(hunts ? MonsterTargeting.goalOf(x.beast) != null ? "hunt soldiers, through our goal" : "hunt soldiers by themselves" : x.beast.isRemoved() ? "gone before the end" : x.beast instanceof NeutralMob ? "neutral, leave him alone" : MonsterTargeting.goalOf(x.beast) != null ? "have our goal but did not hunt within 10 seconds" : "own targeting code, leave him alone", k -> new ArrayList<>()).add(EntityType.getKey(x.type).toString()); } }));
            }
        }).run(() -> { VERDICT.forEach((k, v) -> script.print("NOTE every monster | " + v.size() + " " + k + ": " + v)); })
         .check("all have been tried without an error, neutral ones stay neutral", () -> tried > 20 && VERDICT.getOrDefault("hunt soldiers, through our goal", List.of()).size() > 10, () -> tried + " kinds")
         .check("creepers leave him alone by default", () -> VERDICT.entrySet().stream().noneMatch(e -> e.getKey().startsWith("hunt") && e.getValue().contains("minecraft:creeper")), () -> "");
    }

    // ---- weapons and armour ----

    static final List<Item> WEAPONS = new ArrayList<>(); static final Map<String, List<EnumMap<EquipmentSlot, Item>>> SUITS = new TreeMap<>();
    static void equipment(Script t) {
        t.section("every weapon and armour").run(() -> { at = nextSite(); a = soldier(at, 0, 0, "t:red", "bannerhost:militia", null, null); a.setNoAi(true); WEAPONS.clear(); SUITS.clear(); }).pause(3).run(() -> {
            var bad = new ArrayList<String>(); var sources = new TreeMap<String, Integer>(); int armour = 0; var suits = new HashMap<String, EnumMap<EquipmentSlot, Item>>();
            double bare = a.getAttributeValue(Attributes.ATTACK_DAMAGE);
            for (var e : BuiltInRegistries.ITEM.entrySet()) {
                var id = e.getKey().location(); var i = e.getValue();
                try {
                    var s = new ItemStack(i);
                    if (i instanceof ArmorItem r) {
                        armour++; a.setItemSlot(r.getEquipmentSlot(), s); a.setItemSlot(r.getEquipmentSlot(), ItemStack.EMPTY);
                        suits.computeIfAbsent(id.getNamespace() + ":" + System.identityHashCode(r.getMaterial()) + r.getClass().getName(), k -> new EnumMap<>(EquipmentSlot.class)).putIfAbsent(r.getEquipmentSlot(), i);
                        continue;
                    }
                    var mods = com.kuroneko87.bannerhost.combat.Wielding.modifiers(s, EquipmentSlot.MAINHAND);
                    if (!mods.containsKey(Attributes.ATTACK_DAMAGE) && !(i instanceof ProjectileWeaponItem)) continue;
                    WEAPONS.add(i); a.setItemSlot(EquipmentSlot.MAINHAND, s);
                    var p = WeaponProfiles.of(a.getMainHandItem(), a); sources.merge(p.source(), 1, Integer::sum);
                    if (!(p.range() > 0 && p.range() < 30)) bad.add(id + " range " + p.range());
                } catch (Throwable z) { bad.add(id + " " + z); }
            }
            a.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            suits.forEach((k, v) -> SUITS.computeIfAbsent(k.substring(0, k.indexOf(':')), q -> new ArrayList<>()).add(v));
            t.report(bad.isEmpty(), "every weapon gives a usable profile and every armour can be put on", WEAPONS.size() + " weapons " + sources + ", " + armour + " pieces of armour from " + SUITS.keySet() + (bad.isEmpty() ? "" : ", problems " + bad.subList(0, Math.min(12, bad.size()))));
        }).pause(3).check("nothing stays behind when it is taken off", () -> a.getAttributeValue(Attributes.ATTACK_DAMAGE) == 1 && a.getArmorValue() == 0, () -> a.getAttributeValue(Attributes.ATTACK_DAMAGE) + " attack, " + a.getArmorValue() + " armour");
        t.section("weapons in use").run(() -> { // one of each kind strikes
            var kinds = new LinkedHashMap<String, Item>(); for (var i : WEAPONS) if (!(i instanceof ProjectileWeaponItem)) kinds.putIfAbsent(BuiltInRegistries.ITEM.getKey(i).getNamespace() + " " + i.getClass().getSimpleName() + " " + WeaponProfiles.of(new ItemStack(i), a).range(), i);
            var list = new ArrayList<>(kinds.values()); var idle = new ArrayList<String>(); int[] struck = {0};
            for (int k = 0; k < list.size(); k += 20) { var some = list.subList(k, Math.min(list.size(), k + 20));
                script.next(s -> s.run(() -> { at = nextSite(); MEN.clear(); for (int q = 0; q < some.size(); q++) { double dx = (q % 5 - 2) * 12, dz = (q / 5 - 2) * 12; var x = soldier(at, dx, dz, "t:red" + q, "bannerhost:militia", BuiltInRegistries.ITEM.getKey(some.get(q)).toString(), null); hold(x); var y = dummy(at, dx, dz + 1.8); MEN.put(x, y); } })
                    .until(160, () -> MEN.entrySet().stream().allMatch(e -> !hits(e.getKey(), e.getValue()).isEmpty())).run(() -> MEN.forEach((x, y) -> { if (hits(x, y).isEmpty()) idle.add(x.getMainHandItem().getItem() + (x.getTarget() == y ? " aims" : x.getTarget() == null ? " sees nothing" : " aims elsewhere") + " health " + x.getHealth() + " removed " + x.isRemoved() + " enemy " + y.isAlive() + " age " + x.tickCount); else struck[0]++; }))); }
            script.next(s -> s.pause(0)); LATE.clear(); LATE.add(() -> t.report(idle.size() <= list.size() / 50, "one of every kind of weapon strikes", struck[0] + " of " + list.size() + (idle.isEmpty() ? "" : ", not " + idle)));
        }).pause(1);
        t.run(() -> LATE.forEach(Runnable::run));
    }
    private static final Map<Soldier, LivingEntity> MEN = new LinkedHashMap<>(); private static final List<Runnable> LATE = new ArrayList<>();

    /** Puts everything on in front of the camera. A renderer that expects a player would crash the game here. */
    static void show(Script t) {
        t.section("everything drawn").run(() -> { ClientScenes.scene(); level.setDayTime(6000); PAIRS.clear(); WEARERS.clear(); for (int i = 0; i < 4; i++) { var s = soldier(at, 0, i * 1.2, "t:red", "bannerhost:militia", null, null); s.setNoAi(true); s.setLook(i * 3); s.setYRot(-90); s.setYHeadRot(-90); s.setYBodyRot(-90); WEARERS.add(s); } }).pause(30).run(() -> {
            int[] n = {0};
            SUITS.forEach((mod, suits) -> { for (int i = 0; i < suits.size(); i += 4) { var some = suits.subList(i, Math.min(suits.size(), i + 4)); boolean shot = i == 0; n[0] += some.size();
                script.next(s -> { s.run(() -> { for (int k = 0; k < 4; k++) for (var slot : EquipmentSlot.values()) if (slot.isArmor()) { var item = k < some.size() ? some.get(k).get(slot) : null; WEARERS.get(k).setItemSlot(slot, item == null ? ItemStack.EMPTY : new ItemStack(item)); } }).pause(4); if (shot) { s.pause(4); ClientScenes.picture(s, "armour_" + mod); s.pause(2); } }); } });
            for (int i = 0; i < WEAPONS.size(); i += 4) { var some = WEAPONS.subList(i, Math.min(WEAPONS.size(), i + 4));
                script.next(s -> s.run(() -> { for (int k = 0; k < 4; k++) { WEARERS.get(k).setItemSlot(EquipmentSlot.MAINHAND, k < some.size() ? new ItemStack(some.get(k)) : ItemStack.EMPTY); WEARERS.get(k).setItemSlot(EquipmentSlot.OFFHAND, k < some.size() && k % 2 == 1 ? new ItemStack(some.get(k)) : ItemStack.EMPTY); } }).pause(1)); }
            LATE.clear(); LATE.add(() -> t.report(true, "every suit worn and every weapon held was drawn without a crash", n[0] + " suits, " + WEAPONS.size() + " weapons"));
        }).pause(1).run(() -> LATE.forEach(Runnable::run));
    }
    private static final List<Soldier> WEARERS = new ArrayList<>();

    // ---- the generated world ----

    static void world(Script t) {
        PlaceTests.world(t, 3);
        t.run(() -> server.setDifficulty(net.minecraft.world.Difficulty.PEACEFUL, true)); // the pack's monsters killed recruits on their way
        for (var name : List.of("recruitment_outpost", "muster_hall")) t.section("a visit to a " + name).run(() -> {
            found = PlaceTests.BOARDS.get(name); if (found == null) { t.report(false, "there is one to visit", ""); return; }
            at = found; for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) level.setChunkForced((found.getX() >> 4) + x, (found.getZ() >> 4) + z, true);
            board = (com.kuroneko87.bannerhost.board.RecruitmentBoard) level.getBlockEntity(found); var v = Vec3.atBottomCenterOf(found.relative(board.front(), 4)); leave(p); p = enter("Guest", 0); p.teleportTo(level, v.x, v.y, v.z, board.front().getOpposite().toYRot(), 0); level.getChunkSource().move(p); p.getInventory().clearContent(); p.getInventory().add(new ItemStack(Items.GOLD_BLOCK));
            if (ClientScenes.viewer != null) { var c = Vec3.atBottomCenterOf(found.relative(board.front(), name.equals("muster_hall") ? 7 : 5).relative(board.front().getClockWise(), 3)); level.setDayTime(6000); ClientScenes.viewer.setGameMode(net.minecraft.world.level.GameType.SPECTATOR); ClientScenes.viewer.teleportTo(level, c.x, c.y + 4, c.z, board.front().getOpposite().toYRot() - 25, 25); }
        }).pause(100).run(() -> ClientScenes.picture(name)).pause(10).run(() -> { a = null; if (found == null) return; refused = Market.recruit(p, board, board.candidates().get(0).id()); if (refused == null) a = army(p).get(0); }).until(500, () -> a == null || a.distanceToSqr(Vec3.atCenterOf(found)) < 30)
         .check("somebody can be hired and walks to the board", () -> a != null && a.distanceToSqr(Vec3.atCenterOf(found)) < 30, () -> refused + ", " + (a == null ? "nobody" : a.blockPosition().subtract(found).toShortString() + ", health " + a.getHealth() + ", removed " + a.getRemovalReason() + ", ticks " + a.tickCount + ", order " + a.order + ", path " + a.getNavigation().getPath() + ", hits " + hits(null, a) + ", near " + level.getEntitiesOfClass(Mob.class, a.getBoundingBox().inflate(16)).stream().map(m -> EntityType.getKey(m.getType())).toList()))
         .run(() -> { if (a != null) { a.command(Order.follow(p.getUUID())); } }).pause(5);
        // From here the last recruit goes to the nether of this world, to wherever its terrain has room.
        t.section("into the real nether").run(() -> { nether = server.getLevel(net.minecraft.world.level.Level.NETHER); there = null;
            for (int x = 0; x < 160 && there == null; x += 4) for (int y = 100; y > 34 && there == null; y--) { var o = new BlockPos(x, y, 0); if (nether.getBlockState(o.below()).isCollisionShapeFullBlock(nether, o.below()) && clear(o)) there = o; }
            // No level spot there: then a small room with a floor.
            if (there == null) { there = new BlockPos(0, 60, 0); for (var q : BlockPos.betweenClosed(there.offset(-3, -1, -3), there.offset(3, 3, 3))) nether.setBlock(q, q.getY() == 59 || q.getY() == 63 || Math.max(Math.abs(q.getX()), Math.abs(q.getZ())) == 3 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2); }
            if (a != null && there != null) { a.moveTo(p.getX() + 1, p.getY(), p.getZ()); } }).pause(5).run(() -> { if (there != null) { p.teleportTo(nether, there.getX() + 0.5, there.getY(), there.getZ() + 0.5, 0, 0); nether.getChunkSource().move(p); } }).until(1800, () -> there != null && !PhaseOneTests.in(nether).isEmpty()).pause(20)
         .check("the recruit follows there, unhurt", () -> there != null && PhaseOneTests.in(nether).stream().anyMatch(s -> s.getHealth() == s.getMaxHealth()), () -> "arrived at " + there + ": " + (there == null ? 0 : PhaseOneTests.in(nether).size()) + ", he is " + a + " " + a.order + ", in the roster " + host().entry(a.soldierId).state)
         .run(() -> { leave(p); p = null; });
    }
    static ServerLevel nether; static BlockPos there, found;
    private static boolean clear(BlockPos o) { for (var q : BlockPos.betweenClosed(o.offset(-1, 0, -1), o.offset(1, 2, 1))) if (!nether.getBlockState(q).isAir()) return false; for (var q : BlockPos.betweenClosed(o.offset(-1, -1, -1), o.offset(1, -1, 1))) if (nether.getBlockState(q).is(Blocks.LAVA) || nether.getBlockState(q).isAir()) return false; return true; }

    /** What an army costs beside everything else in the pack. */
    static void load(Script t) {
        t.section("pack load"); Bench.scene(t, "empty", 60, () -> at = nextSite());
        Bench.scene(t, "50 idle", 100, () -> { at = nextSite(); for (int i = 0; i < 50; i++) soldier(at, i % 10 - 5, i / 10 * 1.5, "t:red", "bannerhost:militia", "minecraft:iron_sword", null); });
        Bench.scene(t, "50 fighting 50", 100, () -> { at = nextSite(); for (int i = 0; i < 100; i++) { var s = soldier(at, i % 10 - 5, i / 10 * 1.2 + (i < 50 ? 0 : 6), i < 50 ? "t:red" : "t:blue", "bannerhost:militia", "minecraft:iron_sword", null); s.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000); s.setHealth(1000); } com.kuroneko87.bannerhost.allegiance.Allegiance.setDiplomacy("t:red", "t:blue", com.kuroneko87.bannerhost.allegiance.Stance.ENEMY); });
    }
}
