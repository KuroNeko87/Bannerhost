// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Stand-ins for monsters from other mods. Never sent to clients. */
final class TestMonsters {
    private TestMonsters() {}
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "bannerhost_tests");
    static final RegistryObject<EntityType<Plain>> PLAIN = TYPES.register("plain", () -> EntityType.Builder.of(Plain::new, MobCategory.MONSTER).sized(0.6F, 1.9F).clientTrackingRange(0).build("plain"));
    static final RegistryObject<EntityType<Special>> SPECIAL = TYPES.register("special", () -> EntityType.Builder.of(Special::new, MobCategory.MONSTER).sized(0.6F, 1.9F).clientTrackingRange(0).build("special"));
    static final RegistryObject<EntityType<Picky>> PICKY = TYPES.register("picky", () -> EntityType.Builder.of(Picky::new, MobCategory.MONSTER).sized(0.6F, 1.9F).clientTrackingRange(0).build("picky"));

    /** Hunts like Plain, but a tag says it blows itself up. */
    static final RegistryObject<EntityType<Plain>> HISSER = TYPES.register("hisser", () -> EntityType.Builder.of(Plain::new, MobCategory.MONSTER).sized(0.6F, 1.9F).clientTrackingRange(0).build("hisser"));

    /** A hostile creature of our own. Some mods replace everything that is a pillager when it appears. */
    static class Dummy extends Monster { Dummy(EntityType<? extends Dummy> t, Level l) { super(t, l); } }
    static final RegistryObject<EntityType<Dummy>> DUMMY = TYPES.register("dummy", () -> EntityType.Builder.of(Dummy::new, MobCategory.MONSTER).sized(0.6F, 1.95F).clientTrackingRange(8).canSpawnFarFromPlayer().build("dummy"));

    /** The creature itself, or whatever another mod put in its place. */
    static Mob really(Mob m) {
        if (!m.isRemoved() && m.level().getEntity(m.getId()) == m) return m;
        return m.level().getEntitiesOfClass(Mob.class, m.getBoundingBox().inflate(0.5), x -> x != m && !(x instanceof com.kuroneko87.bannerhost.soldier.Soldier)).stream().findFirst().orElse(m);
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
