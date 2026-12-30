// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.servertest;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.combat.WeaponProfiles;
import com.kuroneko87.bannerhost.combat.Wielding;
import com.kuroneko87.bannerhost.military.ClassRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;

import java.util.*;

import static com.kuroneko87.bannerhost.servertest.ServerTests.*;

/** Not a test: writes down facts about the weapons of installed mods, for tags and documents. */
final class Survey {
    static void add(Script t) {
        t.section("survey").run(() -> {
            at = nextSite(); var s = soldier(at, 0, 0, "t:red", "bannerhost:militia", null, null); s.setNoAi(true);
            var out = new ArrayList<String>();
            for (var i : BuiltInRegistries.ITEM) {
                var x = new ItemStack(i); var id = BuiltInRegistries.ITEM.getKey(i);
                if (!Wielding.isWeapon(x) || id.getNamespace().equals("minecraft")) continue;
                String penalty = "?";
                try { penalty = String.valueOf(i.getClass().getMethod("hasTwoHandedPenalty", ItemStack.class).invoke(i, x)); } catch (ReflectiveOperationException e) { }
                var may = new StringBuilder();
                for (var c : List.of("man_at_arms", "spearman", "pikeman", "halberdier")) if (ClassRegistry.get(Bannerhost.id(c)).allows(EquipmentSlot.MAINHAND, x)) may.append(c.charAt(0));
                var p = WeaponProfiles.of(x, s);
                out.add(id + "\t" + i.getClass().getSimpleName() + "\t" + penalty + "\t" + p.source() + "\t" + p.twoHanded() + "\t" + p.category() + "\t" + may + "\t" + Wielding.modifiers(x, EquipmentSlot.MAINHAND).entries().stream().map(e -> e.getKey().unwrapKey().get().location().getPath() + "=" + Math.round(e.getValue().amount() * 100) / 100.0).sorted().toList());
            }
            try { java.nio.file.Files.write(java.nio.file.Path.of("survey.tsv"), out); } catch (java.io.IOException e) { throw new RuntimeException(e); }
            s.discard();
        }).check("written", () -> true, () -> "");
    }
}
