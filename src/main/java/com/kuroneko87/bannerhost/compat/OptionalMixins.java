// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.compat;

import net.minecraftforge.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.nio.file.Files;
import java.util.List;
import java.util.Set;

/**
 * Decides whether the Spell Engine mixin exists at all. It is only named when a tested version is installed,
 * so without Spell Engine there is nothing to apply and nothing that could fail. Any doubt means "no".
 */
public final class OptionalMixins implements IMixinConfigPlugin {
    @Override public List<String> getMixins() {
        try {
            var file = LoadingModList.get().getModFileById("spell_engine");
            if (file == null) return List.of();
            var version = file.getMods().stream().filter(m -> m.getModId().equals("spell_engine")).findFirst().map(m -> m.getVersion().toString()).orElse("");
            // An admin may allow untested versions, so also make sure the interface is still there.
            var needed = file.getFile().findResource("net/spell_engine/internals/casting/SpellCaster$Entity.class");
            return TestedVersions.accepts("spell_engine", version) && Files.exists(needed) ? List.of("SoldierCasterMixin") : List.of();
        } catch (RuntimeException | LinkageError e) {
            return List.of();
        }
    }
    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public boolean shouldApplyMixin(String target, String mixin) { return true; }
    @Override public void acceptTargets(Set<String> mine, Set<String> others) {}
    @Override public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
    @Override public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}
