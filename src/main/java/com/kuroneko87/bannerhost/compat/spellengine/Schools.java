// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.compat.spellengine;

import com.kuroneko87.bannerhost.combat.BowAction;
import com.kuroneko87.bannerhost.military.SoldierClass;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.resources.ResourceKey;
import net.spell_engine.api.spell.registry.SpellRegistry;
import net.spell_power.api.SpellPower;
import net.spell_power.api.SpellSchool;

import java.util.HashMap;
import java.util.Map;

/** How strong one soldier is in each school his spells belong to. Looked up again once a second, since equipment changes rarely. */
final class Schools {
    private final SoldierClass type;
    private final Map<SpellSchool, Double> power = new HashMap<>();
    private double best;
    private int again;

    Schools(SoldierClass type) { this.type = type; }

    /**
     * How strong he is. Archers' spells are worth what the bow says, and some mods (Weapon Leveling 3.2.0) take that
     * number off every bow. A soldier who shoots then counts with the damage of his own arrows instead of with nothing.
     */
    static SpellPower.Result power(Soldier s, SpellSchool school) {
        var x = SpellPower.getSpellPower(school, s);
        if (x.baseValue() > 0 || school.archetype != SpellSchool.Archetype.ARCHERY || !BowAction.shoots(s.getMainHandItem())) return x;
        return new SpellPower.Result(school, ARROW * BowAction.skill(s).damage(), x.criticalChance(), x.criticalDamage());
    }
    /** An ordinary arrow from a fully drawn bow. */
    private static final double ARROW = 6;

    boolean strongest(Soldier s, SpellSchool school) {
        if (s.tickCount >= again) {
            again = s.tickCount + 20; power.clear(); best = 0;
            for (var use : type.spells()) {
                if (!use.strongestSchool()) continue;
                var h = SpellRegistry.from(s.level()).getHolder(ResourceKey.create(SpellRegistry.KEY, use.id())).orElse(null);
                if (h != null) best = Math.max(best, power.computeIfAbsent(h.value().school, k -> power(s, k).baseValue()));
            }
        }
        return power.getOrDefault(school, 0.0) >= best - 1e-6;
    }
}
