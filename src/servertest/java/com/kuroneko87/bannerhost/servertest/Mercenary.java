// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.api.order.*;
import com.kuroneko87.bannerhost.api.unit.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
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
 * Nothing in the first two parts of this class knows Bannerhost.
 */
final class Mercenary extends PathfinderMob {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, "bannerhost_tests");
    static final java.util.function.Supplier<EntityType<Mercenary>> TYPE = TYPES.register("mercenary", () -> EntityType.Builder.<Mercenary>of(Mercenary::new, MobCategory.MISC).sized(0.6F, 1.8F).build("mercenary"));
    static void register(IEventBus bus) { TYPES.register(bus); bus.addListener((EntityAttributeCreationEvent e) -> e.put(TYPE.get(), Mob.createMobAttributes().build())); }
    Mercenary(EntityType<? extends Mercenary> t, Level l) { super(t, l); setPersistenceRequired(); }

    // ---- the person ----

    @Nullable UUID owner, person; int level = 1; boolean hungry, medic, civilian;
    /** What an own command item of the mod said last. */
    @Nullable BlockPos baton;
    @Nullable static List<CompoundTag> townHall;

    /** The mod's own list: which body each living person has. Saved with the world, so it may be a step behind after a crash. */
    static final class Company {
        static final Map<UUID, UUID> BODIES = new HashMap<>(); static final Map<UUID, List<Mercenary>> LOADED = new HashMap<>();
        /** Whether it can say what became of somebody. */
        static boolean tells = true;
        static final Set<UUID> PACKED = new HashSet<>(), DEAD = new HashSet<>();
        static void clear() { BODIES.clear(); LOADED.clear(); PACKED.clear(); DEAD.clear(); tells = true; townHall = null; }
        static Mercenary find(UUID p) { Mercenary f = null; for (var m : LOADED.getOrDefault(p, List.of())) if (m.isAlive() && ((ServerLevel) m.level()).getEntity(m.getUUID()) == m && (f == null || m.getUUID().equals(BODIES.get(p)))) f = m; return f; }
        static boolean hasBody(UUID p) { return BODIES.containsKey(p) || LOADED.getOrDefault(p, List.of()).stream().anyMatch(m -> m.isAlive() && !m.isRemoved()); }
        static UnitState where(UUID p) { return DEAD.contains(p) ? UnitState.PERMANENTLY_DEAD : townHall != null && townHall.stream().anyMatch(t -> t.getUUID("Person").equals(p)) ? UnitState.AWAITING_REVIVAL : PACKED.contains(p) ? UnitState.PACKED : UnitState.TEMPORARILY_UNAVAILABLE; }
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

    ItemStack pack() { var t = new CompoundTag(); writePerson(t); var s = new ItemStack(Items.PAPER); s.set(DataComponents.CUSTOM_DATA, CustomData.of(t)); gaveUp(); Company.PACKED.add(person); discard(); return s; }
    static Mercenary unpack(ServerLevel l, Vec3 at, ItemStack contract, UUID by) { return enter(l, at, contract.get(DataComponents.CUSTOM_DATA).copyTag(), by, 1); }
    static Mercenary revive(ServerLevel l, Vec3 at, CompoundTag fallen, UUID by) { townHall.remove(fallen); return enter(l, at, fallen, by, 0.5F); }
    private static Mercenary enter(ServerLevel l, Vec3 at, CompoundTag who, UUID by, float health) {
        var m = TYPE.get().create(l); m.readPerson(who); m.owner = by; m.setHealth(m.getMaxHealth() * health); m.moveTo(at);
        if (m.person != null && Company.hasBody(m.person)) m.person = null; // a copy is a person of his own
        l.addFreshEntity(m); return m;
    }
    @Override public void die(DamageSource s) {
        if (!level().isClientSide && !dead) { gaveUp(); if (townHall != null) { var t = new CompoundTag(); writePerson(t); townHall.add(t); } else Company.DEAD.add(person); }
        super.die(s);
    }

    // ---- orders: one seat for whoever speaks ----

    @Nullable MilitaryOrder military; int offers;
    void baton(BlockPos p) { baton = p; military = null; }
    @Override protected void registerGoals() {
        goalSelector.addGoal(1, new Goal() {
            { setFlags(EnumSet.of(Flag.MOVE)); }
            private int again;
            private BlockPos to() { return hungry ? null : military != null && military.post() != null ? military.post().pos() : baton; }
            @Override public boolean canUse() { return to() != null && to().distToCenterSqr(position()) > 4; }
            @Override public void start() { again = 0; }
            @Override public void tick() { if (--again <= 0 && to() != null) { again = 5; getNavigation().moveTo(to().getX() + 0.5, to().getY(), to().getZ() + 0.5, 1); } }
            @Override public void stop() { getNavigation().stop(); }
        });
    }

    // ---- between the two mods ----

    static final ResourceLocation ADAPTER = ResourceLocation.fromNamespaceAndPath("bannerhost_tests", "mercenary");
    /** Players whom the mod itself lets command somebody of this owner, such as a team. */
    static final Set<List<UUID>> TEAMS = new HashSet<>();
    static final class Adapter implements UnitAdapter<Mercenary>, PersonSource<Mercenary> {
        @Override public boolean eligible(Mercenary m) { return m.owner != null && !m.civilian; }
        @Override public UUID owner(Mercenary m) { return m.owner; }
        @Override public boolean mayCommand(Mercenary m, ServerPlayer p, boolean lent) { return m.owner != null && (p.getUUID().equals(m.owner) || TEAMS.contains(List.of(m.owner, p.getUUID()))); }
        @Override public Set<ResourceLocation> orders(Mercenary m) { return m.medic ? Set.of(MilitaryOrder.GUARD) : Set.of(MilitaryOrder.GUARD, MilitaryOrder.ATTACK); }
        private static OrderStatus how(Mercenary m) { return m.hungry ? OrderStatus.suspended(Component.literal("hungry")) : OrderStatus.ACTIVE; }
        @Override public OrderStatus offer(Mercenary m, MilitaryOrder o) {
            m.offers++;
            if (o.kind().equals(MilitaryOrder.ATTACK)) { if (!(((ServerLevel) m.level()).getEntity(o.target()) instanceof LivingEntity foe) || foe instanceof Mercenary x && x.owner.equals(m.owner)) return OrderStatus.rejected(Component.literal("a friend")); m.setTarget(foe); }
            m.baton = null; m.military = o; return how(m);
        }
        @Override public OrderStatus check(Mercenary m, MilitaryOrder o) {
            if (m.military != o) return OrderStatus.revoked(Component.literal("the baton said otherwise"));
            return o.kind().equals(MilitaryOrder.ATTACK) && (m.getTarget() == null || !m.getTarget().isAlive()) ? OrderStatus.DONE : how(m);
        }
        @Override public void release(Mercenary m, Release why) { m.military = null; m.setTarget(null); m.getNavigation().stop(); }
        @Override public UUID personOf(Mercenary m) { return m.person; }
        @Override public Mercenary bodyOf(MinecraftServer s, UUID p) { return Company.find(p); }
        @Override public UnitState whereabouts(MinecraftServer s, UUID p) { return Company.tells ? Company.where(p) : PersonSource.super.whereabouts(s, p); }
    }
}
