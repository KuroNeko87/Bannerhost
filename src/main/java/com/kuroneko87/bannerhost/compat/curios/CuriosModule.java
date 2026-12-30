// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.compat.curios;

import com.kuroneko87.bannerhost.compat.CompatManager;
import com.kuroneko87.bannerhost.compat.CompatModule;
import com.kuroneko87.bannerhost.compat.Trinkets;
import com.kuroneko87.bannerhost.soldier.Soldier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Which places a soldier has is data: data/bannerhost/curios/entities/soldier.json. */
public final class CuriosModule implements CompatModule, Trinkets {
    private record Place(String id, IDynamicStackHandler in, int index) {}

    @Override
    public Set<String> start() throws Exception {
        CuriosApi.class.getMethod("getCuriosInventory", LivingEntity.class);
        CuriosApi.class.getMethod("isStackValid", SlotContext.class, ItemStack.class);
        CompatManager.setTrinkets(this);
        return Set.of("trinkets");
    }
    private static List<Place> all(Soldier s) {
        var out = new ArrayList<Place>();
        CuriosApi.getCuriosInventory(s).ifPresent(x -> x.getCurios().forEach((id, h) -> { var in = h.getStacks(); for (int i = 0; i < in.getSlots() && out.size() < MOST; i++) out.add(new Place(id, in, i)); }));
        return out;
    }
    @Override public List<String> places(Soldier s) { return all(s).stream().map(Place::id).toList(); }
    @Override public ItemStack get(Soldier s, int i) { var a = all(s); return i < a.size() ? a.get(i).in.getStackInSlot(a.get(i).index) : ItemStack.EMPTY; }
    /** A place that has gone, because a datapack changed while the screen was open, puts the item on the ground rather than losing it. */
    @Override public void set(Soldier s, int i, ItemStack x) { var a = all(s); if (i < a.size()) a.get(i).in.setStackInSlot(a.get(i).index, x); else if (!x.isEmpty()) s.spawnAtLocation(x); }
    @Override public boolean fits(Soldier s, int i, ItemStack x) { var a = all(s); return i < a.size() && CuriosApi.isStackValid(new SlotContext(a.get(i).id, s, a.get(i).index, false, true), x); }
}
