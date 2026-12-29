// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.combat;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.military.ClassRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import com.kuroneko87.bannerhost.allegiance.Allegiance;
import com.kuroneko87.bannerhost.Config;
import com.kuroneko87.bannerhost.net.Net;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** Wind-up, hit, recovery. Everything is decided on the server; clients only receive "play this swing". */
public final class MeleeAction implements CombatAction {
    public static final ResourceKey<DamageType> THROUGH_ARMOR = ResourceKey.create(Registries.DAMAGE_TYPE, Bannerhost.id("through_armor"));
    private static final ResourceLocation SWING = Bannerhost.id("swing"), BEHIND = Bannerhost.id("from_behind"), KEEN = Bannerhost.id("class_ability"), BRACE = Bannerhost.id("brace"), PART = Bannerhost.id("through_armor");

    /** The last swing, kept for tests and debugging. */
    public record Report(String source, String animation, int interval, int windup, boolean offhand, List<LivingEntity> hit) {}
    @Nullable public Report last;
    public int swings;

    private int combo, age, windup, interval;
    private long readyAt, leapAt;
    private boolean heavy;
    /** For tests. */
    public int leaps, braced, heavyBlows;
    private boolean offhand;
    private WeaponProfile profile;
    private WeaponProfile.Swing swing;
    @Nullable private LivingEntity enemy;

    @Override public String id() { return "melee"; }

    @Override
    public float score(Soldier s, @Nullable LivingEntity enemy) {
        if (enemy == null || s.level().getGameTime() < readyAt) return 0;
        return gap(s, enemy) <= WeaponProfiles.of(s.getMainHandItem(), s).range() ? 10 : 0;
    }

