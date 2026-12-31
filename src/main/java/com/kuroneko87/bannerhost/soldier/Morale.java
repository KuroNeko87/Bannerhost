// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.soldier;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.Config;
import com.kuroneko87.bannerhost.allegiance.Allegiance;
import com.kuroneko87.bannerhost.allegiance.Stance;
import com.kuroneko87.bannerhost.combat.EnemyScan;
import com.kuroneko87.bannerhost.host.HostStore;
import com.kuroneko87.bannerhost.host.Order;
import com.kuroneko87.bannerhost.military.MoraleRules;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;

import java.util.*;

/**
 * One soldier's courage. What he carries with him changes with events and drifts back to rest, what is around him is
 * looked at once a second. When both together fall too low he runs, until somebody rallies him or he is safe.
 */
public final class Morale {
    public enum Mood { BROKEN, SHAKEN, STEADY, EAGER }
    private static final ResourceLocation ID = Bannerhost.id("morale");
    private static final int CALM = 100, AGAIN = 400, FIRM = 200;

    private final Soldier s;
    private float carried, around;
    private Mood mood = Mood.STEADY;
    private int enemies;
    private boolean fleeing;
    private long fledAt, calmSince, rallied = -AGAIN, atBay, firm;
    @Nullable private Vec3 threat;

    Morale(Soldier s) { this.s = s; }

    public float carried() { return carried; }
    void carried(float v) { carried = clamp(v); }
    public int value() { return Math.round(clamp(carried + around)); }
    public Mood mood() { return fleeing ? Mood.BROKEN : mood; }
    public boolean fleeing() { return fleeing; }
    /** He runs, but has been driven into a corner and fights for a moment. */
    public boolean atBay() { return atBay > s.level().getGameTime(); }
    private static float clamp(float v) { return Math.max(-100, Math.min(100, v)); }

    /** Every loss is smaller for a disciplined man. Luck lifts him only so far, or a winner would never run from anything. */
    public void change(float by) {
        if (!Config.MORALE.get()) return;
        carried = clamp(by < 0 ? carried + by * (1 - s.rank().discipline()) : Math.max(carried, Math.min(carried + by, most())));
    }
    private float most() { return s.rank().morale() + MoraleRules.get().limits().lift(); }

    void tick() {
        if (!Config.MORALE.get()) { if (mood != Mood.STEADY || fleeing) { fleeing = false; mood(Mood.STEADY); } around = 0; dread = null; return; }
        var rules = MoraleRules.get();
        float drift = rules.limits().drift(), rest = s.rank().morale();
        carried = Math.min(carried, most());
        if (drift > 0 && s.tickCount % Math.max(1, Math.round(drift * 20)) == 0) carried = Math.abs(rest - carried) <= 1 ? rest : carried + Math.signum(rest - carried);
        if ((s.tickCount + s.getId()) % 20 == 0) look(rules);
    }

    private void look(MoraleRules rules) {
        var a = rules.around(); long now = s.level().getGameTime();
        float ally = 0, enemy = 0; enemies = 0; double x = 0, z = 0;
        boolean leader = false;
        for (var e : EnemyScan.around(s, 32)) {
            if (e == s || !e.isAlive() || e.level() != s.level() || e.distanceToSqr(s) > a.range() * a.range()) continue;
            var stance = Allegiance.stance(s, e);
            if (stance == Stance.ENEMY) { enemies++; enemy += a.enemy() * weight(e); x += e.getX(); z += e.getZ(); }
            else if (stance == Stance.ALLY && e instanceof Soldier o) { if (!o.morale.fleeing) ally += a.ally(); }
            else if (stance == Stance.ALLY && com.kuroneko87.bannerhost.foreign.ForeignUnits.comrade(e)) ally += a.ally();
            else if (e instanceof net.minecraft.world.entity.player.Player p && !p.isSpectator() && s.mayOrder(p.getUUID())) leader = true;
        }
        float bad = most(enemy, a.enemyMost()), share = s.getHealth() / s.getMaxHealth();
        if (share < 0.25F) bad += a.badlyWounded(); else if (share < 0.5F) bad += a.wounded();
        around = most(ally, a.allyMost()) + (leader ? a.leader() : 0) + (s.slot() != null ? a.formation() * (1 + s.rank().cohesion()) : 0) + bad;
        if (enemies > 0) { threat = new Vec3(x / enemies, s.getY(), z / enemies); calmSince = now; }
        if (dread != null && (now - dreadSince > FORGET || !s.level().isLoaded(net.minecraft.core.BlockPos.containing(dread)) || !haunted())) dread = null;
        var l = rules.limits(); int v = value();
        if (fleeing) {
            boolean safe = now - calmSince > CALM;
            if (safe && carried < l.recovers()) carried = l.recovers();
            if (safe || v > l.recovers() && now - fledAt > CALM) { stand(); dread = threat; dreadSince = now; }
        } else if (v <= l.breaks() && enemies > 0 && now >= firm && Config.ROUT.get()) flee(now);
        mood(v > l.eager() ? Mood.EAGER : v < l.shaken() ? Mood.SHAKEN : Mood.STEADY);
    }
    /** Up to the limit, whichever way it points. */
    private static float most(float sum, float limit) { return limit >= 0 ? Math.min(sum, limit) : Math.max(sum, limit); }
    /** What an enemy counts for: 1 at the health of a zombie, up to 4 for giants, next to nothing for a tiny slime. */
    public static float weight(LivingEntity e) { float h = e.getMaxHealth() / 20; return h < 1 ? Math.max(0.05F, h) : (float) Math.min(4, Math.sqrt(h)); }

