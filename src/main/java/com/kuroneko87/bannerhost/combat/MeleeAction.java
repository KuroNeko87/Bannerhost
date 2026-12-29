// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.combat;

import com.kuroneko87.bannerhost.Bannerhost;
import net.minecraft.resources.ResourceLocation;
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
    private static final ResourceLocation SWING = Bannerhost.id("swing"), BEHIND = Bannerhost.id("from_behind");

    /** The last swing, kept for tests and debugging. */
    public record Report(String source, String animation, int interval, int windup, boolean offhand, List<LivingEntity> hit) {}
    @Nullable public Report last;
    public int swings;

    private int combo, age, windup, interval;
    private long readyAt;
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
        double speed = Math.max(0.1, withHand(s, () -> s.getAttributeValue(Attributes.ATTACK_SPEED))) * (dual ? 1.2 : 1);
        interval = Math.max(profile.minInterval(), (int) Math.round(20 / speed));
        windup = Math.max(1, (int) Math.round(interval * swing.windup()));
        age = 0;
        swings++;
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
        List<LivingEntity> targets = single ? hit.stream().filter(e -> e == enemy).toList() : hit;
        // Same rule Better Combat applies to players: up to half damage lost when hitting five or more.
        double spread = single ? 1 : 1 - 0.5 / 4 * Math.min(4, Math.max(0, targets.size() - 1));
        withHand(s, () -> {
            var attack = s.getAttribute(Attributes.ATTACK_DAMAGE);
            attack.addTransientModifier(new AttributeModifier(SWING, swing.damage() * spread - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            try {
                for (var e : targets) {
                    boolean ignore = switch (Config.IMMUNITY.get()) { case FOLLOW_WEAPON_MOD -> profile.ignoreInvulnerability(); case VANILLA -> false; case IGNORE -> true; };
                    if (ignore) e.invulnerableTime = 0;
                    ItemStack weapon = s.getMainHandItem();
                    double more = offGuard(s, e) ? Config.FROM_BEHIND.get() : 0;
                    if (more > 0) attack.addTransientModifier(new AttributeModifier(BEHIND, more, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                    try {
                    // doHurtTarget covers everything enchantments do.
                    // hurtEnemy adds what mobs normally skip: durability and weapon traits.
                    if (s.doHurtTarget(e) && !weapon.isEmpty() && weapon.getItem().hurtEnemy(weapon, e, s)) weapon.getItem().postHurtEnemy(weapon, e, s);
                    } finally { attack.removeModifier(BEHIND); }
                }
            } finally { attack.removeModifier(SWING); }
            return null;
        });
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
