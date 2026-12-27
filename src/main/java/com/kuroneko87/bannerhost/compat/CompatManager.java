// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.compat;

import com.kuroneko87.bannerhost.Bannerhost;
import net.minecraftforge.fml.ModList;
import javax.annotation.Nullable;

import java.util.*;

/** Starts optional modules. Whatever goes wrong in one of them ends here, not in a crash. */
public final class CompatManager {
    private CompatManager() {}

    private record Entry(String mod, Set<String> testedVersions, String moduleClass) {}

    /** Exact versions that were tested. Anything else stays off unless an admin opts in. */
    private static final List<Entry> MODULES = List.of(
            new Entry("spell_engine", Set.of("1.10.10+1.20.1"), "com.kuroneko87.bannerhost.compat.spellengine.SpellEngineModule"),
            new Entry("bettercombat", Set.of("1.9.0+1.20.1"), "com.kuroneko87.bannerhost.compat.bettercombat.BetterCombatModule"));

    private static final Set<String> CAPABILITIES = new HashSet<>();
    public static final Map<String, String> STATUS = new LinkedHashMap<>();
    @Nullable private static SpellSupport spells;

    public static boolean has(String capability) { return CAPABILITIES.contains(capability); }
    @Nullable public static SpellSupport spells() { return spells; }
    public static void setSpells(SpellSupport s) { spells = s; }

    public static void load() {
        for (var m : MODULES) {
            String status;
            var container = ModList.get().getModContainerById(m.mod);
            if (container.isEmpty()) status = "not installed";
            else {
                String version = System.getProperty("bannerhost.pretend." + m.mod, container.get().getModInfo().getVersion().toString());
                if (!m.testedVersions.contains(version) && !Boolean.getBoolean("bannerhost.allowUntested")) status = "off, untested version " + version;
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