    private void mood(Mood m) {
        if (m == mood) return;
        mood = m;
        var e = MoraleRules.get().effects(); int way = m == Mood.EAGER ? 1 : m == Mood.SHAKEN ? -1 : 0;
        set(Attributes.ATTACK_DAMAGE, e.damage() * way, AttributeModifier.Operation.ADD_VALUE);
        set(Attributes.ARMOR, e.armor() * way, AttributeModifier.Operation.ADD_VALUE);
        set(Attributes.MOVEMENT_SPEED, e.speed() * way, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }
    private void set(Holder<Attribute> what, float v, AttributeModifier.Operation how) {
        var i = s.getAttribute(what); if (i == null) return;
        i.removeModifier(ID);
        if (v != 0) i.addTransientModifier(new AttributeModifier(ID, v, how));
    }
    public int learning() { return mood == Mood.EAGER ? MoraleRules.get().effects().experience() : mood == Mood.SHAKEN ? -MoraleRules.get().effects().experience() : 0; }

    // ---- running ----

    private static final Map<UUID, Long> TOLD = new HashMap<>();
    public static void clear() { TOLD.clear(); }

    private void flee(long now) {
        fleeing = true; fledAt = calmSince = now; atBay = 0;
        s.dropEverything();
        var p = s.standing.owner == null ? null : s.level().getPlayerByUUID(s.standing.owner);
        if (p == null || now - TOLD.getOrDefault(p.getUUID(), -1000L) < 200 && now >= TOLD.get(p.getUUID())) return;
        TOLD.put(p.getUUID(), now);
        p.displayClientMessage(Component.translatable("bannerhost.morale.flees", s.getName()), false);
    }
    private void stand() { fleeing = false; atBay = 0; s.getNavigation().stop(); }

    /** Where he ran from. While his enemies are still there he does not go back by himself. */
    @Nullable private Vec3 dread;
    private long dreadSince;
    private static final double DREAD = 18; private static final int FORGET = 6000;
    private boolean haunted() { return s.level().getEntitiesOfClass(LivingEntity.class, net.minecraft.world.phys.AABB.ofSize(dread, DREAD * 2, 16, DREAD * 2), e -> e != s && e.isAlive() && Allegiance.stance(s, e) == Stance.ENEMY).size() > 0; }
    public boolean afraid() { return dread != null || fleeing; }
    boolean avoids(Vec3 at) { return dread != null && at.distanceToSqr(dread) < DREAD * DREAD; }
    /** A new order counts more than fear. */
    void dare() { dread = null; }

    void bay() { atBay = s.level().getGameTime() + 60; }

    /** The horn or the banner calls him back. @return whether he stopped running */
    public boolean rally() {
        dread = null;
        if (!Config.MORALE.get()) return false;
        long now = s.level().getGameTime();
        if (now - rallied >= AGAIN) {
            // The first call always stops him, and for a while he holds out, whatever he faces.
            rallied = now; firm = now + FIRM; carried = clamp(Math.max(carried, Math.min(carried + MoraleRules.get().events().rally(), most())));
            boolean ran = fleeing; if (ran) stand();
            return ran;
        }
        if (!fleeing || value() <= MoraleRules.get().limits().breaks()) return false;
        stand();
        return true;
    }

    /** The rally point, his leader, or simply away. */
    @Nullable Vec3 refuge() {
        var host = HostStore.get(); var d = s.level().dimension().location().toString();
        var o = host == null || s.standing.owner == null ? null : host.rally(s.standing.owner);
        if (o != null && o.pos() != null && d.equals(o.dimension()) && o.pos().distToCenterSqr(s.position()) < 64 * 64 && !behind(o.pos().getCenter())) return Vec3.atBottomCenterOf(o.pos());
        if (s.order.kind() == Order.Kind.FOLLOW) { var p = s.level().getPlayerByUUID(s.order.leader()); if (p != null && p.distanceToSqr(s) < 48 * 48 && p.distanceToSqr(s) > 16 && !behind(p.position())) return p.position(); }
        if (threat == null) return null;
        var away = DefaultRandomPos.getPosAway(s, 16, 7, threat);
        var line = s.position().subtract(threat).multiply(1, 0, 1);
        // Not every place chosen by chance gets him further away.
        if (away != null && away.distanceToSqr(threat) > line.lengthSqr() + 36) return away;
        return line.lengthSqr() < 0.01 ? away : s.position().add(line.normalize().scale(12));
    }
    /** Nobody runs through the enemy to get to safety. */
    private boolean behind(Vec3 at) { return threat != null && enemies > 0 && at.subtract(s.position()).normalize().dot(threat.subtract(s.position()).normalize()) > 0.7 && at.distanceToSqr(threat) < at.distanceToSqr(s.position()); }

    // ---- food ----

    /** @return whether he took it */
    boolean eat(net.minecraft.world.item.ItemStack stack) {
        var f = stack.getFoodProperties(s);
        if (f == null) return false;
        boolean bad = f.effects().stream().anyMatch(e -> e.effect().getEffect().value().getCategory() == net.minecraft.world.effect.MobEffectCategory.HARMFUL);
        var ev = MoraleRules.get().events();
        float limit = most(); // a good meal cheers him up, but does not make a hero of him
        if (bad) change(ev.badFood());
        else if (s.getHealth() >= s.getMaxHealth() && carried >= limit) return false;
        else { s.heal(f.nutrition()); if (carried < limit) carried = clamp(Math.min(limit, carried + f.nutrition() * ev.food())); }
        s.playSound(net.minecraft.sounds.SoundEvents.GENERIC_EAT, 0.7F, 0.9F + s.getRandom().nextFloat() * 0.2F);
        return true;
    }
}
