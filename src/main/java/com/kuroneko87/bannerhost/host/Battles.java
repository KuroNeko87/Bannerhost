// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.host;

import com.kuroneko87.bannerhost.Config;
import com.kuroneko87.bannerhost.allegiance.Allegiance;
import com.kuroneko87.bannerhost.allegiance.Stance;
import com.kuroneko87.bannerhost.api.unit.MoraleMember.Occasion;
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

    private static final class Battle { int kills, losses; float worth; long last; final Set<UUID> men = new HashSet<>(); }
    private static final Map<UUID, Battle> BATTLES = new HashMap<>();
    static void clear() { BATTLES.clear(); }

    /** @param killer whoever struck the last blow */
    public static void died(LivingEntity e, @Nullable net.minecraft.world.entity.Entity killer) {
        var host = HostStore.get(); if (host == null || e.level().isClientSide) return;
        var ev = MoraleRules.get().events(); double r = MoraleRules.get().around().range(); long now = e.level().getGameTime();
        var by = member(host, killer);
        if (by != null && by.isAlive() && Allegiance.stance(killer, e) == Stance.ENEMY) {
            float worth = Math.min(1, Morale.weight(e));
            by.feel(Occasion.KILL, ev.kill() * worth);
            for (var s : near(host, killer, r)) if (s != by && ally(s, by)) s.feel(Occasion.KILL_NEARBY, ev.killNearby() * worth);
            if (by.standing().owner != null) { var b = BATTLES.computeIfAbsent(by.standing().owner, k -> new Battle()); b.kills++; b.worth += worth; b.last = now; b.men.add(by.memberId()); }
        }
        var dead = member(host, e);
        if (dead != null) {
            for (var s : near(host, e, r)) if (s != dead && ally(s, dead)) s.feel(Occasion.COMRADE_FELL, ev.deathNearby());
            if (dead.standing().owner != null) { var b = BATTLES.computeIfAbsent(dead.standing().owner, k -> new Battle()); b.losses++; b.last = now; }
        }
        if (e instanceof Player p) for (var s : near(host, p, r * 2)) if (p.getUUID().equals(s.standing().owner)) s.feel(Occasion.LEADER_FELL, ev.leaderDeath());
    }
    @Nullable private static Member member(HostStore host, @Nullable net.minecraft.world.entity.Entity e) {
        if (e instanceof Soldier s) return s;
        var u = e instanceof LivingEntity l && !host.foreign.none() ? host.foreign.unit(l) : null; return u == null ? null : u.here();
    }
    private static boolean ally(Member a, Member b) { return a instanceof Soldier x && b instanceof Soldier y ? Allegiance.stance(x, y) == Stance.ALLY : Allegiance.allied(a.standing(), b.standing()); }
    private static List<Member> near(HostStore host, net.minecraft.world.entity.Entity at, double r) { return host.members().stream().filter(s -> s.level() == at.level() && s.isAlive() && s.distanceToSqr(at) <= r * r).toList(); }

    static void tick(MinecraftServer server, HostStore host) {
        if (BATTLES.isEmpty() || server.getTickCount() % 20 != 0) return;
        long now = server.overworld().getGameTime();
        for (var i = BATTLES.entrySet().iterator(); i.hasNext(); ) {
            var x = i.next(); var b = x.getValue();
            var men = b.men.stream().map(host::member).filter(s -> s != null && s.isAlive()).toList();
            if (men.stream().anyMatch(s -> s.getTarget() != null || s.waitingFor() != null)) b.last = now;
            if (now - b.last < OVER) continue;
            i.remove();
            int least = Config.VICTORY.get();
            if (least == 0 || b.worth < least || b.losses * 2 >= b.worth) continue;
            for (var s : men) s.feel(Occasion.VICTORY, MoraleRules.get().events().victory());
            var p = server.getPlayerList().getPlayer(x.getKey());
            if (p == null || men.stream().noneMatch(s -> s.level() == p.level() && s.distanceToSqr(p) < 64 * 64)) continue;
            HornCall.VICTORY.sound(p);
            p.displayClientMessage(b.losses == 0 ? Component.translatable("bannerhost.victory", b.kills) : Component.translatable("bannerhost.victory.losses", b.kills, b.losses), false);
        }
    }
}
