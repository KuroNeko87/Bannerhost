// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.military;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.kuroneko87.bannerhost.Bannerhost;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.*;

/** One folder of data files. A broken file keeps its previous good version. */
public final class JsonRegistry<T> {
    public static final JsonRegistry<Promotion> PROMOTIONS = new JsonRegistry<>("promotion", Promotion.CODEC);
    public static final JsonRegistry<Recruitment> RECRUITMENTS = new JsonRegistry<>("recruitment", Recruitment.CODEC);
    public static final JsonRegistry<RecruitmentPool> POOLS = new JsonRegistry<>("recruitment_pool", RecruitmentPool.CODEC);
    public static final JsonRegistry<Loadout> LOADOUTS = new JsonRegistry<>("loadout", Loadout.CODEC);
    public static final JsonRegistry<Rank> RANKS = new JsonRegistry<>("military_rank", Rank.CODEC);
    public static final JsonRegistry<MoraleRules> MORALE = new JsonRegistry<>("morale", MoraleRules.CODEC);

    public static final JsonRegistry<UnitProfile> UNIT_PROFILES = new JsonRegistry<>("unit_profile", UnitProfile.CODEC);

    private final String folder;
    private final Codec<T> codec;
    private volatile Map<ResourceLocation, T> values = Map.of();
    public volatile List<String> lastErrors = List.of();

    private JsonRegistry(String folder, Codec<T> codec) { this.folder = folder; this.codec = codec; }

    public Map<ResourceLocation, T> values() { return values; }

    SimpleJsonResourceReloadListener listener() {
        return new SimpleJsonResourceReloadListener(new Gson(), folder) {
            @Override protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager m, ProfilerFiller p) {
                var next = new TreeMap<ResourceLocation, T>(); var errors = new ArrayList<String>();
                files.forEach((id, json) -> {
                    var r = codec.parse(JsonOps.INSTANCE, json);
                    r.result().ifPresentOrElse(v -> next.put(id, v), () -> {
                        errors.add(id + ": " + r.error().map(e -> e.message()).orElse("unreadable"));
                        if (values.containsKey(id)) next.put(id, values.get(id));
                    });
                });
                values = Collections.unmodifiableMap(next);
                lastErrors = List.copyOf(errors);
                errors.forEach(e -> Bannerhost.LOG.error("{} {}", folder, e));
            }
        };
    }
}
