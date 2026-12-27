// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.compat.spellengine;

import com.google.gson.Gson;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.spell_engine.internals.casting.SpellCast;
import javax.annotation.Nullable;

/** Spell Engine's own compact cast format, carried in one synced text field of the soldier. */
public final class CastSync {
    private CastSync() {}
    private static final Gson GSON = new Gson();

    @Nullable
    public static SpellCast.Process read(Soldier s, String raw) {
        if (raw.isEmpty()) return null;
        try {
            return SpellCast.Process.fromSync(s, s.level(), GSON.fromJson(raw, SpellCast.Process.SyncFormat.class), null, s.level().getGameTime());
        } catch (RuntimeException e) {
            return null; // a spell this client does not know
        }
    }
}
