// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.host;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import javax.annotation.Nullable;

import java.util.UUID;

/**
 * One purchase, written to disk at once. Players and chunks are saved at different moments, so after a crash one
 * may remember the purchase and the other not. The player's own file says whether the price was really paid;
 * this record says what to give or take back.
 */
public final class Transaction {
    public enum Kind { RECRUIT, PROMOTE, LOADOUT, TRAVEL }

    public final UUID id;
    public final UUID payer;
    public final UUID soldier;
    public final Kind kind;
    /** RECRUIT: the whole soldier. PROMOTE: From, To, Experience. LOADOUT: Items. TRAVEL: the whole soldier as he arrived. */
    public final CompoundTag detail;
    public final String dimension;
    public final BlockPos pos;
    /** Null until the server has restarted and looked into the payer's file. */
    @Nullable public Boolean paid;

    // Only while running: which files have been written since the purchase.
    transient boolean playerSaved, worldSaved;
    /** TRAVEL only: the dimension he left, which must be written as well. Null once it is. */
    @Nullable transient String left;
    transient long settledAt;

    public Transaction(UUID id, UUID payer, UUID soldier, Kind kind, CompoundTag detail, String dimension, BlockPos pos) {
        this.id = id; this.payer = payer; this.soldier = soldier; this.kind = kind; this.detail = detail; this.dimension = dimension; this.pos = pos;
    }

    CompoundTag save() {
        var t = new CompoundTag();
        t.putUUID("Id", id); t.putUUID("Payer", payer); t.putUUID("Soldier", soldier); t.putString("Kind", kind.name());
        t.put("Detail", detail); t.putString("Dimension", dimension); t.putLong("Pos", pos.asLong());
        if (paid != null) t.putBoolean("Paid", paid);
        return t;
    }

    static Transaction load(CompoundTag t) {
        var x = new Transaction(t.getUUID("Id"), t.getUUID("Payer"), t.getUUID("Soldier"), Kind.valueOf(t.getString("Kind")), t.getCompound("Detail"), t.getString("Dimension"), BlockPos.of(t.getLong("Pos")));
        if (t.contains("Paid")) x.paid = t.getBoolean("Paid");
        return x;
    }
}
