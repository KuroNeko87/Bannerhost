// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.registries.DeferredHolder;

/** Stand-ins for monsters from other mods. Never sent to clients. */
final class TestMonsters {
    private TestMonsters() {}
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, "bannerhost_tests");
    static final DeferredHolder<EntityType<?>, EntityType<Plain>> PLAIN = TYPES.register("plain", () -> EntityType.Builder.of(Plain::new, MobCategory.MONSTER).sized(0.6F, 1.9F).clientTrackingRange(0).build("plain"));
    static final DeferredHolder<EntityType<?>, EntityType<Special>> SPECIAL = TYPES.register("special", () -> EntityType.Builder.of(Special::new, MobCategory.MONSTER).sized(0.6F, 1.9F).clientTrackingRange(0).build("special"));
    static final DeferredHolder<EntityType<?>, EntityType<Picky>> PICKY = TYPES.register("picky", () -> EntityType.Builder.of(Picky::new, MobCategory.MONSTER).sized(0.6F, 1.9F).clientTrackingRange(0).build("picky"));

    /** Hunts like Plain, but a tag says it blows itself up. */
    static final DeferredHolder<EntityType<?>, EntityType<Plain>> HISSER = TYPES.register("hisser", () -> EntityType.Builder.of(Plain::new, MobCategory.MONSTER).sized(0.6F, 1.9F).clientTrackingRange(0).build("hisser"));

    /** A hostile creature of our own. Some mods replace everything that is a pillager when it appears. */
    static class Dummy extends Monster { Dummy(EntityType<? extends Dummy> t, Level l) { super(t, l); } }
    static final DeferredHolder<EntityType<?>, EntityType<Dummy>> DUMMY = TYPES.register("dummy", () -> EntityType.Builder.of(Dummy::new, MobCategory.MONSTER).sized(0.6F, 1.95F).clientTrackingRange(8).canSpawnFarFromPlayer().build("dummy"));

    /** The creature itself, or whatever another mod put in its place. */
    static Mob really(Mob m) {
        if (!m.isRemoved() && m.level().getEntity(m.getId()) == m) return m;
        var other = m.level().getEntitiesOfClass(Mob.class, m.getBoundingBox().inflate(0.5), x -> x != m && !(x instanceof com.kuroneko87.bannerhost.soldier.Soldier)).stream().findFirst().orElse(m);
        other.setPersistenceRequired(); // or it would vanish, far from any player
        return other;
    }

    static void register(IEventBus bus) {
        TYPES.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> { for (var t : java.util.List.of(PLAIN, HISSER, SPECIAL, PICKY)) e.put(t.get(), Monster.createMonsterAttributes().build()); e.put(DUMMY.get(), Monster.createMonsterAttributes().build()); });
    }

    /** Hunts players the usual way. */
    static class Plain extends Monster {
        Plain(EntityType<? extends Plain> t, Level l) { super(t, l); }
        @Override protected void registerGoals() { goalSelector.addGoal(1, new MeleeAttackGoal(this, 1, false)); targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, true)); }
    }
    /** Has its own kind of target goal. */
    static class Special extends Monster {
        Special(EntityType<? extends Special> t, Level l) { super(t, l); }
        @Override protected void registerGoals() { goalSelector.addGoal(1, new MeleeAttackGoal(this, 1, false)); targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true) { @Override public boolean canUse() { return false; } }); }
    }
    /** Its condition assumes that everything it looks at is a player. */
    static class Picky extends Monster {
        Picky(EntityType<? extends Picky> t, Level l) { super(t, l); }
        @Override protected void registerGoals() { targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, e -> ((Player) e).experienceLevel >= 0)); }
    }
}
