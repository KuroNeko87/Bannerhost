// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.host;

import com.kuroneko87.bannerhost.Config;
import com.kuroneko87.bannerhost.allegiance.Allegiance;
import com.kuroneko87.bannerhost.allegiance.Stance;
import com.kuroneko87.bannerhost.deed.Deeds;
import com.kuroneko87.bannerhost.item.HornCall;
import com.kuroneko87.bannerhost.military.MoraleRules;
import com.kuroneko87.bannerhost.soldier.Morale;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import javax.annotation.Nullable;

import java.util.*;

/** What deaths mean to those who see them, and when a fight has been won. */
public final class Battles {
    private Battles() {}
    private static final int OVER = 100;

    private static final class Battle { int kills, losses; float worth; long first = -1, last; final Set<UUID> men = new HashSet<>(); }
    private static final Map<UUID, Battle> BATTLES = new HashMap<>();
    /** When somebody's soldiers last fell back from an enemy, and last fell on one from the side. */
    private static final Map<UUID, Long> RETREATS = new HashMap<>(), FLANKS = new HashMap<>();
    /** A retreat belongs to a victory within five minutes, a flank attack to the battle that it opens or happens in. */
    private static final int AFTER = 6000, BEFORE = 600;
    static void clear() { BATTLES.clear(); RETREATS.clear(); FLANKS.clear(); }
    static void retreated(List<Soldier> men) { mark(RETREATS, men); }
    static void flanked(List<Soldier> men) { mark(FLANKS, men); }
    private static void mark(Map<UUID, Long> when, List<Soldier> men) { for (var s : men) if (s.standing.owner != null) when.put(s.standing.owner, s.getServer().overworld().getGameTime()); }

    /** @param by who gets the kill, if it was a soldier */
    public static void died(LivingEntity e, @Nullable Soldier by) {
        var host = HostStore.get(); if (host == null || e.level().isClientSide) return;
        var ev = MoraleRules.get().events(); double r = MoraleRules.get().around().range(); long now = e.level().getGameTime();
        if (by != null && by.isAlive() && Allegiance.stance(by, e) == Stance.ENEMY) {
            float worth = Math.min(1, Morale.weight(e));
            by.morale.change(ev.kill() * worth);
            for (var s : near(host, by, r)) if (s != by && Allegiance.stance(s, by) == Stance.ALLY) s.morale.change(ev.killNearby() * worth);
            if (by.standing.owner != null) { var b = BATTLES.computeIfAbsent(by.standing.owner, k -> new Battle()); b.kills++; b.worth += worth; if (b.first < 0) b.first = now; b.last = now; b.men.add(by.soldierId); }
        }
        if (e instanceof Soldier dead) {
            for (var s : near(host, dead, r)) if (s != dead && Allegiance.stance(s, dead) == Stance.ALLY) s.morale.change(ev.deathNearby());
            if (dead.standing.owner != null) { var b = BATTLES.computeIfAbsent(dead.standing.owner, k -> new Battle()); b.losses++; b.last = now; }
        }
        if (e instanceof Player p) for (var s : near(host, p, r * 2)) if (p.getUUID().equals(s.standing.owner)) s.morale.change(ev.leaderDeath());
    }
    private static List<Soldier> near(HostStore host, LivingEntity at, double r) { return host.loaded().stream().filter(s -> s.level() == at.level() && s.isAlive() && s.distanceToSqr(at) <= r * r).toList(); }

    static void tick(MinecraftServer server, HostStore host) {
        if (BATTLES.isEmpty() || server.getTickCount() % 20 != 0) return;
        long now = server.overworld().getGameTime();
        for (var i = BATTLES.entrySet().iterator(); i.hasNext(); ) {
            var x = i.next(); var b = x.getValue();
            var men = b.men.stream().map(host::live).filter(s -> s != null && s.isAlive()).toList();
            if (men.stream().anyMatch(s -> s.getTarget() != null || s.waitingFor() != null)) b.last = now;
            if (now - b.last < OVER) continue;
            i.remove();
            int least = Config.VICTORY.get();
            if (b.worth < (least == 0 ? Config.VICTORY.getDefault() : least) || b.losses * 2 >= b.worth) continue;
            deed(server, host, x.getKey(), b, men, now);
            if (least == 0) continue;
            for (var s : men) s.morale.change(MoraleRules.get().events().victory());
            var p = server.getPlayerList().getPlayer(x.getKey());
            if (p == null || men.stream().noneMatch(s -> s.level() == p.level() && s.distanceToSqr(p) < 64 * 64)) continue;
            HornCall.VICTORY.sound(p);
            p.displayClientMessage(b.losses == 0 ? Component.translatable("bannerhost.victory", b.kills) : Component.translatable("bannerhost.victory.losses", b.kills, b.losses), false);
        }
    }

    private static void deed(MinecraftServer server, HostStore host, UUID owner, Battle b, List<Soldier> men, long now) {
        var retreat = RETREATS.remove(owner); var flank = FLANKS.remove(owner); var p = server.getPlayerList().getPlayer(owner);
        if (p == null) return;
        double away = men.stream().filter(s -> s.level() == p.level()).mapToDouble(s -> s.distanceTo(p)).min().orElse(Double.MAX_VALUE);
        boolean garrison = !men.isEmpty() && men.stream().allMatch(s -> { var q = host.squadOf(s); return q != null && q.duty == Squad.Duty.GARRISON; });
        Deeds.BATTLE.get().trigger(p, new Deeds.Won(b.kills, b.losses, away, garrison, retreat != null && now - retreat <= AFTER, flank != null && flank >= b.first - BEFORE));
    }
}
