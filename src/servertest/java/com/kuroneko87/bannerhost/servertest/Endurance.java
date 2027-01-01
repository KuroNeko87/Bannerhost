// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.host.*;
import com.kuroneko87.bannerhost.military.Formation;
import com.kuroneko87.bannerhost.soldier.Soldier;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

import java.lang.ref.WeakReference;
import java.nio.file.*;
import java.util.*;

import static com.kuroneko87.bannerhost.servertest.ServerTests.*;

/**
 * As many soldiers as one player may have, at war for an hour of real time: -Dbannerhost.minutes=60. Memory is read after a garbage collection every five minutes.
 * Everybody who has left the world is watched by weak references, so that whoever is still held somewhere shows.
 */
@net.neoforged.fml.common.EventBusSubscriber(modid = "bannerhost_tests")
final class Endurance {
    private Endurance() {}
    private static final int MOST = 100, MINUTE = 1200;
    private static boolean running; private static ServerPlayer p, guest; private static BlockPos home; private static long begun, tickBegun; private static int recruits, minute, fewest = MOST, missing;
    private static final Map<EmbeddedChannel, Boolean> LINES = new IdentityHashMap<>();
    private record Seen(WeakReference<Entity> who, long[] gone) {}
    private static final List<Seen> SEEN = new ArrayList<>(); private static final List<double[]> HEAP = new ArrayList<>(); private static final List<Double> P99 = new ArrayList<>();

    @SubscribeEvent public static void joined(EntityJoinLevelEvent e) { if (running && !e.getLevel().isClientSide && (e.getEntity() instanceof Soldier || e.getEntity() instanceof ServerPlayer)) SEEN.add(new Seen(new WeakReference<>(e.getEntity()), new long[]{0})); }

    private static int slain, fallen, journeys;
    @SubscribeEvent public static void died(net.neoforged.neoforge.event.entity.living.LivingDeathEvent e) { if (!running || e.getEntity().level().isClientSide) return; if (e.getEntity() instanceof Soldier) { if (e.getSource().getEntity() != null) fallen++; } else if (e.getEntity() instanceof net.minecraft.world.entity.monster.Enemy) slain++; }

