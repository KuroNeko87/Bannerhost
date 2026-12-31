// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.military;

import com.kuroneko87.bannerhost.api.formation.FormationMember;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * What a pack says about one adapter of another mod. It can only narrow: nothing here makes a creature obey that has no adapter,
 * or gives it an order its mod does not offer. If several files speak about one adapter, every restriction in them counts.
 */
public record UnitProfile(int schema, ResourceLocation adapter, boolean enabled, boolean onlyByHand, Optional<List<String>> orders, Optional<FormationMember.Role> role, Optional<Double> room) {
    private static final Codec<String> ORDER = Codec.STRING.validate(s -> List.of("follow", "guard", "attack").contains(s) ? DataResult.success(s) : DataResult.error(() -> "Unknown order " + s + ", there are follow, guard and attack"));
    private static final Codec<FormationMember.Role> ROLE = Codec.STRING.comapFlatMap(s -> { try { return DataResult.success(FormationMember.Role.valueOf(s.toUpperCase(Locale.ROOT))); } catch (IllegalArgumentException e) { return DataResult.error(() -> "Unknown role " + s + ", there are shield, melee, long_weapon, ranged and caster"); } }, r -> r.name().toLowerCase(Locale.ROOT));
    public static final Codec<UnitProfile> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, 1).fieldOf("schema").forGetter(UnitProfile::schema),
            ResourceLocation.CODEC.fieldOf("adapter").forGetter(UnitProfile::adapter),
            Codec.BOOL.optionalFieldOf("enabled", true).forGetter(UnitProfile::enabled),
            Codec.BOOL.optionalFieldOf("only_by_hand", false).forGetter(UnitProfile::onlyByHand),
            ORDER.listOf().optionalFieldOf("orders").forGetter(UnitProfile::orders),
            ROLE.optionalFieldOf("role").forGetter(UnitProfile::role),
            Codec.doubleRange(1.5, 8).optionalFieldOf("room").forGetter(UnitProfile::room)).apply(i, UnitProfile::new));

    public static List<UnitProfile> of(ResourceLocation adapter) { var all = JsonRegistry.UNIT_PROFILES.values(); return all.isEmpty() ? List.of() : all.values().stream().filter(p -> p.adapter.equals(adapter)).toList(); }
}
