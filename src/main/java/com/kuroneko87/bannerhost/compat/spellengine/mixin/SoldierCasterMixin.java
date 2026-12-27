// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.compat.spellengine.mixin;

import com.kuroneko87.bannerhost.compat.spellengine.CastSync;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.spell_engine.internals.casting.SpellCast;
import net.spell_engine.internals.casting.SpellCaster;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Lets Spell Engine's own renderers see that a soldier is casting. The target is our class, so the soldier
 * itself never has to mention Spell Engine. Applied only by OptionalMixins.
 */
@Mixin(value = Soldier.class, remap = false)
public abstract class SoldierCasterMixin implements SpellCaster.Entity {
    @Unique private String bannerhost$raw = "";
    @Unique private SpellCast.Process bannerhost$process;

    @Override
    public SpellCast.Process getSpellCastProcess() {
        var me = (Soldier) (Object) this;
        var raw = me.castInfo();
        if (!raw.equals(bannerhost$raw)) {
            bannerhost$raw = raw;
            bannerhost$process = CastSync.read(me, raw);
        }
        return bannerhost$process;
    }
}
