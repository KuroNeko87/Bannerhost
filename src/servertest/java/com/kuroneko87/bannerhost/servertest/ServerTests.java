// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.allegiance.Allegiance;
import com.kuroneko87.bannerhost.allegiance.Stance;
import com.kuroneko87.bannerhost.combat.CombatAction;
import com.kuroneko87.bannerhost.combat.MeleeAction;
import com.kuroneko87.bannerhost.combat.WeaponProfiles;
import com.kuroneko87.bannerhost.compat.CompatManager;
import com.kuroneko87.bannerhost.military.ClassRegistry;
import com.kuroneko87.bannerhost.soldier.Soldier;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.minecraft.core.registries.BuiltInRegistries;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

@Mod("bannerhost_tests")
@net.neoforged.fml.common.EventBusSubscriber(modid = "bannerhost_tests")
public final class ServerTests {
    public ServerTests(net.neoforged.bus.api.IEventBus bus) { TestMonsters.register(bus); Trickster.register(bus); Giant.register(bus); AllyTests.register(bus); }

    static MinecraftServer server;
    static ServerLevel level;
    static Script script;
    static int site;
    static final Set<Integer> forced = new HashSet<>();
    static boolean over;

    /** Every point of damage that really landed. */
    record Hit(Entity by, LivingEntity to, float amount, long time, String type) {}
    static final List<Hit> HITS = new ArrayList<>();

    @SubscribeEvent public static void onDamage(LivingDamageEvent.Post e) {
        if (!e.getEntity().level().isClientSide && e.getNewDamage() > 0)
            HITS.add(new Hit(e.getSource().getEntity(), e.getEntity(), e.getNewDamage(), e.getEntity().level().getGameTime(), e.getSource().getMsgId()));
    }

