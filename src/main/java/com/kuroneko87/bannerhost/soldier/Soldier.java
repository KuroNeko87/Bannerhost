// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.soldier;

import com.kuroneko87.bannerhost.allegiance.Allegiance;
import com.kuroneko87.bannerhost.allegiance.Stance;
import com.kuroneko87.bannerhost.allegiance.Standing;
import com.kuroneko87.bannerhost.combat.*;
import com.kuroneko87.bannerhost.compat.CompatManager;
import com.kuroneko87.bannerhost.military.ClassRegistry;
import com.kuroneko87.bannerhost.military.SoldierClass;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.registries.ForgeRegistries;
import javax.annotation.Nullable;

import java.util.*;

/**
 * The only soldier entity type. Class, side, gear and history are data.
 * Deliberately not an OwnableEntity: other mods would then judge it as somebody's pet.
 */
public class Soldier extends PathfinderMob {
    private static final UUID CLASS_BONUS = UUID.fromString("b8f5d6a2-52a4-4f6f-8b2f-1a6f1b7a9c33");

    public UUID soldierId = UUID.randomUUID();
    public final Standing standing = new Standing();
    public final ActionController controller = new ActionController(this);
    public final SimpleContainer pack = new SimpleContainer(9);
    @Nullable public Container squadSupply;
    @Nullable public BlockPos post;

    /** What the soldier has earned. Never changed because a mod went missing. */
    private ResourceLocation intendedClass = ClassRegistry.DEFAULT;
    /** What it can currently act as. Recomputed, never saved. */
    private ResourceLocation activeClass = ClassRegistry.DEFAULT;
    private int classGeneration = -1;
    public int experience;

    /** Gear whose mod is missing, kept as raw data and written back unchanged. */
    private final Map<String, ListTag> quarantine = new HashMap<>();
    /** What the soldier is casting, for clients. Empty when idle. Only the spell module knows the format. */
    private static final EntityDataAccessor<String> CAST = SynchedEntityData.defineId(Soldier.class, EntityDataSerializers.STRING);

    private final Map<UUID, Long> provokers = new HashMap<>();
    private int stunnedUntil;

    public Soldier(EntityType<? extends Soldier> type, Level level) {
        super(type, level);
        for (var slot : EquipmentSlot.values()) setDropChance(slot, 2.0F); // always dropped, never damaged on drop
        setPersistenceRequired();
        setMaxUpStep(1.0F);
    }

