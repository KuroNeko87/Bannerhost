// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.monster;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.Config;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;
import javax.annotation.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Lets monsters notice soldiers. Nothing is replaced: a monster that already hunts players in the ordinary way
 * gets one more target goal, ranked below every goal it has, which reuses the conditions of its own player goal.
 * Monsters with their own targeting code are left alone unless a tag or the settings name them.
 */
@EventBusSubscriber(modid = Bannerhost.ID)
public final class MonsterTargeting {
    private MonsterTargeting() {}

    /** Hunt soldiers even if they would not qualify by themselves. */
    public static final TagKey<EntityType<?>> ATTACKS = TagKey.create(Registries.ENTITY_TYPE, Bannerhost.id("attacks_soldiers"));
    /** Never hunt soldiers. Stronger than everything else. */
    public static final TagKey<EntityType<?>> IGNORES = TagKey.create(Registries.ENTITY_TYPE, Bannerhost.id("ignores_soldiers"));

    /** Monsters of other mods that blow themselves up. The creeper setting decides about them too. */
    public static final TagKey<EntityType<?>> CREEPERS = TagKey.create(Registries.ENTITY_TYPE, Bannerhost.id("creepers"));

    private static final Map<EntityType<?>, Boolean> ALLOWED = new HashMap<>();
    /** Settings and tags may change while the game runs, so answers are looked up again from time to time. */
    public static void forget() { ALLOWED.clear(); }

    static boolean allows(Mob mob) {
        if (!Config.MONSTERS.get() || (mob instanceof Creeper || mob.getType().is(CREEPERS)) && !Config.CREEPERS.get()) return false;
        return ALLOWED.computeIfAbsent(mob.getType(), t -> !t.is(IGNORES) && !listed(Config.MONSTER_DENY.get(), t));
    }

    private static boolean invited(EntityType<?> t) { return t.is(ATTACKS) || listed(Config.MONSTER_ALLOW.get(), t); }

    private static boolean listed(List<? extends String> list, EntityType<?> t) {
        for (var s : list) {
            if (s.startsWith("#")) { var id = ResourceLocation.tryParse(s.substring(1)); if (id != null && t.is(TagKey.create(Registries.ENTITY_TYPE, id))) return true; }
            else if (s.equals(String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(t)))) return true;
        }
        return false;
    }

    /** Last in line, so goals other mods add at the same moment are already there. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onJoin(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide || !(e.getEntity() instanceof Mob mob)) return;
        boolean invited = invited(mob.getType());
        // Neutral creatures keep their own rules about whom they are angry with.
        if (!invited && (!(mob instanceof Enemy) || mob instanceof NeutralMob)) return;
        NearestAttackableTargetGoal<?> own = null;
        int last = 0;
        for (var g : mob.targetSelector.getAvailableGoals()) {
            if (g.getGoal() instanceof SoldierTargetGoal) return;
            last = Math.max(last, g.getPriority());
            if (own == null && g.getGoal() instanceof NearestAttackableTargetGoal<?> n && huntsPlayers(mob, n)) own = n;
        }
        if (own == null && !invited) return;
        mob.targetSelector.addGoal(last + 1, new SoldierTargetGoal(mob, own));
    }

    /** Only the plain goal. A subclass has rules of its own that cannot be copied. The spider's rule is known: it hunts in the dark. */
    private static boolean huntsPlayers(Mob mob, NearestAttackableTargetGoal<?> g) {
        Class<?> type = SoldierTargetGoal.read(g, "f_26048_", null);
        return type != null && Player.class.isAssignableFrom(type) && (g.getClass() == NearestAttackableTargetGoal.class || mob instanceof Spider);
    }

    /** For tests and debugging. */
    @Nullable
    public static SoldierTargetGoal goalOf(Mob mob) {
        for (var g : mob.targetSelector.getAvailableGoals()) if (g.getGoal() instanceof SoldierTargetGoal s) return s;
        return null;
    }
}
