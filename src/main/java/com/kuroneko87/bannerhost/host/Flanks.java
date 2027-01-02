// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.host;

import com.kuroneko87.bannerhost.combat.Engagement;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * Squads on their way round an enemy. They keep their distance until most of every wing is in position and the front has met him, then
 * all of them attack at the same moment. Not saved: after a restart everybody simply follows his order.
 */
final class Flanks {
    private Flanks() {}
    private static final int PATIENCE = 400;

    private static final class Wing { final List<Soldier> men; final double dx, dz; Vec3 around = Vec3.ZERO; Wing(List<Soldier> men, double dx, double dz) { this.men = new ArrayList<>(men); this.dx = dx; this.dz = dz; } }
    private record Plan(LivingEntity foe, List<Wing> wings, List<Soldier> front, long until) {}
    private static final List<Plan> PLANS = new ArrayList<>();
    static void clear() { PLANS.clear(); }

    /** @param wings the soldiers of each wing. One alone takes the side it is closer to, several take turns. */
    static void begin(Vec3 from, LivingEntity foe, List<Soldier> front, List<List<Soldier>> wings) {
        double x = foe.getX() - from.x, z = foe.getZ() - from.z, d = Math.max(0.01, Math.sqrt(x * x + z * z));
        x /= d; z /= d;
        var plan = new Plan(foe, new ArrayList<>(), new ArrayList<>(front), foe.level().getGameTime() + PATIENCE);
        int side = 0;
        for (var men : wings) {
            if (side == 0) { double s = 0; for (var m : men) s += (m.getX() - foe.getX()) * -z + (m.getZ() - foe.getZ()) * x; side = s < 0 ? -1 : 1; } else side = -side;
            // To the side and a little behind him.
            double a = -z * side * 0.87 + x * 0.5, b = x * side * 0.87 + z * 0.5;
            plan.wings.add(new Wing(men, a, b));
        }
        plan.wings.forEach(w -> send(plan, w));
        PLANS.add(plan);
    }

    private static void send(Plan p, Wing w) {
        double far = 13 + p.foe.getBbWidth();
        w.around = p.foe.position();
        var mid = BlockPos.containing(p.foe.getX() + w.dx * far, p.foe.getY() + 0.1, p.foe.getZ() + w.dz * far);
        for (int i = 0; i < w.men.size(); i++) w.men.get(i).goRound(p.foe, Vec3.atBottomCenterOf(Places.around(p.foe.level(), mid, i)));
    }

    static void tick() {
        for (var i = PLANS.iterator(); i.hasNext(); ) {
            var p = i.next();
            // Whoever got another order or had to defend himself is no longer part of it.
            for (var w : p.wings) w.men.removeIf(s -> !s.isAlive() || s.isRemoved() || s.goingRoundWhom() != p.foe);
            p.wings.removeIf(w -> w.men.isEmpty());
            if (p.wings.isEmpty()) { i.remove(); continue; }
            // Those in front first have to draw his attention.
            p.front.removeIf(s -> !s.isAlive() || s.focus() != p.foe);
            boolean ready = p.front.isEmpty() || p.front.stream().anyMatch(s -> s.distanceToSqr(p.foe) < (s.fightsAs() == Engagement.Kind.MELEE ? 25 : 400));
            for (var w : p.wings) {
                if (w.around.distanceToSqr(p.foe.position()) > 16) send(p, w);
                ready &= w.men.stream().filter(s -> s.distanceToSqr(s.goingRound()) < 12).count() * 3 >= w.men.size() * 2L;
            }
            if (!ready && p.foe.isAlive() && p.foe.level().getGameTime() < p.until) continue;
            if (p.foe.isAlive()) for (var w : p.wings) Battles.flanked(w.men);
            for (var w : p.wings) for (var s : w.men) s.attack(p.foe);
            i.remove();
        }
    }
}