    /** Same bases as a player, so weapon and armour numbers mean the same thing on both. */
    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 1).add(Attributes.ATTACK_SPEED, 4).add(Attributes.FOLLOW_RANGE, 24)
                .add(ForgeMod.ENTITY_REACH.get(), 3);
    }

    @Override protected void defineSynchedData() { super.defineSynchedData(); entityData.define(CAST, ""); }
    public String castInfo() { return entityData.get(CAST); }
    public void setCastInfo(String info) { entityData.set(CAST, info); }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FightGoal());
        goalSelector.addGoal(3, new PostGoal());
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false,
                e -> Allegiance.stance(this, e) == Stance.ENEMY));
    }

    // ---- class ----

    public ResourceLocation intendedClass() { return intendedClass; }
    public ResourceLocation activeClass() { return activeClass; }

    public void setIntendedClass(ResourceLocation id) { intendedClass = id; refreshClass(); }

    public void refreshClass() {
        classGeneration = ClassRegistry.generation();
        activeClass = ClassRegistry.resolve(intendedClass);
        SoldierClass c = ClassRegistry.get(activeClass);
        float share = getHealth() / getMaxHealth();
        for (var a : ForgeRegistries.ATTRIBUTES) {
            var i = getAttribute(a);
            if (i != null) i.removeModifier(CLASS_BONUS);
        }
        c.attributes().forEach((id, bonus) -> {
            var a = ForgeRegistries.ATTRIBUTES.getValue(id);
            var i = a == null ? null : getAttribute(a);
            if (i != null) i.addTransientModifier(new AttributeModifier(CLASS_BONUS, "Class", bonus, AttributeModifier.Operation.ADDITION));
        });
        setHealth(getMaxHealth() * share);
        var list = new ArrayList<CombatAction>();
        list.add(new MeleeAction());
        list.add(new BowAction());
        if (!c.spells().isEmpty() && CompatManager.spells() != null) list.addAll(CompatManager.spells().actionsFor(this, c));
        controller.setActions(list);
    }

    // ---- ticking ----

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (classGeneration != ClassRegistry.generation()) refreshClass();
        var t = getTarget();
        if (t != null && !t.isAlive()) setTarget(null);
        controller.tick(getTarget());
    }

    public void onHurtBy(@Nullable Entity by, float amount) {
        if (by instanceof LivingEntity l && by != this && Allegiance.stance(this, by) != Stance.ALLY) {
            provokers.put(by.getUUID(), level().getGameTime() + 600);
            if (getTarget() == null) setTarget(l);
        }
        if (amount >= getMaxHealth() * 0.2F) controller.interrupt(CombatAction.Interruption.HEAVY_HIT);
    }

    public boolean isProvokedBy(@Nullable Entity e) {
        Long until = e == null ? null : provokers.get(e.getUUID());
        return until != null && until > level().getGameTime();
    }

    public void stun(int ticks) { stunnedUntil = Math.max(stunnedUntil, tickCount + ticks); }
    public boolean isStunned() { return tickCount < stunnedUntil; }

    /** Exchanges the hand items inside one tick, before anybody can observe it. */
    public void swapHandsSilently(ItemStack main, ItemStack off) {
        setItemSlot(EquipmentSlot.MAINHAND, main);
        setItemSlot(EquipmentSlot.OFFHAND, off);
    }

    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override protected boolean shouldDespawnInPeaceful() { return false; }

    // ---- saving ----

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("DataVersion", 1);
        tag.putUUID("SoldierId", soldierId);
        tag.putString("Class", intendedClass.toString());
        tag.putInt("Experience", experience);
        var st = new CompoundTag();
        standing.save(st);
        tag.put("Standing", st);
        tag.put("Pack", pack.createTag());
        if (post != null) tag.putLong("Post", post.asLong());
        // Put the unknown items back exactly where they were, unless the slot is in use again.
        quarantine.forEach((key, raw) -> {
            var out = tag.getList(key, Tag.TAG_COMPOUND);
            for (int i = 0; i < raw.size() && i < out.size(); i++)
                if (!raw.getCompound(i).isEmpty() && out.getCompound(i).isEmpty()) out.set(i, raw.getCompound(i).copy());
        });
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        quarantine.clear();
        for (var key : List.of("HandItems", "ArmorItems")) {
            var list = tag.getList(key, Tag.TAG_COMPOUND);
            var keep = new ListTag();
            boolean any = false;
            for (int i = 0; i < list.size(); i++) {
                var item = list.getCompound(i);
                boolean unknown = item.contains("id") && !ForgeRegistries.ITEMS.containsKey(ResourceLocation.tryParse(item.getString("id")));
                keep.add(unknown ? item.copy() : new CompoundTag());
                any |= unknown;
            }
            if (any) quarantine.put(key, keep);
        }
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("SoldierId")) soldierId = tag.getUUID("SoldierId");
        if (tag.contains("Class")) intendedClass = new ResourceLocation(tag.getString("Class"));
        experience = tag.getInt("Experience");
        standing.load(tag.getCompound("Standing"));
        pack.fromTag(tag.getList("Pack", Tag.TAG_COMPOUND));
        post = tag.contains("Post") ? BlockPos.of(tag.getLong("Post")) : null;
        classGeneration = -1;
    }

    public boolean hasQuarantinedGear() { return !quarantine.isEmpty(); }

    // ---- goals ----

    /** Moves to a sensible distance. The controller does the fighting. */
    private final class FightGoal extends Goal {
        private int repath;
        FightGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() { return getTarget() != null && !isStunned(); }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void stop() { getNavigation().stop(); }
        @Override public void tick() {
            var t = getTarget();
            if (t == null) return;
            getLookControl().setLookAt(t, 30, 30);
            var c = controller.current();
            if (c != null && c.rooted()) { getNavigation().stop(); return; }
            double want = controller.preferredDistance();
            if (MeleeAction.gap(Soldier.this, t) <= want && hasLineOfSight(t)) getNavigation().stop();
            else if (--repath <= 0) { repath = 10 + random.nextInt(6); getNavigation().moveTo(t, 1.1); }
        }
    }

    private final class PostGoal extends Goal {
        private int repath;
        PostGoal() { setFlags(EnumSet.of(Flag.MOVE)); }
        @Override public boolean canUse() { return post != null && getTarget() == null && post.distToCenterSqr(position()) > 2.25; }
        @Override public void start() { repath = 0; }
        @Override public void tick() { if (--repath <= 0) { repath = 20; getNavigation().moveTo(post.getX() + 0.5, post.getY(), post.getZ() + 0.5, 1); } }
        @Override public void stop() { getNavigation().stop(); }
    }
}
