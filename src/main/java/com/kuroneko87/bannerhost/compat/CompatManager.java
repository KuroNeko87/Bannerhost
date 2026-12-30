// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.compat;

import com.kuroneko87.bannerhost.Bannerhost;
import net.neoforged.fml.ModList;
import javax.annotation.Nullable;

import java.util.*;

/** Starts optional modules. Whatever goes wrong in one of them ends here, not in a crash. */
public final class CompatManager {
    private CompatManager() {}

    private record Entry(String mod, String moduleClass) {}

    /** Only versions listed in TestedVersions start, unless an admin opts in. */
    private static final List<Entry> MODULES = List.of(
            new Entry("spell_engine", "com.kuroneko87.bannerhost.compat.spellengine.SpellEngineModule"),
            new Entry("bettercombat", "com.kuroneko87.bannerhost.compat.bettercombat.BetterCombatModule"),
            new Entry("bountiful", "com.kuroneko87.bannerhost.compat.bountiful.BountifulModule"),
            new Entry("curios", "com.kuroneko87.bannerhost.compat.curios.CuriosModule"),
            new Entry("numismaticoverhaul", "com.kuroneko87.bannerhost.compat.numismatic.NumismaticModule"));

    private static final Set<String> CAPABILITIES = new HashSet<>();
    public static final Map<String, String> STATUS = new LinkedHashMap<>();
    @Nullable private static SpellSupport spells;

    public static boolean has(String capability) { return CAPABILITIES.contains(capability); }
    @Nullable public static SpellSupport spells() { return spells; }
    @Nullable private static Trinkets trinkets;
    @Nullable public static Trinkets trinkets() { return trinkets; }
    public static void setTrinkets(Trinkets t) { trinkets = t; }
    public static void setSpells(SpellSupport s) { spells = s; }

    public static void load() {
        for (var m : MODULES) {
            String status;
            var container = ModList.get().getModContainerById(m.mod);
            if (container.isEmpty()) status = "not installed";
            else {
                String installed = container.get().getModInfo().getVersion().toString(), version = TestedVersions.effective(m.mod, installed);
                if (!TestedVersions.accepts(m.mod, installed)) status = "off, untested version " + version;
                else try {
                    var caps = ((CompatModule) Class.forName(m.moduleClass).getDeclaredConstructor().newInstance()).start();
                    CAPABILITIES.addAll(caps);
                    status = "on " + version + " " + new TreeSet<>(caps);
                } catch (Exception | LinkageError e) {
                    status = "off, failed to start: " + e;
                }
            }
            STATUS.put(m.mod, status);
            Bannerhost.LOG.info("Module {}: {}", m.mod, status);
        }
    }
}
