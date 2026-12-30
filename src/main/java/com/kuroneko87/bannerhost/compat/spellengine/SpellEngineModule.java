// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.compat.spellengine;

import com.kuroneko87.bannerhost.allegiance.Allegiance;
import com.kuroneko87.bannerhost.allegiance.Stance;
import com.kuroneko87.bannerhost.combat.CombatAction;
import com.kuroneko87.bannerhost.compat.CompatManager;
import com.kuroneko87.bannerhost.compat.CompatModule;
import com.kuroneko87.bannerhost.compat.SpellSupport;
import com.kuroneko87.bannerhost.military.SoldierClass;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.spell_engine.internals.SpellExecution;
import net.spell_engine.internals.cost.SpellCooldownManager;
import net.spell_engine.internals.delivery.SpellDelivery;
import net.spell_engine.internals.target.EntityRelations;
import net.spell_engine.internals.target.SpellTarget;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

public final class SpellEngineModule implements CompatModule, SpellSupport {
    @Override
    public Set<String> start() throws Exception {
        // These are internals. Fail here, once and readably, rather than in the middle of a battle.
        SpellDelivery.class.getMethod("resolveAndDeliver", Level.class, LivingEntity.class, Holder.class,
                SpellTarget.SearchResult.class, SpellExecution.ImpactContext.class, Consumer.class);
        SpellTarget.class.getMethod("findTargets", LivingEntity.class, Holder.class, SpellTarget.SearchResult.class, boolean.class);

        // Spell Engine asks team rules before its own lists. Soldiers are not pets, so this rule decides.
        EntityRelations.registerTeamMatcher("bannerhost", (from, to) -> {
            if (!Allegiance.concerns(from, to)) return null;
            if (Allegiance.stance(from, to) == Stance.ALLY) return new EntityRelations.TeamRelation(true, false);
            if (Allegiance.mayHarm(from, to)) return new EntityRelations.TeamRelation(false, true);
            return new EntityRelations.TeamRelation(true, true); // neutral: friendly, so area spells spare it
        });
        CompatManager.setSpells(this);
        return Set.of("spell_casting", "spell_relations");
    }

    @Override
    public List<CombatAction> actionsFor(Soldier soldier, SoldierClass type) {
        var cooldowns = new SpellCooldownManager(soldier);
        var list = new ArrayList<CombatAction>();
        var schools = new Schools(type);
        for (var use : type.spells()) list.add(new SpellCastAction(use, cooldowns, type.castCost(), list.isEmpty(), schools));
        return list;
    }
}
