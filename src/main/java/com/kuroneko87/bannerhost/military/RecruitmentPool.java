// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.military;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.Config;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * Who comes to boards of one kind. Different places can use different pools. Entries whose class or equipment needs
 * an absent mod are skipped. Zero places or minutes mean the value from the settings.
 */
public record RecruitmentPool(int schema, List<Entry> entries, int ownPlaces, int ownMinutes) {
    public static final ResourceLocation DEFAULT = Bannerhost.id("common");
    public static final int MOST = 6;
    private static final RecruitmentPool NOBODY = new RecruitmentPool(1, List.of(), 0, 0);

    public record Entry(ResourceLocation recruitment, int weight) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("recruitment").forGetter(Entry::recruitment),
                StrictField.of(Codec.intRange(1, 10000), "weight", 1).forGetter(Entry::weight)).apply(i, Entry::new));
    }

    public static final Codec<RecruitmentPool> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, 1).fieldOf("schema").forGetter(RecruitmentPool::schema),
            Entry.CODEC.listOf().fieldOf("entries").forGetter(RecruitmentPool::entries),
            StrictField.of(Codec.intRange(1, MOST), "places", 0).forGetter(RecruitmentPool::ownPlaces),
            StrictField.of(Codec.intRange(1, 10000), "minutes_per_recruit", 0).forGetter(RecruitmentPool::ownMinutes)).apply(i, RecruitmentPool::new));

    /** A board whose pool has disappeared from the data works like a common one. */
    public static RecruitmentPool get(ResourceLocation id) {
        var all = JsonRegistry.POOLS.values();
        return all.getOrDefault(id, all.getOrDefault(DEFAULT, NOBODY));
    }

    public int places() { return ownPlaces > 0 ? ownPlaces : Config.BOARD_PLACES.get(); }
    public int minutes() { return ownMinutes > 0 ? ownMinutes : Config.RECRUIT_MINUTES.get(); }
    public List<Entry> open() { return entries.stream().filter(e -> { var r = JsonRegistry.RECRUITMENTS.values().get(e.recruitment); return r != null && r.available(); }).toList(); }

    public static Component title(ResourceLocation id) {
        var board = Component.translatable("block.bannerhost.recruitment_board");
        if (id.equals(DEFAULT)) return board;
        return board.append(": ").append(Component.translatableWithFallback("recruitment_pool." + id.getNamespace() + "." + id.getPath().replace('/', '.'), id.getPath().replace('_', ' ').replace('/', ' ')));
    }
}
