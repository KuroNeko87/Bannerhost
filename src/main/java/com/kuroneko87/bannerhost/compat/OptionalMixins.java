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
 * Decides whether an optional mixin exists at all. It is only named when a tested version of its mod is installed,
 * so without that mod there is nothing to apply and nothing that could fail. Any doubt means "no".
 */
public final class OptionalMixins implements IMixinConfigPlugin {
    /** An admin may allow untested versions, so the class the mixin needs must be there as well. */
    private enum Patch {
        SPELL_ENGINE("spell_engine", "SoldierCasterMixin", "net/spell_engine/internals/casting/SpellCaster$Entity.class"),
        BOUNTIFUL("bountiful", "BountifulKillMixin", "io/ejekta/bountiful/forge/BountifulModForge.class");
        final String mod, mixin, needs;
        Patch(String mod, String mixin, String needs) { this.mod = mod; this.mixin = mixin; this.needs = needs; }
    }
    private Patch patch = Patch.SPELL_ENGINE;

    /** Each optional mod has its own mixin file with its own package. */
    @Override public void onLoad(String mixinPackage) { patch = mixinPackage.contains(".bountiful.") ? Patch.BOUNTIFUL : Patch.SPELL_ENGINE; }

    @Override public List<String> getMixins() {
        try {
            var file = LoadingModList.get().getModFileById(patch.mod);
            if (file == null) return List.of();
            var version = file.getMods().stream().filter(m -> m.getModId().equals(patch.mod)).findFirst().map(m -> m.getVersion().toString()).orElse("");
            return TestedVersions.accepts(patch.mod, version) && Files.exists(file.getFile().findResource(patch.needs)) ? List.of(patch.mixin) : List.of();
        } catch (RuntimeException | LinkageError e) {
            return List.of();
        }
    }
    @Override public String getRefMapperConfig() { return null; }
    @Override public boolean shouldApplyMixin(String target, String mixin) { return true; }
    @Override public void acceptTargets(Set<String> mine, Set<String> others) {}
    @Override public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
    @Override public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}
