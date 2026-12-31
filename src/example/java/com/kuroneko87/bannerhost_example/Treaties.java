// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost_example;

import com.kuroneko87.bannerhost.api.diplomacy.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/** Mercenaries of two owners who have a treaty do not fight each other, whatever their employers think. */
public final class Treaties implements AllegianceProvider {
    public static final Set<Set<UUID>> SIGNED = new HashSet<>();
    @Override public boolean speaksFor(EntityType<?> t) { return t == Mercenary.TYPE.get(); }
    @Override @Nullable public Relationship relationship(Entity a, Entity b) {
        return a instanceof Mercenary x && b instanceof Mercenary y && x.owner != null && y.owner != null && !x.owner.equals(y.owner) && SIGNED.contains(Set.of(x.owner, y.owner)) ? Relationship.NEUTRAL : null;
    }
}