    /** Before any chunk is awake. */
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGHEST) public static void starting(net.neoforged.neoforge.event.server.ServerAboutToStartEvent e) { if (mode().equals("identity_read")) IdentityTests.before(); }
    @SubscribeEvent public static void started(ServerStartedEvent e) {
        server = e.getServer();
        if (!server.isDedicatedServer() && !CLIENT_MODES.contains(mode())) return; // a normal game with this mod present
        level = server.overworld();
        server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
        server.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
        server.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, server);
        level.setDayTime(18000);
        server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        script = new Script();
        CompatManager.STATUS.forEach((k, v) -> script.print("MODULE " + k + ": " + v));
        script.print("ENVIRONMENT Java " + System.getProperty("java.version") + ", NeoForge " + net.neoforged.neoforge.internal.versions.neoforge.NeoForgeVersion.getVersion() + ", " + net.neoforged.fml.ModList.get().size() + " mods, " + (server.isDedicatedServer() ? "dedicated server" : "client"));
        String mode = mode();
        switch (mode) {
            case "pictures" -> { ClientScenes.waitForPlayer(script); ClientScenes.add(script); }
            case "client" -> { ClientScenes.waitForPlayer(script); regression(); ClientScenes.add(script); }
            case "pack_flat" -> { ClientScenes.waitForPlayer(script); packFlat(); }
            case "pack_world" -> { ClientScenes.waitForPlayer(script); PackTests.environment(script); PackTests.world(script); }
            case "pack_flat_rehearsal" -> { ClientScenes.rehearse(); ClientScenes.waitForPlayer(script); packFlat(); }
            case "pack_world_rehearsal" -> { ClientScenes.rehearse(); ClientScenes.waitForPlayer(script); PackTests.environment(script); PackTests.world(script); }
            case "pack_beta" -> { ClientScenes.waitForPlayer(script); packBeta(); }
            case "pack_beta_rehearsal" -> { ClientScenes.rehearse(); ClientScenes.waitForPlayer(script); packBeta(); }
            case "pack_rest" -> { ClientScenes.waitForPlayer(script); packRest(); }
            case "pack_rest_rehearsal" -> { ClientScenes.rehearse(); ClientScenes.waitForPlayer(script); packRest(); }
            case "pack_weapons" -> PackTests.equipment(script);
            case "client_rehearsal" -> { ClientScenes.rehearse(); ClientScenes.waitForPlayer(script); regression(); ClientScenes.add(script); }
            case "scenes" -> { ClientScenes.rehearse(); ClientScenes.waitForPlayer(script); ClientScenes.add(script); }
            case "crash_write" -> HostTests.crashWrite(script);
            case "crash_read" -> HostTests.crashRead(script);
            case "bench_monsters" -> Bench.monsters(script);
            case "endurance" -> Endurance.add(script);
            case "slimes" -> MonsterTests.slimes(script);
            case "worldgen" -> PlaceTests.world(script);
            case "places" -> PlaceTests.add(script);
            case "squads" -> SquadTests.add(script);
            case "shooting" -> TacticsTests.shooting(script);
            case "survey" -> Survey.add(script);
            case "example" -> IntegrationTests.example(script);
            case "power" -> IntegrationTests.magic(script);
            case "integrations" -> IntegrationTests.add(script);
            case "army" -> ArmyTests.add(script);
            case "army_write" -> ArmyTests.write(script);
            case "army_read" -> ArmyTests.read(script);
            case "morale" -> MoraleTests.add(script);
            case "tactics" -> TacticsTests.add(script);
            case "mods" -> { if (CompatManager.has("weapon_profiles")) BetterCombatTests.add(script); if (CompatManager.has("spell_casting")) SpellTests.add(script); }
            case "phase1" -> PhaseOneTests.add(script);
            case "travel_stress" -> PhaseOneTests.stress(script, 60);
            case "travel_write" -> PhaseOneTests.crashWrite(script);
            case "travel_read" -> PhaseOneTests.crashRead(script);
            case "monsters" -> { ClientScenes.rehearse(); MonsterTests.add(script); } // with a player far away, as in a real game
            case "net_units" -> NetTests.units(script);
            case "net" -> NetTests.add(script);
            case "beta" -> BetaTests.add(script);
            case "mods_write" -> BetaTests.write(script);
            case "mods_without" -> BetaTests.without(script);
            case "mods_back" -> BetaTests.back(script);
            case "old_write" -> OldWorld.write(script);
            case "old_read" -> OldWorld.read(script);
            case "host" -> HostTests.add(script);
            case "bench_squads" -> Bench.squads(script);
            case "bench" -> Bench.add(script);
            case "identity" -> IdentityTests.add(script);
            case "allies" -> AllyTests.add(script);
            case "api_pictures" -> { ClientScenes.waitForPlayer(script); MixedTests.pictures(script); }
            case "mixed" -> MixedTests.add(script);
            case "unit_kill" -> MixedTests.kill(script);
            case "identity_write" -> IdentityTests.write(script);
            case "identity_read" -> IdentityTests.read(script);
            case "profile" -> Bench.profile(script);
            case "compare" -> Compare.add(script);
            case "baseline" -> Bench.baseline(script);
            case "persist_write" -> persistWrite();
            case "persist_read" -> persistRead();
            case "smoke" -> smoke();
            default -> regression();
        }
    }

    /** Changes a setting in memory only. Writing the file would let Forge's file watcher read it half written and restore the defaults. */
    static <T> void tweak(net.neoforged.neoforge.common.ModConfigSpec.ConfigValue<T> v, T to) {
        try { var f = net.neoforged.neoforge.common.ModConfigSpec.ConfigValue.class.getDeclaredField("cachedValue"); f.setAccessible(true); f.set(v, to); }
        catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }

    /** Tests that run inside a real client. */
    static final Set<String> CLIENT_MODES = Set.of("client", "pictures", "api_pictures", "pack_flat", "pack_world", "pack_rest", "pack_beta");

    /** From the command line, or from a file in the game folder, which a launcher that is already open cannot overlook. */
    static final boolean BY_FILE = System.getProperty("bannerhost.test") == null && Files.exists(Path.of("bannerhost-test-mode.txt"));
    /** The first line is the mode, the second one the world to open from the title screen. */
    private static final java.util.List<String> FILE = readFile();
    private static final String MODE = BY_FILE ? FILE.isEmpty() ? "core" : FILE.get(0).trim() : System.getProperty("bannerhost.test", "core");
    static final String WORLD = !BY_FILE ? "bhtest" : FILE.size() > 1 ? FILE.get(1).trim() : "";
    private static java.util.List<String> readFile() { try { return BY_FILE ? Files.readAllLines(Path.of("bannerhost-test-mode.txt")) : java.util.List.of(); } catch (java.io.IOException e) { return java.util.List.of(); } }
    static String mode() { return MODE; }

    /** The parts that matter most come first, in case somebody else's mod ends the run early. */
    private static void packFlat() { PackTests.environment(script); PackTests.equipment(script); PackTests.show(script); PackTests.monsters(script); PackTests.load(script); regression(); ClientScenes.add(script); }

    /** What was left when the first run with the full 1.21.1 pack had to be stopped. Reloads nothing: four reloads of 495 mods brought the game to its knees. */
    /** One start of the full pack for 0.9: what is new since the last one there. Reloads nothing, and starts from the default settings whatever the instance has, in memory only. */
    private static void packBeta() {
        script.run(ServerTests::defaults); PackTests.environment(script);
        IntegrationTests.add(script); BetaTests.add(script); ArmyTests.add(script); MoraleTests.add(script); ClientScenes.add(script);
    }
    private static void defaults() { for (var f : com.kuroneko87.bannerhost.Config.class.getFields()) try { if (f.get(null) instanceof net.neoforged.neoforge.common.ModConfigSpec.ConfigValue<?> v) reset(v); } catch (ReflectiveOperationException e) { throw new RuntimeException(e); } }
    private static <T> void reset(net.neoforged.neoforge.common.ModConfigSpec.ConfigValue<T> v) { tweak(v, v.getDefault()); }

    private static void packRest() {
        PackTests.environment(script); MonsterTests.add(script);
        if (CompatManager.has("weapon_profiles")) BetterCombatTests.add(script);
        if (CompatManager.has("spell_casting")) SpellTests.add(script);
        EpicTests.add(script); ClientScenes.add(script);
    }

    private static void regression() {
        core();
        HostTests.add(script);
        PhaseOneTests.add(script);
        PlaceTests.add(script);
        SquadTests.add(script);
        TacticsTests.add(script);
        MoraleTests.add(script);
        ArmyTests.add(script);
        IntegrationTests.add(script);
        BetaTests.add(script);
        MonsterTests.add(script);
        if (CompatManager.has("weapon_profiles")) BetterCombatTests.add(script);
        if (CompatManager.has("spell_casting")) SpellTests.add(script);
        EpicTests.add(script);
    }

    @SubscribeEvent public static void begin(net.neoforged.neoforge.event.tick.ServerTickEvent.Pre e) { if (script != null && !over) Bench.begin(); }
    @SubscribeEvent public static void tick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post e) {
        if (script == null || over) return;
        for (var g : GUESTS) if (!g.hasDisconnected()) { g.connection.chunkSender.onChunkBatchReceivedByClient(64); if (server.getTickCount() % 10 == 0) g.serverLevel().getChunkSource().move(g); }
        Bench.finish();
        if (mode().equals("scenes") || mode().endsWith("_rehearsal")) for (Runnable r; (r = ClientScenes.CLIENT.poll()) != null; ) r.run();
        // With hundreds of mods a new place takes a while until things live there. The clock of a test starts after that.
        if (waiting != null && patience-- > 0) {
            for (int dx : new int[]{-40, 40}) for (int dz : new int[]{-40, 40}) if (!level.isPositionEntityTicking(waiting.offset(dx, 0, dz))) return;
            waiting = null;
        }
        if (!script.tick()) return;
        over = true;
        script.print("RESULT " + script.passes + " passed, " + script.failures + " failed");
        if (mode().equals("crash_write") || mode().equals("travel_write")) Runtime.getRuntime().halt(137);
        if (mode().equals("persist_write")) {
            server.saveEverything(false, true, true);
            script.print("SAVED");
            Runtime.getRuntime().halt(137); // no orderly shutdown
        }
        try { Files.write(Path.of("bannerhost-test-report.txt"), script.results); } catch (java.io.IOException x) { x.printStackTrace(); }
        if (CLIENT_MODES.contains(mode())) ClientScenes.finished = true; else server.halt(false);
    }

    // ---- helpers ----

    /** A fresh patch of flat ground, far from the others and kept loaded. */
    static BlockPos waiting; private static int patience;
    static BlockPos nextSite() {
        var all = new ArrayList<Entity>(); level.getAllEntities().forEach(all::add);
        for (var e : all) if (e != null && !(e instanceof ServerPlayer)) e.discard();
        HITS.clear();
        Allegiance.clear();
        int x = 200 * ++site;
        for (int cx = (x >> 4) - 3; cx <= (x >> 4) + 3; cx++) for (int cz = -3; cz <= 3; cz++) level.setChunkForced(cx, cz, true);
        int old = 200 * (site - 3); // the places before are not needed any more
        if (old > 0) for (int cx = (old >> 4) - 3; cx <= (old >> 4) + 3; cx++) for (int cz = -3; cz <= 3; cz++) level.setChunkForced(cx, cz, false);
        level.getChunkAt(new BlockPos(x, 0, 0));
        patience = 1200;
        return waiting = new BlockPos(x, level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, 0), 0);
    }

    static ResourceLocation cls(String s) { return ResourceLocation.parse(s.contains(":") ? s : "bannerhost_tests:" + s); }
    static ItemStack item(String id) { return id == null ? ItemStack.EMPTY : new ItemStack(Objects.requireNonNull(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)))); }

    static Soldier soldier(BlockPos at, double dx, double dz, String faction, String type, String main, String off) {
        var s = Bannerhost.SOLDIER.get().create(level);
        s.moveTo(at.getX() + 0.5 + dx, at.getY(), at.getZ() + 0.5 + dz, 0, 0);
        s.standing.owner = UUID.nameUUIDFromBytes(("owner of " + faction).getBytes()); // never online
        s.standing.faction = faction;
        s.setIntendedClass(cls(type));
        s.setItemSlot(EquipmentSlot.MAINHAND, item(main));
        s.setItemSlot(EquipmentSlot.OFFHAND, item(off));
        level.addFreshEntity(s);
        return s;
    }

    /** A hostile target that stands still, wears nothing and survives. */
    static Monster dummy(BlockPos at, double dx, double dz) {
        var m = TestMonsters.DUMMY.get().create(level);
        m.moveTo(at.getX() + 0.5 + dx, at.getY(), at.getZ() + 0.5 + dz, 180, 0);
        m.setNoAi(true);
        m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        m.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        m.setHealth(1000);
        m.setPersistenceRequired();
        level.addFreshEntity(m);
        return m;
    }

    static void hold(LivingEntity e) { e.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0); e.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1); }
    static List<Hit> hits(Entity by, Entity to) { return HITS.stream().filter(h -> (by == null || h.by == by) && (to == null || h.to == to)).toList(); }
    static float sum(List<Hit> l) { float f = 0; for (var h : l) f += h.amount; return f; }
    static MeleeAction melee(Soldier s) { return (MeleeAction) s.controller.actions().stream().filter(a -> a instanceof MeleeAction).findFirst().orElseThrow(); }
    static boolean near(double a, double b, double tolerance) { return Math.abs(a - b) <= tolerance; }

    static EmbeddedChannel channel;
    /** Players without a client. Their chunks are confirmed and they count as moving, otherwise the server would not show them any creature. */
    private static final Set<ServerPlayer> GUESTS = Collections.newSetFromMap(new WeakHashMap<>());
    static ServerPlayer join(String name, BlockPos at) {
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name), false);
        var p = new ServerPlayer(server, level, cookie.gameProfile(), cookie.clientInformation());
        var c = new Connection(PacketFlow.SERVERBOUND);
        channel = new EmbeddedChannel(c);
        // This client knows every mod's packets, like a real one with the same mods.
        net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(c);
        server.getPlayerList().placeNewPlayer(c, p, cookie);
        GUESTS.add(p);
        p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        p.teleportTo(level, at.getX(), at.getY(), at.getZ(), 0, 0);
        level.getChunkSource().move(p); // real clients cause this by moving
        return p;
    }
    /** Packets sent to the fake client, bundles opened. */
    static List<Object> sent() {
        var out = new ArrayList<Object>();
        for (Object o; (o = channel.readOutbound()) != null; )
            if (o instanceof ClientboundBundlePacket b) b.subPackets().forEach(out::add); else out.add(o);
        return out;
    }

    // ---- core, runs in every profile ----

    static Soldier a, b, c, d; static Monster m; static BlockPos at; static ServerPlayer player; static float before;

    static void smoke() {
        isolation();
        script.section("smoke").run(() -> { at = nextSite(); a = soldier(at, 0, 0, "t:red", "bannerhost:militia", "minecraft:iron_sword", null); m = dummy(at, 0, 2); })
                .until(100, () -> !hits(a, m).isEmpty()).check("a soldier fights", () -> !hits(a, m).isEmpty(), () -> hits(a, m).size() + " hits");
    }

    static void isolation() {
        script.section("isolation").check("the soldier knows Spell Engine only when its module is on", () ->
                Arrays.stream(com.kuroneko87.bannerhost.soldier.Soldier.class.getInterfaces()).anyMatch(i -> i.getName().startsWith("net.spell_engine")) == CompatManager.has("spell_casting"),
                () -> Arrays.stream(com.kuroneko87.bannerhost.soldier.Soldier.class.getInterfaces()).map(Class::getName).toList());
    }

    static void core() {
        isolation();
        script.section("numbers").run(() -> {
            at = nextSite();
            a = soldier(at, 0, 0, "t:red", "bannerhost:man_at_arms", "minecraft:iron_sword", null);
            int i = 0;
            for (var p : List.of("helmet", "chestplate", "leggings", "boots")) a.setItemSlot(List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET).get(i++), item("minecraft:iron_" + p));
        }).pause(3)
          .check("iron sword gives a player's 6 attack, nothing added by class", () -> near(a.getAttributeValue(Attributes.ATTACK_DAMAGE), 6, 0.01) || a.getAttribute(Attributes.ATTACK_DAMAGE).getModifiers().stream().allMatch(x -> !x.id().getNamespace().equals("bannerhost") && !x.id().getNamespace().equals("minecraft") /* a set bonus of the pack */ || Arrays.stream(EquipmentSlot.values()).anyMatch(e -> com.kuroneko87.bannerhost.combat.Wielding.modifiers(a.getItemBySlot(e), e).get(Attributes.ATTACK_DAMAGE).stream().anyMatch(y -> y.id().equals(x.id())))),
                  () -> a.getAttributeValue(Attributes.ATTACK_DAMAGE) + " from " + a.getAttribute(Attributes.ATTACK_DAMAGE).getModifiers())
          .check("attack speed 1.6 like a player", () -> near(a.getAttributeValue(Attributes.ATTACK_SPEED), 1.6, 0.01), () -> a.getAttributeValue(Attributes.ATTACK_SPEED))
          .check("full iron gives 15 armour", () -> a.getArmorValue() == 15, () -> a.getArmorValue())
          .check("class bonus: 25 health", () -> a.getMaxHealth() == 25, () -> a.getMaxHealth());

        script.section("melee").run(() -> {
            at = nextSite();
            a = soldier(at, 0, 0, "t:red", "bannerhost:militia", "minecraft:iron_sword", null); hold(a);
            m = dummy(at, 0, 2);
        }).pause(100)
          .check("hits land", () -> hits(a, m).size() >= 5, () -> hits(a, m).size() + " in 100 ticks")
          .check("weapon wears out", () -> a.getMainHandItem().getDamageValue() == hits(a, m).size(), () -> a.getMainHandItem().getDamageValue() + " durability for " + hits(a, m).size() + " hits")
          .check("swing rate follows attack speed", () -> { var h = hits(a, m); return near((h.get(h.size() - 1).time() - h.get(0).time()) / (double) (h.size() - 1), 20 / 1.6, 1.6); },
                  () -> { var h = hits(a, m); return (h.get(h.size() - 1).time() - h.get(0).time()) / (double) (h.size() - 1) + " ticks apart, player 12.5"; })
          .run(() -> { HITS.clear(); a.getMainHandItem().enchant(level.registryAccess().holderOrThrow(Enchantments.SHARPNESS), 5); })
          .pause(60).check("Sharpness V adds 3", () -> near(hits(a, m).get(0).amount(), 9, 0.6) || CompatManager.has("weapon_profiles"), () -> hits(a, m).get(0).amount());

        script.section("standalone spear").run(() -> {
            at = nextSite();
            a = soldier(at, 0, 0, "t:red", "bannerhost:spearman", "minecraft:iron_sword", null); hold(a);
            m = dummy(at, 0, 4.2);
        }).pause(60).check("a sword cannot reach 4.2 blocks", () -> hits(a, m).isEmpty(), () -> hits(a, m).size() + " hits, gap " + MeleeAction.gap(a, m))
          .run(() -> a.setItemSlot(EquipmentSlot.MAINHAND, item("bannerhost:iron_pike")))
          .pause(80).check("a pike can", () -> !hits(a, m).isEmpty(), () -> hits(a, m).size() + " hits, range " + WeaponProfiles.of(a.getMainHandItem(), a).range() + " from " + WeaponProfiles.of(a.getMainHandItem(), a).source());

        script.section("shield").run(() -> {
            at = nextSite();
            a = soldier(at, 0, 0, "t:red", "bannerhost:militia", null, "minecraft:shield"); hold(a);
            m = dummy(at, 0, 5);
        }).until(100, () -> a.getTarget() != null).pause(10).check("raised between attacks", () -> a.isBlocking(), () -> "blocking " + a.isBlocking())
          .run(() -> { var arrow = new Arrow(level, m, new ItemStack(Items.ARROW), null); arrow.setPos(a.getX(), a.getEyeY() - 0.2, a.getZ() + 3); arrow.shoot(0, 0, -1, 2, 0); level.addFreshEntity(arrow); })
          .pause(20).check("stops an arrow", () -> hits(null, a).isEmpty(), () -> "damage " + sum(hits(null, a)));

        script.section("allegiance").run(() -> {
            at = nextSite();
            Allegiance.setDiplomacy("t:red", "t:blue", Stance.ENEMY);
            a = soldier(at, 0, 0, "t:red", "bannerhost:militia", "minecraft:iron_sword", null);
            b = soldier(at, 0, 3, "t:blue", "bannerhost:militia", "minecraft:iron_sword", null);
        }).pause(80).check("enemies fight although both owners are offline", () -> !hits(a, b).isEmpty() && !hits(b, a).isEmpty(), () -> hits(a, b).size() + " and " + hits(b, a).size() + " hits")
          .run(() -> {
            at = nextSite();
            a = soldier(at, 0, 0, "t:red", "bannerhost:militia", "minecraft:iron_sword", null);
            b = soldier(at, 0, 3, "t:green", "bannerhost:militia", "minecraft:iron_sword", null);
        }).pause(80).check("neutral armies leave each other alone", () -> HITS.isEmpty(), () -> HITS.size() + " hits")
          .run(() -> { b.hurt(level.damageSources().mobAttack(a), 1); })
          .check("a neutral cannot be hurt without cause", () -> HITS.isEmpty(), () -> HITS.size())
          .run(() -> { player = join("Tester", at); player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); }).pause(70).run(() -> a.hurt(level.damageSources().playerAttack(player), 1))
          .pause(40).check("a struck soldier retaliates against that player", () -> !hits(a, player).isEmpty(), () -> hits(a, player).size() + " hits")
          .check("his neutral neighbour does not join in", () -> hits(b, player).isEmpty(), () -> hits(b, player).size())
          .run(() -> { server.getPlayerList().remove(player); at = nextSite(); player = join("Owner", at); player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
              a = soldier(at, 0, 2, null, "bannerhost:militia", "minecraft:iron_sword", null); a.standing.faction = null; a.standing.owner = player.getUUID(); a.hurt(level.damageSources().playerAttack(player), 5); })
          .check("an owner cannot hurt his own soldier", () -> hits(player, a).isEmpty(), () -> hits(player, a).size())
          .run(() -> { player.getInventory(); server.getPlayerList().remove(player);
              at = nextSite(); a = soldier(at, 0, 0, "t:red", "bannerhost:militia", null, null); b = soldier(at, 0, 3, "t:red", "bannerhost:militia", null, null); m = dummy(at, 0, 6); hold(a); hold(b);
              var arrow = new Arrow(level, a, new ItemStack(Items.ARROW), null); arrow.setPos(a.getX(), a.getEyeY() - 0.4, a.getZ() + 1); arrow.shoot(0, 0.02, 1, 2.5F, 0); level.addFreshEntity(arrow); })
          .pause(20).check("an arrow passes an ally and hits the enemy behind", () -> hits(a, b).isEmpty() && hits(a, m).stream().anyMatch(h -> h.type().equals("arrow")), () -> hits(a, b).size() + " on ally, " + hits(a, m).size() + " on enemy")
          .run(() -> { at = nextSite(); m = dummy(at, 0, 4); m.setNoAi(false); a = soldier(at, 0, 0, "t:red", "bannerhost:militia", "minecraft:iron_sword", null); a.setTarget(null); a.hurt(level.damageSources().mobAttack(m), 1); })
          .check("retaliates against a monster at once", () -> a.getTarget() == m, () -> a.getTarget());

        script.section("bow and melee share the hands").run(() -> { at = nextSite(); a = soldier(at, 0, 0, "t:red", "bannerhost:militia", "minecraft:bow", null); hold(a); m = dummy(at, 0, 12); })
          .pause(120).check("shoots", () -> hits(a, m).size() >= 2, () -> hits(a, m).size() + " arrows hit")
          .run(() -> { b = soldier(at, 0, 5, "t:red", "bannerhost:militia", null, null); hold(b); b.setTarget(null); HITS.clear(); })
          .pause(80).check("holds fire while an ally stands in the way", () -> hits(a, null).size() <= 1, () -> hits(a, null).size() + " after ally stepped in");

        classes();
        saving();
    }

    static Path pack() { return server.getWorldPath(net.minecraft.world.level.storage.LevelResource.DATAPACK_DIR).resolve("bhtest"); }
    static java.util.concurrent.CompletableFuture<Void> reload;
    static void write(String name, String json) throws Exception {
        var f = pack().resolve("data/reloadtest/military_class/" + name + ".json");
        Files.createDirectories(f.getParent());
        Files.writeString(pack().resolve("pack.mcmeta"), "{\"pack\":{\"description\":\"x\",\"pack_format\":15}}");
        Files.writeString(f, json);
    }
    static void reload() {
        var repo = server.getPackRepository(); repo.reload();
        var ids = new ArrayList<>(repo.getSelectedIds()); if (!ids.contains("file/bhtest")) ids.add("file/bhtest");
        reload = server.reloadResources(ids);
    }
    static int gen;

    static void classes() {
        script.section("classes").run(() -> { at = nextSite(); write("elite", "{\"schema\":1,\"attributes\":{\"minecraft:generic.max_health\":20}}"); reload(); })
          .until(2400, () -> reload.isDone()).pause(3)
          .run(() -> a = soldier(at, 0, 0, "t:red", "reloadtest:elite", null, null)).pause(2)
          .check("a datapack class loads", () -> a.getMaxHealth() == 40, () -> a.getMaxHealth())
          .run(() -> { write("elite", "{\"schema\":1,\"attributes\":{\"minecraft:generic.max_health\":10}}"); reload(); }).until(2400, () -> reload.isDone()).pause(3).pause(3)
          .check("/reload changes living soldiers", () -> a.getMaxHealth() == 30, () -> a.getMaxHealth())
          .run(() -> { write("elite", "{\"schema\":1,\"attributes\":{\"minecraft:generic.max_health\":\"lots\"}}"); reload(); }).until(2400, () -> reload.isDone()).pause(3).pause(3)
          .check("a broken file keeps the last good version", () -> a.getMaxHealth() == 30 && a.activeClass().getPath().equals("elite"), () -> a.getMaxHealth() + ", " + ClassRegistry.lastErrors)
          .run(() -> { write("elite", "{\"schema\":1,\"fallback\":\"reloadtest:other\"}"); write("other", "{\"schema\":1,\"fallback\":\"reloadtest:elite\"}"); reload(); }).until(2400, () -> reload.isDone()).pause(3)
          .check("a fallback loop is refused", () -> ClassRegistry.lastErrors.stream().anyMatch(x -> x.contains("loops")), () -> ClassRegistry.lastErrors)
          .run(() -> { a = soldier(at, 0, 0, "t:red", "needs_missing_mod", null, null); })
          .check("missing mod: acts as fallback, remembers its class", () -> a.activeClass().getPath().equals("man_at_arms") && a.intendedClass().getPath().equals("needs_missing_mod"), () -> a.activeClass() + " for " + a.intendedClass())
          .run(() -> a = soldier(at, 0, 0, "t:red", "fireballer", null, null))
          .check("a caster class follows the capability, not the mod", () -> a.activeClass().getPath().equals(CompatManager.has("spell_casting") ? "fireballer" : "man_at_arms"),
                  () -> a.activeClass() + ", spell_casting " + CompatManager.has("spell_casting"));
    }

    static void saving() {
        script.section("saving").run(() -> {
            at = nextSite();
            a = soldier(at, 0, 0, "t:red", "needs_missing_mod", "minecraft:iron_sword", null);
            a.experience = 42;
            var tag = a.saveWithoutId(new CompoundTag());
            var lost = new CompoundTag(); lost.putString("id", "gonemod:great_blade"); lost.putByte("Count", (byte) 1); lost.put("tag", new CompoundTag()); lost.getCompound("tag").putInt("Gems", 3);
            tag.getList("HandItems", Tag.TAG_COMPOUND).set(0, lost);
            a.discard();
            b = Bannerhost.SOLDIER.get().create(level); b.load(tag); level.addFreshEntity(b);
        }).pause(2)
          .check("identity, class and experience survive", () -> b.soldierId.equals(a.soldierId) && b.experience == 42 && b.intendedClass().getPath().equals("needs_missing_mod"), () -> b.intendedClass())
          .check("an item of a removed mod is kept as raw data", () -> {
              var i = b.saveWithoutId(new CompoundTag()).getList("HandItems", Tag.TAG_COMPOUND).getCompound(0);
              return b.getMainHandItem().isEmpty() && i.getString("id").equals("gonemod:great_blade") && i.getCompound("tag").getInt("Gems") == 3; },
              () -> b.saveWithoutId(new CompoundTag()).getList("HandItems", Tag.TAG_COMPOUND).get(0));
    }

    static final UUID KEEP = UUID.fromString("11111111-2222-3333-4444-555555555555");
    static void persistWrite() {
        script.section("forced stop").run(() -> { at = nextSite(); a = soldier(at, 0, 0, "t:red", "needs_missing_mod", "minecraft:diamond_sword", null); a.soldierId = KEEP; a.experience = 77; a.pack.addItem(new ItemStack(Items.BREAD, 5)); })
              .pause(5).check("written", () -> true, () -> a.blockPosition());
    }
    static void persistRead() {
        script.section("after a forced stop").pause(40).run(() -> { a = null; int n = 0; for (var e : level.getAllEntities()) if (e instanceof Soldier s && s.soldierId.equals(KEEP)) { a = s; n++; } gen = n; })
              .check("exactly one copy", () -> gen == 1, () -> gen)
              .check("complete", () -> a.experience == 77 && a.getMainHandItem().is(Items.DIAMOND_SWORD) && a.pack.countItem(Items.BREAD) == 5 && a.intendedClass().getPath().equals("needs_missing_mod") && a.standing.faction.equals("t:red"),
                      () -> a.experience + " xp, " + a.getMainHandItem() + ", " + a.standing.faction);
    }
}
