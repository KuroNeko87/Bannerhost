// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost_example;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.server.level.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Somebody else's soldier, with rules of his own like the hired people of Ancient Warfare 2: a person with one UUID for life and a new
 * entity after packing or revival, an owner who is whoever opened the contract, hunger, a baton, and a town hall that lists the fallen.
 * Nothing in this class knows Bannerhost. It would be the same without it. {@link ForBannerhost} connects the two.
 */
public final class Mercenary extends PathfinderMob {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, ExampleMod.ID);
    public static final java.util.function.Supplier<EntityType<Mercenary>> TYPE = TYPES.register("mercenary", () -> EntityType.Builder.<Mercenary>of(Mercenary::new, MobCategory.MISC).sized(0.6F, 1.8F).build("mercenary"));
    public static void register(IEventBus bus) { TYPES.register(bus); bus.addListener((EntityAttributeCreationEvent e) -> e.put(TYPE.get(), Mob.createMobAttributes().add(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE, 3).build())); }
    Mercenary(EntityType<? extends Mercenary> t, Level l) { super(t, l); setPersistenceRequired(); }

    // ---- the person ----

    @Nullable public UUID owner, person; public int level = 1; public float courage = 50; public boolean hungry, medic, civilian, archer;
    /** What an own command item of the mod said last. */
    @Nullable public BlockPos baton;
    @Nullable public static List<CompoundTag> townHall;

    /** The mod's own list: which body each living person has. Saved with the world, so it may be a step behind after a crash. */
    public static final class Company {
        public static final Map<UUID, UUID> BODIES = new HashMap<>(); public static final Map<UUID, List<Mercenary>> LOADED = new HashMap<>();
        /** Whether it can say what became of somebody. */
        public static boolean tells = true;
        public static final Set<UUID> PACKED = new HashSet<>(), DEAD = new HashSet<>();
        public static void clear() { BODIES.clear(); LOADED.clear(); PACKED.clear(); DEAD.clear(); tells = true; townHall = null; }
        public static Mercenary find(UUID p) { Mercenary f = null; for (var m : LOADED.getOrDefault(p, List.of())) if (m.isAlive() && ((ServerLevel) m.level()).getEntity(m.getUUID()) == m && (f == null || m.getUUID().equals(BODIES.get(p)))) f = m; return f; }
        static boolean hasBody(UUID p) { return BODIES.containsKey(p) || LOADED.getOrDefault(p, List.of()).stream().anyMatch(m -> m.isAlive() && !m.isRemoved()); }
        public enum Fate { UNKNOWN, PACKED, WAITS_FOR_PRIEST, DEAD }
        static Fate fate(UUID p) { return !tells ? Fate.UNKNOWN : DEAD.contains(p) ? Fate.DEAD : townHall != null && townHall.stream().anyMatch(t -> t.getUUID("Person").equals(p)) ? Fate.WAITS_FOR_PRIEST : PACKED.contains(p) ? Fate.PACKED : Fate.UNKNOWN; }
    }
    @Override public void onAddedToLevel() {
        super.onAddedToLevel(); if (level().isClientSide) return;
        if (person == null) person = UUID.randomUUID();
        Company.LOADED.computeIfAbsent(person, p -> new ArrayList<>()).add(this); Company.BODIES.putIfAbsent(person, getUUID()); Company.PACKED.remove(person);
    }
    @Override public void onRemovedFromLevel() { super.onRemovedFromLevel(); if (!level().isClientSide && person != null) Company.LOADED.getOrDefault(person, new ArrayList<>()).remove(this); }
    private void gaveUp() { Company.BODIES.remove(person, getUUID()); }

    private void writePerson(CompoundTag t) { if (owner != null) t.putUUID("Owner", owner); if (person != null) t.putUUID("Person", person); t.putInt("Level", level); t.putBoolean("Medic", medic); }
    private void readPerson(CompoundTag t) { owner = t.hasUUID("Owner") ? t.getUUID("Owner") : null; person = t.hasUUID("Person") ? t.getUUID("Person") : null; level = t.getInt("Level"); medic = t.getBoolean("Medic"); }
    @Override public void addAdditionalSaveData(CompoundTag t) { super.addAdditionalSaveData(t); writePerson(t); }
    @Override public void readAdditionalSaveData(CompoundTag t) { super.readAdditionalSaveData(t); readPerson(t); }

    public ItemStack pack() { var t = new CompoundTag(); writePerson(t); var s = new ItemStack(Items.PAPER); s.set(DataComponents.CUSTOM_DATA, CustomData.of(t)); gaveUp(); Company.PACKED.add(person); discard(); return s; }
    public static Mercenary unpack(ServerLevel l, Vec3 at, ItemStack contract, UUID by) { return enter(l, at, contract.get(DataComponents.CUSTOM_DATA).copyTag(), by, 1); }
    public static Mercenary revive(ServerLevel l, Vec3 at, CompoundTag fallen, UUID by) { townHall.remove(fallen); return enter(l, at, fallen, by, 0.5F); }
    private static Mercenary enter(ServerLevel l, Vec3 at, CompoundTag who, UUID by, float health) {
        var m = TYPE.get().create(l); m.readPerson(who); m.owner = by; m.setHealth(m.getMaxHealth() * health); m.moveTo(at);
        if (m.person != null && Company.hasBody(m.person)) m.person = null; // a copy is a person of his own
        l.addFreshEntity(m); return m;
    }
    @Override public void die(DamageSource s) {
        if (!level().isClientSide && !dead) { gaveUp(); if (townHall != null) { var t = new CompoundTag(); writePerson(t); townHall.add(t); } else Company.DEAD.add(person); }
        super.die(s);
    }

    // ---- tasks: one place for whoever speaks. The last one counts ----

    /** Where somebody from outside wants him, while he still wants it. Asked each time, so it ends as soon as that is over. */
    @Nullable java.util.function.Supplier<Vec3> errand;
    public void baton(BlockPos p) { errand = null; setTarget(null); baton = p; }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new MeleeAttackGoal(this, 1.1, true));
        goalSelector.addGoal(1, new Goal() {
            { setFlags(EnumSet.of(Flag.MOVE)); }
            private int again;
            private Vec3 to() { if (hungry) return null; var p = errand == null ? null : errand.get(); return p != null ? p : baton == null ? null : Vec3.atBottomCenterOf(baton); }
            @Override public boolean canUse() { return to() != null && getTarget() == null && to().distanceToSqr(position()) > 1; }
            @Override public void start() { again = 0; }
            @Override public void tick() { if (--again <= 0 && to() != null) { again = 5; getNavigation().moveTo(to().x, to().y, to().z, 1); } }
            @Override public void stop() { getNavigation().stop(); }
        });
    }
}
