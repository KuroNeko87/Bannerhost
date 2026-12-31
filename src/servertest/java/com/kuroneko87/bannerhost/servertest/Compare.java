// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.host.Order;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.lang.management.ManagementFactory;
import java.util.*;

import static com.kuroneko87.bannerhost.servertest.ServerTests.*;

/**
 * Measures for a comparison of two versions, run by tools/compare.py, which also explains the method. Uses nothing that
 * older versions do not have, because this file is copied into them.
 */
final class Compare {
    private Compare() {}
    private static final com.sun.management.ThreadMXBean CPU = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
    private static final List<Long> tick = new ArrayList<>(), command = new ArrayList<>(); private static long begun, asked, bytes, all; private static boolean on; static double sink;

    static void before(ServerTickEvent.Pre e) { if (on) { bytes = CPU.getCurrentThreadAllocatedBytes(); begun = CPU.getCurrentThreadCpuTime(); } }
    static void ours(ServerTickEvent.Post e) { if (on) asked = CPU.getCurrentThreadCpuTime(); }
    static void after(ServerTickEvent.Post e) { if (on && begun != 0) { long now = CPU.getCurrentThreadCpuTime(); command.add(now - asked); tick.add(now - begun); all += CPU.getCurrentThreadAllocatedBytes() - bytes; } }

    /** Always the same work: how fast this computer is at this moment. */
    private static long yardstick() {
        long best = Long.MAX_VALUE;
        for (int k = 0; k < 7; k++) { long a = CPU.getCurrentThreadCpuTime(); var m = new HashMap<Integer, Double>(); double x = 1; for (int i = 0; i < 60000; i++) { x = Math.sqrt(x * 1.7 + i); m.merge(i * 31 % 4096, x, Double::sum); } sink += m.size() + x; best = Math.min(best, CPU.getCurrentThreadCpuTime() - a); }
        return best;
    }
    private static double median(List<Long> l) { var x = l.stream().mapToLong(Long::longValue).sorted().toArray(); return x[x.length / 2] / 1000.0; }

    static void add(Script t) {
        t.section("compare").run(() -> { NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Compare::before); NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, Compare::ours); NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Compare::after); });
        for (int n : new int[]{100, 200}) {
            t.run(() -> {
                at = nextSite(); level.random.setSeed(42); HostTests.p = HostTests.enter("Drill" + n, 0); var me = HostTests.p.getUUID();
                for (int i = 0; i < n; i++) { var s = soldier(at, (i % 25 - 12) * 1.5, -4 - i / 25 * 1.5, "x", "bannerhost:militia", "minecraft:iron_sword", null); s.standing.faction = null; s.standing.owner = me; s.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000); s.setHealth(1000); }
            }).pause(5).run(() -> {
                var me = HostTests.p.getUUID(); int i = 0; var o = Order.follow(me); var men = HostTests.army(HostTests.p); int squads = n / 25;
                for (var s : men) HostTests.host().entry(s.soldierId).squad = i++ % squads + 1;
                for (int q = 1; q <= squads; q++) HostTests.host().squad(me, q).order = o;
                for (var s : men) s.command(o);
            }).pause(400); // everybody in place, the code compiled
            for (int block = 0; block < 6; block++) for (boolean march : new boolean[]{false, true}) {
                int number = block; var yard = new long[1];
                t.pause(40).run(() -> { System.gc(); yard[0] = yardstick(); tick.clear(); command.clear(); all = begun = 0; on = true; });
                for (int i = 0; i < 120; i++) { if (march) { double by = number % 2 == 0 ? 0.2 : -0.2; t.run(() -> SquadTests.step(0, by)); } t.pause(1); }
                t.run(() -> { on = false; System.out.printf(Locale.ROOT, "[COMPARE] %d %s|%d|%.1f|%.1f|%.1f|%d%n", n, march ? "marching" : "standing", number, median(tick), median(command), (yard[0] + yardstick()) / 2000.0, all / Math.max(1, tick.size())); });
            }
            t.run(() -> { for (var s : HostTests.army(HostTests.p)) s.discard(); HostTests.leave(HostTests.p); }).pause(20);
        }
    }
}
