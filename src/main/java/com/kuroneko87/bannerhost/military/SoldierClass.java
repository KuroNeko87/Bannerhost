// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.military;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.kuroneko87.bannerhost.economy.Cost;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/** A military class as read from data. Attributes are bonuses on top of real equipment, not fixed statistics. */
public record SoldierClass(int schema, List<String> requiredMods, List<String> requiredCapabilities, Optional<ResourceLocation> fallback,
                           Map<ResourceLocation, Double> attributes, List<SpellUse> spells, String castCost, int tier,
                           Map<String, Gear> equipment, int experiencePerHit, float projectileDamage, Ranged ranged, Abilities abilities) {
    public static final Codec<SoldierClass> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, 1).fieldOf("schema").forGetter(SoldierClass::schema),
            StrictField.of(Codec.STRING.listOf(), "required_mods", List.of()).forGetter(SoldierClass::requiredMods),
            StrictField.of(Codec.STRING.listOf(), "required_capabilities", List.of()).forGetter(SoldierClass::requiredCapabilities),
            StrictField.of(ResourceLocation.CODEC.xmap(Optional::of, Optional::get), "fallback", Optional.<ResourceLocation>empty()).forGetter(SoldierClass::fallback),
            StrictField.of(Codec.unboundedMap(ResourceLocation.CODEC, Codec.DOUBLE), "attributes", Map.of()).forGetter(SoldierClass::attributes),
            StrictField.of(SpellUse.CODEC.listOf(), "spells", List.of()).forGetter(SoldierClass::spells),
            StrictField.of(StrictField.oneOf("free", "soldier", "squad"), "cast_cost", "free").forGetter(SoldierClass::castCost),
            StrictField.of(Codec.intRange(1, 100), "tier", 1).forGetter(SoldierClass::tier),
            StrictField.of(Codec.unboundedMap(StrictField.oneOf("mainhand", "offhand", "head", "chest", "legs", "feet"), Gear.CODEC), "equipment", Map.of()).forGetter(SoldierClass::equipment),
            StrictField.of(Codec.intRange(0, 1000), "experience_per_hit", 3).forGetter(SoldierClass::experiencePerHit),
            StrictField.of(Codec.floatRange(0, 10), "projectile_damage_taken", 1F).forGetter(SoldierClass::projectileDamage),
            StrictField.of(Ranged.CODEC, "ranged", Ranged.PLAIN).forGetter(SoldierClass::ranged),
            StrictField.of(Abilities.CODEC, "abilities", Abilities.NONE).forGetter(SoldierClass::abilities)
    ).apply(i, SoldierClass::new));

    /** What only this class can do hand to hand. Zero or absent means not at all. */
    public record Abilities(float armorIgnored, Leap leap, Brace brace, HeavyBlow heavyBlow) {
        public static final Abilities NONE = new Abilities(0, new Leap(0, 0, 80), new Brace(0, 0), new HeavyBlow(0, 0));
        static final Codec<Abilities> CODEC = RecordCodecBuilder.create(i -> i.group(
                StrictField.of(Codec.floatRange(0, 100), "armor_ignored", 0F).forGetter(Abilities::armorIgnored),
                StrictField.of(Leap.CODEC, "leap", new Leap(0, 0, 80)).forGetter(Abilities::leap),
                StrictField.of(Brace.CODEC, "brace", new Brace(0, 0)).forGetter(Abilities::brace),
                StrictField.of(HeavyBlow.CODEC, "heavy_blow", new HeavyBlow(0, 0)).forGetter(Abilities::heavyBlow)).apply(i, Abilities::new));
    }
    /** Jumps at an enemy between these distances, no more often than every so many ticks. */
    public record Leap(float from, float to, int cooldown) {
        static final Codec<Leap> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.floatRange(0, 16).fieldOf("from").forGetter(Leap::from), Codec.floatRange(0, 16).fieldOf("to").forGetter(Leap::to),
                StrictField.of(Codec.intRange(1, 12000), "cooldown", 80).forGetter(Leap::cooldown)).apply(i, Leap::new));
    }
    /** More damage to an enemy who comes at him while he keeps his place, and the enemy is slowed. */
    public record Brace(float damage, int slowTicks) {
        static final Codec<Brace> CODEC = RecordCodecBuilder.create(i -> i.group(StrictField.of(Codec.floatRange(0, 100), "damage", 0F).forGetter(Brace::damage),
                StrictField.of(Codec.intRange(0, 1200), "slow_ticks", 0).forGetter(Brace::slowTicks)).apply(i, Brace::new));
    }
    /** Every so many swings one that does more damage, hits everybody in front of him and beats a shield down. */
    public record HeavyBlow(int every, float damage) {
        static final Codec<HeavyBlow> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.intRange(0, 100).fieldOf("every").forGetter(HeavyBlow::every),
                StrictField.of(Codec.floatRange(0, 100), "damage", 0F).forGetter(HeavyBlow::damage)).apply(i, HeavyBlow::new));
    }

    /** Skill with bow and crossbow. Damage and drawing time are factors, spread is Minecraft's own measure of inaccuracy, range is in blocks. */
    public record Ranged(float damage, float drawTime, float spread, float range) {
        public static final Ranged PLAIN = new Ranged(1, 1, 2, 20);
        static final Codec<Ranged> CODEC = RecordCodecBuilder.create(i -> i.group(
                StrictField.of(Codec.floatRange(0, 100), "damage", 1F).forGetter(Ranged::damage),
                StrictField.of(Codec.floatRange(0.1F, 10), "draw_time", 1F).forGetter(Ranged::drawTime),
                StrictField.of(Codec.floatRange(0, 20), "spread", 2F).forGetter(Ranged::spread),
                StrictField.of(Codec.floatRange(4, 48), "range", 20F).forGetter(Ranged::range)).apply(i, Ranged::new));
    }

    /** What may go into one slot. An empty "allow" means anything that is not denied. */
    public record Gear(List<String> allow, List<String> deny) {
        static final Codec<Gear> CODEC = RecordCodecBuilder.create(i -> i.group(
                StrictField.of(Codec.STRING.listOf(), "allow", List.of()).forGetter(Gear::allow),
                StrictField.of(Codec.STRING.listOf(), "deny", List.of()).forGetter(Gear::deny)).apply(i, Gear::new));
    }

    public boolean allows(EquipmentSlot slot, ItemStack stack) {
        var g = equipment.get(slot.getName());
        if (stack.isEmpty() || g == null) return true;
        return g.deny.stream().noneMatch(w -> Cost.ItemMatch.test(w, stack)) && (g.allow.isEmpty() || g.allow.stream().anyMatch(w -> Cost.ItemMatch.test(w, stack)));
    }

    public static Component name(ResourceLocation id) { return Component.translatableWithFallback("class." + id.getNamespace() + "." + id.getPath().replace('/', '.'), id.getPath().replace('_', ' ').replace('/', ' ')); }

    /**
     * @param keepDistance whether he fights from where this spell reaches. False for a spell cast in passing by somebody who fights hand to hand
     * @param strongestSchool only while its school is the one his equipment makes strongest, so the staff decides which spells he casts
     */
    public record SpellUse(ResourceLocation id, String use, float allyHealthBelow, int minWounded, float priority, boolean keepDistance, boolean strongestSchool) {
        public static final Codec<SpellUse> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("id").forGetter(SpellUse::id),
                StrictField.oneOf("attack", "heal").fieldOf("use").forGetter(SpellUse::use),
                StrictField.of(Codec.floatRange(0, 1), "ally_health_below", 0.75F).forGetter(SpellUse::allyHealthBelow),
                StrictField.of(Codec.intRange(1, 64), "min_wounded", 1).forGetter(SpellUse::minWounded),
                StrictField.of(Codec.FLOAT, "priority", 5F).forGetter(SpellUse::priority),
                StrictField.of(Codec.BOOL, "keep_distance", true).forGetter(SpellUse::keepDistance),
                StrictField.of(Codec.BOOL, "strongest_school", false).forGetter(SpellUse::strongestSchool)
        ).apply(i, SpellUse::new));
    }
}
