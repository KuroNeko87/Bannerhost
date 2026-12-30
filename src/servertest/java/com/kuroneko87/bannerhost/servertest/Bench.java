// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.allegiance.*;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;

import java.util.*;

import static com.kuroneko87.bannerhost.servertest.ServerTests.*;

/** Whole server tick time, with and without soldiers, in the same place. */
final class Bench {
    private static long start; private static final List<Long> times = new ArrayList<>(); private static boolean on;
    private static final com.sun.management.ThreadMXBean THREADS = (com.sun.management.ThreadMXBean) java.lang.management.ManagementFactory.getThreadMXBean();
    private static long cpu, bytes, cpuAll, bytesAll;
    static void begin() { start = System.nanoTime(); if (on) { cpu = THREADS.getCurrentThreadCpuTime(); bytes = THREADS.getCurrentThreadAllocatedBytes(); } }
    static void finish() { if (on && cpu != 0) { times.add(System.nanoTime() - start); cpuAll += THREADS.getCurrentThreadCpuTime() - cpu; bytesAll += THREADS.getCurrentThreadAllocatedBytes() - bytes; } }

    // ---- what the command side costs, to compare the public API with ----

    private static void measure(Script t, String name, int ticks, Runnable every) {
        t.run(() -> { times.clear(); cpu = cpuAll = bytesAll = 0; on = true; });
        for (int i = 0; i < ticks; i++) { if (every != null) t.run(every::run); t.pause(1); }
        t.run(() -> on = false).note(() -> name + ": " + stats() + String.format(Locale.ROOT, ", cpu %.2f ms, allocated %.0f KB a tick", cpuAll / 1e6 / times.size(), bytesAll / 1024.0 / times.size()));
    }
    /** @param n soldiers of one player in up to eight squads */
    private static void army(int n, com.kuroneko87.bannerhost.host.Order o) {
        at = nextSite(); HostTests.p = HostTests.enter("Drill" + System.nanoTime() % 100000, 0); var me = HostTests.p.getUUID(); int w = 25;
        for (int i = 0; i < n; i++) { var s = soldier(at, (i % w - w / 2) * 1.5, -4 - i / w * 1.5, "x", "bannerhost:militia", "minecraft:iron_sword", null); s.standing.faction = null; s.standing.owner = me; tough(s); }
        order = o;
    }
    private static com.kuroneko87.bannerhost.host.Order order;
    private static void tough(LivingEntity s) { s.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000); s.setHealth(1000); }
    private static void enlist() {
        var me = HostTests.p.getUUID(); int i = 0; var all = HostTests.army(HostTests.p); int squads = Math.min(8, Math.max(1, all.size() / 25));
        for (var s : all) HostTests.host().entry(s.soldierId).squad = i++ % squads + 1;
        var o = order == null ? com.kuroneko87.bannerhost.host.Order.follow(me) : order;
        for (int q = 1; q <= squads; q++) HostTests.host().squad(me, q).order = o;
        for (var s : all) s.command(o);
    }
    static void baseline(Script t) {
        t.section("api baseline");
        t.run(() -> { at = nextSite(); spawn(100, "t:red", -12, "minecraft:iron_sword", true); spawn(100, "t:blue", 12, "minecraft:iron_sword", true); }).pause(400);
        t.run(() -> at = nextSite()).pause(60); measure(t, "empty", 300, null);
        for (int n : new int[]{50, 100, 200, 500}) {
            t.run(() -> army(n, null)).pause(5).run(Bench::enlist).pause(160); measure(t, n + " in formation, standing", 300, null);
            measure(t, n + " in formation, marching", 300, () -> SquadTests.step(0, 0.2));
            t.run(() -> com.kuroneko87.bannerhost.menu.ArmyMenu.open(HostTests.p)); measure(t, n + " standing, army screen open", 100, null);
            t.note(() -> { var b = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), level.registryAccess()); com.kuroneko87.bannerhost.menu.ArmyMenu.collect(HostTests.p).write(b); return n + " soldiers on the army screen: " + b.writerIndex() + " bytes each time something changes"; });
            t.run(() -> { HostTests.p.closeContainer(); com.kuroneko87.bannerhost.host.Command.garrison(HostTests.p, HostTests.p.blockPosition()); }); measure(t, n + " taking garrison posts", 200, null);
            t.run(() -> { for (var s : HostTests.army(HostTests.p)) s.discard(); HostTests.leave(HostTests.p); });
            t.run(() -> { at = nextSite(); Allegiance.setDiplomacy("t:red", "t:blue", Stance.ENEMY); spawn(n / 2, "t:red", -8, "minecraft:iron_sword", true); spawn(n / 2, "t:blue", 8, "minecraft:iron_sword", true); }).pause(60);
            measure(t, n / 2 + " fighting " + n / 2, 300, null);
            t.run(() -> { for (var s : List.copyOf(HostTests.host().loaded())) s.discard(); }).pause(20);
        }
        for (int n : new int[]{1000, 5000}) {
            t.run(() -> { HostTests.p = HostTests.enter("Clerk" + n, 0); unloaded(n); }).pause(20); measure(t, n + " soldiers on the roster, none loaded", 300, null);
            t.note(() -> {
                try {
                    var m = HostTests.host().getClass().getDeclaredMethod("write"); m.setAccessible(true); long a = System.nanoTime(); m.invoke(HostTests.host()); long b = System.nanoTime();
                    return n + " on the roster: saving takes " + (b - a) / 1000000 + " ms, " + java.nio.file.Files.size(server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("data/bannerhost.dat")) / 1024 + " KB";
                } catch (Exception e) { return "PROBLEM " + e; }
            }).run(() -> HostTests.leave(HostTests.p));
        }
    }
    /** Where the time goes with many soldiers in formation. Writes a recording next to the world. */
    static void profile(Script t) {
        var r = new jdk.jfr.Recording[1];
        t.section("profile").run(() -> army(500, null)).pause(5).run(Bench::enlist).pause(200).run(() -> { r[0] = new jdk.jfr.Recording(); r[0].enable("jdk.ExecutionSample").withPeriod(java.time.Duration.ofMillis(10)); r[0].enable("jdk.ObjectAllocationSample").with("throttle", "500/s"); r[0].start(); });
        measure(t, "500 in formation, standing", 400, null);
        t.run(() -> { r[0].stop(); try { r[0].dump(java.nio.file.Path.of("bench.jfr")); } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); } });
    }
    @SuppressWarnings("unchecked")
    private static void unloaded(int n) {
        try {
            var f = HostTests.host().getClass().getDeclaredField("roster"); f.setAccessible(true); var roster = (Map<UUID, com.kuroneko87.bannerhost.host.RosterEntry>) f.get(HostTests.host()); roster.clear();
            for (int i = 0; i < n; i++) { var e = new com.kuroneko87.bannerhost.host.RosterEntry(UUID.randomUUID()); e.standing.owner = HostTests.p.getUUID(); e.name = "Soldier " + i; e.type = "bannerhost:militia"; e.dimension = "minecraft:overworld";
                e.state = com.kuroneko87.bannerhost.host.RosterEntry.State.UNLOADED; e.squad = i % 8 + 1; e.health = e.maxHealth = 20; roster.put(e.id, e); }
            for (int q = 1; q <= 8; q++) { var s = HostTests.host().squad(HostTests.p.getUUID(), q); s.duty = com.kuroneko87.bannerhost.host.Squad.Duty.GARRISON; s.order = com.kuroneko87.bannerhost.host.Order.guard("minecraft:overworld", at); }
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }

    private static double baseline;
    private static String stats() {
        var l = times.stream().mapToDouble(t -> t / 1e6).sorted().toArray();
        double avg = Arrays.stream(l).average().orElse(0);
        return String.format(Locale.ROOT, "average %.2f ms, p95 %.2f, p99 %.2f, worst %.2f", avg, l[(int) (l.length * .95)], l[(int) (l.length * .99)], l[l.length - 1]);
    }
    private static double avg() { return times.stream().mapToDouble(t -> t / 1e6).average().orElse(0); }

    static void scene(Script t, String name, int warm, Script.Act setup) {
        t.run(setup).pause(warm).run(() -> { times.clear(); on = true; }).pause(400).run(() -> { on = false; if (name.equals("empty")) baseline = avg(); })
         .note(() -> name + ": " + stats() + String.format(Locale.ROOT, ", above empty %.2f ms", avg() - baseline));
    }

    /** The price of the extra goal: many monsters with nobody to fight, once with and once without it. */
    static void monsters(Script t) {
        t.section("bench monsters");
        scene(t, "warm-up", 200, () -> { at = nextSite(); horde(200); }); scene(t, "empty", 40, () -> at = nextSite());
        for (int soldiers : new int[]{0, 100}) for (boolean on : new boolean[]{false, true, true, false, false, true, true, false}) // balanced, so that drift cancels out
            scene(t, "200 zombies, " + soldiers + " soldiers out of reach, goal " + (on ? "on" : "off"), 100, () -> { at = nextSite(); ServerTests.tweak(com.kuroneko87.bannerhost.Config.MONSTERS, on); horde(200); for (int i = 0; i < soldiers; i++) soldier(at, 60 + i % 10, i / 10 * 1.5 - 8, null, "bannerhost:militia", null, null).setNoAi(true); });
        t.run(() -> ServerTests.tweak(com.kuroneko87.bannerhost.Config.MONSTERS, true));
    }
    private static void horde(int n) { for (int i = 0; i < n; i++) { var e = EntityType.ZOMBIE.create(level); e.moveTo(at.getX() - 30 + i % 20 * 1.5, at.getY(), at.getZ() - 8 + i / 20 * 1.5, 0, 0); e.setPersistenceRequired(); level.addFreshEntity(e); } }

    /** A hundred soldiers of one player in five squads, standing and behind him on the march, against the same hundred without squads. */
    static void squads(Script t) {
        t.section("bench squads");
        scene(t, "empty", 100, () -> at = nextSite());
        for (int round = 0; round < 2; round++) for (boolean squads : new boolean[]{false, true}) {
            String what = "100 " + (squads ? "in five squads" : "without squads");
            t.run(() -> {
                at = nextSite(); HostTests.p = HostTests.enter("Drill" + System.nanoTime() % 100000, 0);
                for (int i = 0; i < 100; i++) { var s = soldier(at, i % 10 - 5, -4 - i / 10, "x", "bannerhost:militia", "minecraft:iron_sword", null); s.standing.faction = null; s.standing.owner = HostTests.p.getUUID(); s.command(com.kuroneko87.bannerhost.host.Order.follow(HostTests.p.getUUID())); }
            }).pause(5);
            scene(t, what + ", standing", 200, () -> {
                int i = 0; var me = HostTests.p.getUUID();
                if (squads) { for (var s : HostTests.army(HostTests.p)) HostTests.host().entry(s.soldierId).squad = i++ / 20 + 1; for (int n = 1; n <= 5; n++) HostTests.host().squad(me, n).order = com.kuroneko87.bannerhost.host.Order.follow(me); }
            });
            t.note(() -> HostTests.army(HostTests.p).size() + " soldiers, " + HostTests.army(HostTests.p).stream().filter(s -> s.slot() != null).count() + " in ranks");
            t.run(() -> { times.clear(); on = true; });
            for (int i = 0; i < 300; i++) t.run(() -> SquadTests.step(0, 0.2)).pause(1);
            t.run(() -> on = false).note(() -> what + ", marching: " + stats() + String.format(Locale.ROOT, ", above empty %.2f ms", avg() - baseline)).run(() -> HostTests.leave(HostTests.p));
        }
    }

    static void add(Script t) {
        t.section("bench");
        scene(t, "warm-up", 200, () -> { at = nextSite(); spawn(100, "t:red", -12, "minecraft:iron_sword", true); });
        scene(t, "empty", 40, () -> at = nextSite());
        for (int n : new int[]{10, 25, 50, 100, 200}) {
            scene(t, n + " idle", 60, () -> { at = nextSite(); spawn(n, "t:red", 0, "minecraft:iron_sword", false); });
            scene(t, n + " marching", 20, () -> { at = nextSite(); for (var s : spawn(n, "t:red", -30, "minecraft:iron_sword", false)) s.command(com.kuroneko87.bannerhost.host.Order.guard("minecraft:overworld", s.blockPosition().offset(0, 0, 60))); });
            scene(t, n + " fighting " + n, 60, () -> { at = nextSite(); Allegiance.setDiplomacy("t:red", "t:blue", Stance.ENEMY); spawn(n, "t:red", -8, "minecraft:iron_sword", true); spawn(n, "t:blue", 8, "minecraft:iron_sword", true); });
            scene(t, n + " zombies fighting " + n + " iron golems, vanilla mobs", 60, () -> { at = nextSite(); vanilla(n); });
        }
    }

    private static List<Soldier> spawn(int n, String side, int z, String weapon, boolean tough) {
        var out = new ArrayList<Soldier>(); int w = (int) Math.ceil(Math.sqrt(n * 2));
        for (int i = 0; i < n; i++) { var s = soldier(at, (i % w - w / 2) * 1.5, z + (i / w) * 1.5 * Integer.signum(z == 0 ? 1 : z), side, "bannerhost:militia", weapon, null);
            if (tough) { s.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000); s.setHealth(1000); } out.add(s); }
        return out;
    }
    private static void vanilla(int n) {
        int w = (int) Math.ceil(Math.sqrt(n * 2));
        for (int i = 0; i < n; i++) for (var type : List.of(EntityType.ZOMBIE, EntityType.IRON_GOLEM)) { var e = (Mob) type.create(level); double z = (type == EntityType.ZOMBIE ? -8 : 8) + (i / w) * 1.5 * (type == EntityType.ZOMBIE ? -1 : 1);
            e.moveTo(at.getX() + (i % w - w / 2) * 1.5, at.getY(), at.getZ() + z, 0, 0); e.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000); e.setHealth(1000); e.setPersistenceRequired(); level.addFreshEntity(e); }
    }
}
