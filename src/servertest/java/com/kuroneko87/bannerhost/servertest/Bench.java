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
    static void begin() { start = System.nanoTime(); }
    static void finish() { if (on) times.add(System.nanoTime() - start); }

    private static double baseline;
    private static String stats() {
        var l = times.stream().mapToDouble(t -> t / 1e6).sorted().toArray();
        double avg = Arrays.stream(l).average().orElse(0);
        return String.format(Locale.ROOT, "average %.2f ms, p95 %.2f, p99 %.2f, worst %.2f", avg, l[(int) (l.length * .95)], l[(int) (l.length * .99)], l[l.length - 1]);
    }
    private static double avg() { return times.stream().mapToDouble(t -> t / 1e6).average().orElse(0); }

    private static void scene(Script t, String name, int warm, Script.Act setup) {
        t.run(setup).pause(warm).run(() -> { times.clear(); on = true; }).pause(400).run(() -> { on = false; if (name.equals("empty")) baseline = avg(); })
         .note(() -> name + ": " + stats() + String.format(Locale.ROOT, ", above empty %.2f ms", avg() - baseline));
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
