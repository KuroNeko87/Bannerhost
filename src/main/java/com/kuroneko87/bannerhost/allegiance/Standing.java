// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.allegiance;

import net.minecraft.nbt.CompoundTag;
import javax.annotation.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Where a soldier stands. Four separate ideas that must not be merged:
 * owner (whose property), commanders (who may give orders), faction (whom it fights for)
 * and, outside this class, diplomacy between factions. All of them may be absent.
 */
public final class Standing {
    @Nullable public UUID owner;
    public final Set<UUID> commanders = new HashSet<>();
    /** For example "bannerhost:red_host". Null means "whatever the owner's side is". */
    @Nullable public String faction;

    @Nullable private UUID sideOf;
    @Nullable private String ownSide;

    /** The side used for friend-or-foe. A faction outranks the owner. */
    @Nullable public String side() {
        if (faction != null) return faction;
        if (owner == null) return null;
        // Asked for everybody around, many times a tick. A crowd of 500 spent most of its memory on this text.
        if (owner != sideOf) { sideOf = owner; ownSide = "player:" + owner; }
        return ownSide;
    }

    public boolean mayCommand(UUID player) {
        return player.equals(owner) || commanders.contains(player);
    }

    public void save(CompoundTag tag) {
        if (owner != null) tag.putUUID("Owner", owner);
        if (faction != null) tag.putString("Faction", faction);
        var list = new CompoundTag();
        int i = 0;
        for (var c : commanders) list.putUUID(Integer.toString(i++), c);
        tag.put("Commanders", list);
    }

    public void load(CompoundTag tag) {
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        faction = tag.contains("Faction") ? tag.getString("Faction") : null;
        commanders.clear();
        var list = tag.getCompound("Commanders");
        for (var k : list.getAllKeys()) commanders.add(list.getUUID(k));
    }
}