    @Override
    public void begin(Soldier s, @Nullable LivingEntity enemy) {
        this.enemy = enemy;
        var main = WeaponProfiles.of(s.getMainHandItem(), s);
        var off = s.getOffhandItem().isEmpty() ? null : WeaponProfiles.of(s.getOffhandItem(), s);
        boolean dual = off != null && !off.source().equals("native") && !main.source().equals("native") && !main.twoHanded() && !off.twoHanded();
        offhand = dual && combo % 2 == 1;
        profile = offhand ? off : main;
        int step = dual ? (offhand ? (combo - 1) / 2 : combo / 2) : combo;
        var usable = profile.swings().stream().filter(w -> w.conditions().stream().allMatch(c -> met(c, s, dual, main, off))).toList();
        if (usable.isEmpty()) usable = profile.swings();
        swing = usable.get(step % usable.size());
        combo++;
        double speed = Math.max(0.1, withHand(s, () -> s.getAttributeValue(Attributes.ATTACK_SPEED))) * (dual ? 1.2 : 1) * (1 + s.rank().proficiency());
        interval = Math.max(profile.minInterval(), (int) Math.round(20 / speed));
        windup = Math.max(1, (int) Math.round(interval * swing.windup()));
        age = 0;
        swings++;
        int every = able(s).heavyBlow().every();
        heavy = every > 0 && swings % every == 0;
        face(s, enemy);
        s.swing(offhand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (swing.animation() != null) Net.animate(s, swing.animation(), Net.Kind.SWING, offhand, interval);
    }

    @Override
    public boolean tick(Soldier s) {
        if (enemy != null && enemy.isAlive()) face(s, enemy);
        if (++age == windup) { strike(s); return false; }
        return true;
    }

    @Override
    public void end(Soldier s, boolean interrupted) {
        readyAt = s.level().getGameTime() + Math.max(0, interval - age);
        enemy = null;
    }

    @Override public boolean interruptedBy(Interruption cause) { return cause == Interruption.STUN || cause == Interruption.ORDER; }

    @Override public double preferredDistance(Soldier s) { return WeaponProfiles.of(s.getMainHandItem(), s).range() * 0.8; }

    private void strike(Soldier s) {
        var hit = new ArrayList<LivingEntity>();
        Vec3 eye = s.getEyePosition();
        for (var e : s.level().getEntitiesOfClass(LivingEntity.class, s.getBoundingBox().inflate(profile.range() + 1), LivingEntity::isAlive)) {
            if (e == s || !Allegiance.mayHarm(s, e)) continue;
            if (SwingGeometry.touches(eye, s.getXRot(), s.getYRot(), swing.shape(), profile.range(), swing.angle(), e.getBoundingBox()) && open(s, eye, e)) hit.add(e);
        }
        hit.sort(Comparator.comparingDouble(e -> e.distanceToSqr(s)));
        boolean single = profile.source().equals("native");
        var able = able(s);
        List<LivingEntity> targets = single && !heavy ? hit.stream().filter(e -> e == enemy).toList() : hit;
        // Same rule Better Combat applies to players: up to half damage lost when hitting five or more.
        double spread = single && !heavy ? 1 : 1 - 0.5 / 4 * Math.min(4, Math.max(0, targets.size() - 1));
        withHand(s, () -> {
            var attack = s.getAttribute(Attributes.ATTACK_DAMAGE);
            attack.addTransientModifier(new AttributeModifier(SWING, swing.damage() * spread - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            try {
                for (var e : targets) {
                    boolean ignore = switch (Config.IMMUNITY.get()) { case FOLLOW_WEAPON_MOD -> profile.ignoreInvulnerability(); case VANILLA -> false; case IGNORE -> true; };
                    if (ignore) e.invulnerableTime = 0;
                    ItemStack weapon = s.getMainHandItem();
                    if (heavy) { attack.addTransientModifier(new AttributeModifier(KEEN, able.heavyBlow().damage(), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)); beatDown(s, e); }
                    boolean brace = able.brace().damage() > 0 && comesAt(s, e);
                    if (brace) { braced++; attack.addTransientModifier(new AttributeModifier(BRACE, able.brace().damage(), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)); }
                    float through = able.armorIgnored(); double all = attack.getValue();
                    // That part of the blow is dealt separately, so the whole is as strong as before.
                    if (through > 0) attack.addTransientModifier(new AttributeModifier(PART, -Math.min(1, through / all), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                    double more = offGuard(s, e) ? Config.FROM_BEHIND.get() : 0;
                    if (more > 0) attack.addTransientModifier(new AttributeModifier(BEHIND, more, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                    try {
                    // doHurtTarget covers everything enchantments do.
                    // hurtEnemy adds what mobs normally skip: durability and weapon traits.
                    boolean landed = s.doHurtTarget(e);
                    if (landed && !weapon.isEmpty() && weapon.getItem().hurtEnemy(weapon, e, s)) weapon.getItem().postHurtEnemy(weapon, e, s);
                    if (landed && through > 0 && e.isAlive()) through(s, e, (float) Math.min(through, all));
                    if (landed && brace && able.brace().slowTicks() > 0) e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, able.brace().slowTicks(), 1), s);
                    } finally { attack.removeModifier(BEHIND); attack.removeModifier(KEEN); attack.removeModifier(BRACE); attack.removeModifier(PART); }
                }
            } finally { attack.removeModifier(SWING); }
            return null;
        });
        if (heavy) heavyBlows++;
        last = new Report(profile.source(), swing.animation(), interval, windup, offhand, targets);
    }

    /** Runs with the off-hand weapon acting as the main one, then restores everything. */
    private <T> T withHand(Soldier s, java.util.function.Supplier<T> body) {
        if (!offhand) return body.get();
        ItemStack main = s.getMainHandItem(), off = s.getOffhandItem();
        var slot = net.minecraft.world.entity.EquipmentSlot.MAINHAND;
        var map = s.getAttributes();
        map.removeAttributeModifiers(Wielding.modifiers(main, slot));
        map.addTransientAttributeModifiers(Wielding.modifiers(off, slot));
        s.swapHandsSilently(off, main);
        try { return body.get(); }
        finally {
            map.removeAttributeModifiers(Wielding.modifiers(off, slot));
            map.addTransientAttributeModifiers(Wielding.modifiers(main, slot));
            // The off-hand weapon may have broken during the swing.
            s.swapHandsSilently(main, s.getMainHandItem());
        }
    }

    private static boolean met(String c, Soldier s, boolean dual, WeaponProfile main, @Nullable WeaponProfile off) {
        return switch (c) {
            case "NOT_DUAL_WIELDING" -> !dual;
            case "DUAL_WIELDING_ANY" -> dual;
            case "DUAL_WIELDING_SAME" -> dual && s.getMainHandItem().is(s.getOffhandItem().getItem());
            case "DUAL_WIELDING_SAME_CATEGORY" -> dual && main.category() != null && main.category().equals(off.category());
            case "NO_OFFHAND_ITEM" -> s.getOffhandItem().isEmpty();
            case "OFF_HAND_SHIELD" -> s.getOffhandItem().getItem() instanceof net.minecraft.world.item.ShieldItem;
            case "MOUNTED" -> s.isPassenger();
            case "NOT_MOUNTED" -> !s.isPassenger();
            default -> true;
        };
    }

    private static com.kuroneko87.bannerhost.military.SoldierClass.Abilities able(Soldier s) { return ClassRegistry.get(s.activeClass()).abilities(); }

    /** The part that armour does not stop. It must not use up the pause after a hit. */
    private static void through(Soldier s, LivingEntity e, float amount) {
        int pause = e.invulnerableTime; e.invulnerableTime = 0;
        e.hurt(new DamageSource(s.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(THROUGH_ARMOR), s), amount);
        e.invulnerableTime = pause;
    }

    /** He keeps his place and the enemy runs into the point. */
    private static boolean comesAt(Soldier s, LivingEntity e) {
        var slot = s.slot();
        if (slot != null ? slot.distanceToSqr(s.position()) > 4 : !s.getNavigation().isDone()) return false;
        double dx = s.getX() - e.getX(), dz = s.getZ() - e.getZ(), d = Math.sqrt(dx * dx + dz * dz);
        return d > 0.1 && ((e.getX() - e.xo) * dx + (e.getZ() - e.zo) * dz) / d > 0.05;
    }

    private static void beatDown(Soldier s, LivingEntity e) {
        if (!e.isBlocking()) return;
        if (e instanceof net.minecraft.world.entity.player.Player p) p.disableShield();
        else { e.stopUsingItem(); if (e instanceof Soldier x) x.stun(20); }
    }

    /** The Sellsword's jump at an enemy just out of his reach. */
    @Override public void passiveTick(Soldier s) {
        var leap = able(s).leap(); var e = s.getTarget(); long now = s.level().getGameTime();
        if (leap.to() <= 0 || e == null || now < leapAt || !s.onGround() || s.isStunned() || s.controller.current() != null || !s.getMainHandItem().isEmpty() && BowAction.shoots(s.getMainHandItem())) return;
        double dx = e.getX() - s.getX(), dz = e.getZ() - s.getZ(), d = Math.sqrt(dx * dx + dz * dz);
        if (d < leap.from() || d > leap.to() || Math.abs(e.getY() - s.getY()) > 2 || !s.hasLineOfSight(e) || s.getRandom().nextInt(5) != 0) return;
        double v = Math.min(0.9, 0.12 + d * 0.13);
        s.setDeltaMovement(dx / d * v, 0.4, dz / d * v); s.hasImpulse = true;
        leapAt = now + leap.cooldown(); leaps++;
    }

    /** Busy with somebody else, and struck from behind his shoulders. */
    static boolean offGuard(Soldier s, LivingEntity e) {
        if (e instanceof net.minecraft.world.entity.Mob m ? m.getTarget() == null || m.getTarget() == s : !(e instanceof net.minecraft.world.entity.player.Player)) return false;
        var f = Vec3.directionFromRotation(0, e.yBodyRot);
        return f.x * (s.getX() - e.getX()) + f.z * (s.getZ() - e.getZ()) < 0;
    }

    private static boolean open(Soldier s, Vec3 eye, LivingEntity e) {
        return s.level().clip(new ClipContext(eye, e.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, s)).getType() == HitResult.Type.MISS
                || s.hasLineOfSight(e);
    }

    /** Eye to nearest point of the box, the same measure the hit test uses. */
    public static double gap(LivingEntity from, LivingEntity to) { return Math.sqrt(to.getBoundingBox().distanceToSqr(from.getEyePosition())); }

    public static void face(LivingEntity s, @Nullable LivingEntity e) {
        if (e == null) return;
        Vec3 d = e.getBoundingBox().getCenter().subtract(s.getEyePosition());
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        s.setYRot(yaw); s.setYHeadRot(yaw); s.setYBodyRot(yaw);
        s.setXRot((float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z))));
    }
}