    private static List<Soldier> men() { return HostStore.get().loaded().stream().filter(s -> s.isAlive() && p.getUUID().equals(s.standing.owner)).toList(); }
    private static ServerPlayer enter(String name) { var x = HostTests.enter(name, 0); LINES.put(channel, true); return x; }
    private static void drain() { for (var c : LINES.keySet()) for (Object o; (o = c.readOutbound()) != null; ) ReferenceCountUtil.release(o); }
    private static void stand(double x, double z) { var y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int) x, (int) z); p.moveTo(x, y, z, p.getYRot(), 0); level.getChunkSource().move(p); }
    private static void select() { Command.selectNone(p); for (int n = 1; n <= 5; n++) Command.select(p, n); }

    /** Fills the ranks. New people come in as the board would send them: a new person with a new entry. */
    private static void fill() {
        var host = HostStore.get(); long alive = host.owned(p.getUUID()); fewest = (int) Math.min(fewest, alive);
        String[][] kit = {{"man_at_arms", "iron_sword", "shield"}, {"militia", "iron_sword", null}, {"archer", "bow", null}, {"militia", "stone_sword", "shield"}};
        for (; alive < MOST; alive++) {
            var k = kit[recruits % kit.length]; var s = soldier(p.blockPosition(), recruits % 10 - 5, -3 - recruits / 10 % 6, "x", "bannerhost:" + k[0], "minecraft:" + k[1], k[2] == null ? null : "minecraft:" + k[2]);
            s.standing.faction = null; s.standing.owner = p.getUUID(); s.receive(item("minecraft:bread")); s.command(Order.follow(p.getUUID()));
            recruits++;
        }
    }
    /** He is on the roster from his first tick on. */
    private static void sort() { var host = HostStore.get(); for (var s : men()) { var x = host.entry(s.soldierId); if (x == null || x.squad > 0) continue;
        int[] size = new int[6]; for (var e : host.roster()) if (e.alive() && p.getUUID().equals(e.standing.owner) && e.squad > 0) size[e.squad]++;
        int least = 1; for (int n = 2; n <= 5; n++) if (size[n] < size[least]) least = n; Command.assign(p, host, List.of(x), least); } }
    private static void horde(int n, EntityType<?>... kinds) { for (int i = 0; i < n; i++) { var e = (Mob) kinds[i % kinds.length].create(level); double x = p.getX() - n / 4.0 + i % (n / 2), z = p.getZ() + 22 + i / (n / 2) * 2; e.moveTo(x, p.getY(), z, 180, 0); e.setPersistenceRequired(); if (e instanceof AbstractSkeleton) e.setItemSlot(EquipmentSlot.MAINHAND, item("minecraft:bow")); e.setItemSlot(EquipmentSlot.HEAD, item("minecraft:leather_helmet")); level.addFreshEntity(e); } }
    private static List<Monster> foes() { return level.getEntitiesOfClass(Monster.class, new AABB(p.blockPosition()).inflate(64), LivingEntity::isAlive); }

    private static double heap() { for (int i = 0; i < 3; i++) System.gc(); var r = Runtime.getRuntime(); return (r.totalMemory() - r.freeMemory()) / 1048576.0; }
    private static long file() { server.saveEverything(true, true, true); try (var f = Files.walk(server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("data"))) { long n = 0; for (var x : f.filter(x -> x.getFileName().toString().contains("bannerhost")).toList()) n += Files.size(x); return n; } catch (java.io.IOException e) { return -1; } }

    private static String sample() {
        var stats = Bench.stats(); var l = Bench.times.stream().mapToDouble(t -> t / 1e6).sorted().toArray(); P99.add(l[(int) (l.length * .99)]);
        long size = file(); drain(); HITS.clear(); double h = heap(); double min = (System.nanoTime() - begun) / 6e10; HEAP.add(new double[]{min, h});
        long now = level.getGameTime(); int held = 0, bodies = 0; for (var i = SEEN.iterator(); i.hasNext(); ) { var s = i.next(); var e = s.who.get(); if (e == null) { i.remove(); continue; } if (!e.isRemoved()) continue; if (s.gone[0] == 0) s.gone[0] = now; bodies++; if (now - s.gone[0] > 4000) held++; }
        var host = HostStore.get(); long dead = host.roster().stream().filter(e -> !e.alive()).count(); kept = held;
        var out = String.format(Locale.ROOT, "minute %.1f: heap %.1f MB, %.2f ticks a second, tick %s | alive %d, recruited %d, enemies slain %d, fallen in battle %d, journeys %d, roster %d of whom gone %d, file %d bytes | bodies gone but in memory %d, for long %d", min, h, (now - tickBegun) / (min * 60), stats, host.owned(p.getUUID()), recruits, slain, fallen, journeys, host.roster().size(), dead, size, bodies, held);
        Bench.times.clear(); return out;
    }
    private static int kept;
    /** Megabytes an hour, by least squares over the second half and more. */
    private static double slope() { var l = HEAP.subList(Math.min(2, HEAP.size() - 1), HEAP.size()); double mx = l.stream().mapToDouble(a -> a[0]).average().orElse(0), my = l.stream().mapToDouble(a -> a[1]).average().orElse(0), a = 0, b = 0; for (var x : l) { a += (x[0] - mx) * (x[1] - my); b += (x[0] - mx) * (x[0] - mx); } return b == 0 ? 0 : a / b * 60; }

    static void add(Script t) {
        int minutes = Integer.getInteger("bannerhost.minutes", 60);
        t.section("endurance").run(() -> { home = at = nextSite(); }).run(() -> {
            p = enter("Marshal"); HostTests.p = p; }).pause(100).run(() -> { for (var f : level.getForcedChunks().toLongArray()) { var c = new net.minecraft.world.level.ChunkPos(f); level.setChunkForced(c.x, c.z, false); }
            running = true; fill();
        }).pause(20).run(Endurance::sort).pause(200).run(() -> { begun = System.nanoTime(); tickBegun = level.getGameTime(); Bench.times.clear(); Bench.on = true; }).pause(200).note(Endurance::sample);
        for (int m = 0; m < minutes; m++) minute(t, m);
        t.run(() -> { fill(); Bench.on = false; }).pause(20).run(Endurance::sort).pause(20)
         .check("the server kept its pace", () -> { double tps = (level.getGameTime() - tickBegun) / ((System.nanoTime() - begun) / 1e9); return tps > 19; }, () -> String.format(Locale.ROOT, "%.2f ticks a second", (level.getGameTime() - tickBegun) / ((System.nanoTime() - begun) / 1e9)))
         .check("99 of 100 ticks within 50 ms, all the time", () -> P99.stream().allMatch(x -> x < 50), () -> P99)
         .check("memory does not grow", () -> slope() < 15, () -> String.format(Locale.ROOT, "%.1f MB an hour, from %.1f to %.1f", slope(), HEAP.get(0)[1], HEAP.get(HEAP.size() - 1)[1]))
         .check("nobody who has gone is held in memory", () -> kept == 0, () -> kept)
         .check("nobody was lost: a hundred on the roster, a hundred in the world, all in squads", () -> { var h = HostStore.get(); return h.owned(p.getUUID()) == MOST && men().size() == MOST && men().stream().allMatch(s -> h.entry(s.soldierId).squad > 0) && missing == 0; }, () -> HostStore.get().owned(p.getUUID()) + " " + men().size() + ", missing after journeys " + missing)
         .check("the fallen do not fill the roster", () -> HostStore.get().roster().size() < MOST * 2, () -> HostStore.get().roster().size() + " entries for " + recruits + " recruits")
         .run(() -> { running = false; HostTests.leave(p); });
    }

    private static void minute(Script t, int m) {
        int[] left = {0};
        t.run(Endurance::fill).pause(20).run(() -> { minute = m; sort(); select(); Command.follow(p); if (m % 3 == 0) { guest = enter("Guest" + m % 7); line = channel; } });
        switch (m % 6) {
            case 0, 3 -> { // a battle, the first with a charge, the second with a retreat
                t.run(() -> { Command.formation(p, m % 6 == 0 ? Formation.LINE : Formation.SQUARE); Command.guard(p); horde(40, m % 6 == 0 ? new EntityType<?>[]{EntityType.ZOMBIE, EntityType.HUSK} : new EntityType<?>[]{EntityType.SKELETON, EntityType.ZOMBIE, EntityType.SPIDER}); });
                ticks(t, 200, k -> {}); t.run(() -> { select(); var f = foes(); if (!f.isEmpty()) { if (m % 12 == 0) Command.flank(p, f.get(0)); else Command.attack(p, f.get(0)); } });
                ticks(t, 400, k -> {}); if (m % 6 == 3) t.run(() -> { select(); Command.retreat(p); }); ticks(t, 200, k -> {}); t.run(() -> { select(); Command.regroup(p); }); ticks(t, 300, k -> {});
            }
            case 1 -> { double[] from = new double[2]; t.run(() -> { from[0] = p.getX(); from[1] = p.getZ(); }); ticks(t, 1000, k -> { double a = Math.min(k, 1000 - k) * 0.2; stand(from[0] + a, from[1]); if (k % 150 == 0) { select(); Command.formation(p, Formation.values()[k / 150 % Formation.values().length]); } }); ticks(t, 120, k -> {}); }
            case 2 -> { t.run(() -> { Command.formation(p, Formation.COLUMN); for (int n = 1; n <= 5; n++) { Command.selectNone(p); Command.select(p, n); var b = p.blockPosition(); HostStore.get().squad(p.getUUID(), n).route.clear(); Command.point(p, b.offset(-20 + n * 5, 0, 5)); Command.point(p, b.offset(-20 + n * 5, 0, 30)); Command.patrol(p); } }); ticks(t, 1100, k -> { if (k == 600) horde(10, EntityType.ZOMBIE); }); }
            case 4 -> { // far away, they fall asleep, and wake when he returns
                t.run(() -> { select(); Command.guard(p); }); ticks(t, 100, k -> {}); t.run(() -> { left[0] = (int) HostStore.get().owned(p.getUUID()); stand(home.getX() + 3000, home.getZ()); }); ticks(t, 600, k -> {}); t.run(() -> asleep = men().size()); t.run(() -> stand(home.getX(), home.getZ()));
                ticks(t, 400, k -> {}); t.run(() -> { missing += left[0] - men().size(); if (asleep == 0) journeys++; if (asleep > 0 || left[0] != men().size()) script.print("NOTE endurance | journey: " + left[0] + " before, awake while away " + asleep + ", back " + men().size()); });
            }
            default -> { t.run(() -> { select(); Command.garrison(p, p.blockPosition()); }); ticks(t, 500, k -> {}); t.run(() -> { horde(2, EntityType.RAVAGER); horde(16, EntityType.PILLAGER, EntityType.ZOMBIE); }); ticks(t, 600, k -> {}); }
        }
        // Whoever is left of the enemy goes, a few of one's own fall whatever happened, and everybody comes together at home.
        t.run(() -> { HITS.clear(); for (var f : foes()) f.discard(); var all = men(); for (int i = 0; i < Math.min(4, all.size()); i++) all.get((int) (level.random.nextFloat() * all.size())).hurt(level.damageSources().fellOutOfWorld(), 10000); if (guest != null) { HostTests.leave(guest); LINES.remove(line); channel = LINES.keySet().iterator().next(); guest = null; } stand(home.getX(), home.getZ()); });
        ticks(t, 20, k -> {});
        if (m % 5 == 4) t.note(Endurance::sample);
    }
    private static int asleep; private static EmbeddedChannel line;
    /** So many ticks, the players' lines emptied as a client would. */
    private static void ticks(Script t, int n, java.util.function.IntConsumer each) { for (int k = 0; k < n; k++) { int i = k; t.run(() -> { each.accept(i); if (i % 5 == 0) drain(); }).pause(1); } }
}
