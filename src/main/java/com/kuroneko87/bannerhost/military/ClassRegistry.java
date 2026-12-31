// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.military;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.compat.CompatManager;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import javax.annotation.Nullable;

import java.util.*;

/**
 * Loads classes and swaps them in as one step. A broken file keeps its previous good version. If the result
 * would be unusable, the whole previous set stays.
 */
@net.neoforged.fml.common.EventBusSubscriber(modid = Bannerhost.ID)
public final class ClassRegistry extends SimpleJsonResourceReloadListener {
    /** What a soldier counts as when nothing else is known. Not the first class of the tree, which is the recruit: soldiers of older worlds must not lose anything. */
    public static final ResourceLocation DEFAULT = Bannerhost.id("militia");
    private static final SoldierClass BUILT_IN = new SoldierClass(1, List.of(), List.of(), Optional.empty(), Map.of(), List.of(), "free", 1, Map.of(), 3, 1F, SoldierClass.Ranged.PLAIN, SoldierClass.Abilities.NONE);

    private static volatile Map<ResourceLocation, SoldierClass> classes = Map.of();
    private static volatile int generation;
    public static volatile List<String> lastErrors = List.of();

    private ClassRegistry() { super(new Gson(), "military_class"); }

    @SubscribeEvent
    public static void onReload(AddReloadListenerEvent e) {
        e.addListener(new ClassRegistry());
        e.addListener(JsonRegistry.PROMOTIONS.listener());
        e.addListener(JsonRegistry.RECRUITMENTS.listener());
        e.addListener(JsonRegistry.POOLS.listener());
        e.addListener(JsonRegistry.LOADOUTS.listener());
        e.addListener(JsonRegistry.RANKS.listener());
        e.addListener(JsonRegistry.MORALE.listener());
        e.addListener(JsonRegistry.UNIT_PROFILES.listener());
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        var errors = new ArrayList<String>();
        var next = new HashMap<ResourceLocation, SoldierClass>();
        files.forEach((id, json) -> {
            var result = SoldierClass.CODEC.parse(JsonOps.INSTANCE, json);
            result.result().ifPresentOrElse(c -> next.put(id, c), () -> {
                errors.add(id + ": " + result.error().map(p -> p.message()).orElse("unreadable"));
                var old = classes.get(id);
                if (old != null) next.put(id, old);
            });
        });
        next.forEach((id, c) -> { if (loops(id, next)) errors.add(id + ": fallback chain loops"); });
        next.keySet().removeIf(id -> loops(id, next));
        if (!next.containsKey(DEFAULT) && !classes.isEmpty()) {
            errors.add("No usable " + DEFAULT + ". Keeping all previous classes.");
        } else {
            classes = Map.copyOf(next);
            generation++;
        }
        lastErrors = List.copyOf(errors);
        errors.forEach(m -> Bannerhost.LOG.error("Military class {}", m));
        Bannerhost.LOG.info("{} military classes, {} usable", classes.size(), classes.keySet().stream().filter(ClassRegistry::available).count());
    }

    private static boolean loops(ResourceLocation id, Map<ResourceLocation, SoldierClass> in) {
        var seen = new HashSet<ResourceLocation>();
        for (@Nullable ResourceLocation at = id; at != null; at = in.containsKey(at) ? in.get(at).fallback().orElse(null) : null)
            if (!seen.add(at)) return true;
        return false;
    }

    public static int generation() { return generation; }
    /** Makes soldiers look again, for example after a capability was lost at run time. */
    public static void invalidate() { generation++; }
    public static SoldierClass get(ResourceLocation id) { return classes.getOrDefault(id, BUILT_IN); }
    public static boolean exists(ResourceLocation id) { return classes.containsKey(id); }

    /** Whether the mods it needs are there at all. */
    public static boolean installed(ResourceLocation id) { return get(id).requiredMods().stream().allMatch(ModList.get()::isLoaded); }

    /** An installed mod is not enough: the adapter must have started as well. */
    public static boolean available(ResourceLocation id) {
        var c = classes.get(id);
        return c != null && c.requiredMods().stream().allMatch(ModList.get()::isLoaded)
                && c.requiredCapabilities().stream().allMatch(CompatManager::has);
    }

    public static ResourceLocation resolve(ResourceLocation wanted) {
        for (@Nullable ResourceLocation at = wanted; at != null; at = classes.containsKey(at) ? classes.get(at).fallback().orElse(null) : null)
            if (available(at)) return at;
        return DEFAULT;
    }
}
