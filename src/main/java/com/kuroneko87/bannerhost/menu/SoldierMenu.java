// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.menu;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.compat.CompatManager;
import com.kuroneko87.bannerhost.economy.Market;
import com.kuroneko87.bannerhost.host.HostStore;
import com.kuroneko87.bannerhost.host.Order;
import com.kuroneko87.bannerhost.host.RosterEntry;
import com.kuroneko87.bannerhost.military.ClassRegistry;
import com.kuroneko87.bannerhost.military.Rank;
import com.kuroneko87.bannerhost.soldier.Soldier;
import com.kuroneko87.bannerhost.net.Write;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Equipment, pack, orders and offers of one soldier. Uses only Minecraft's own menu packets: a client can click a
 * slot or press a numbered button, and the server decides what that means. The slots are the soldier's real
 * slots, not a copy, so nothing can be lost or doubled when the screen closes early.
 */
public final class SoldierMenu extends AbstractContainerMenu {
    public static final int FOLLOW = 0, GUARD = 1, DISMISS = 2, OFFERS = 10;
    public static final EquipmentSlot[] GEAR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};
    private static final int PACK = 9, OWN = GEAR.length + PACK;

    @Nullable public final Soldier soldier;
    public final List<Market.Offer> offers;
    public final ContainerData data;
    private final Player player;
    private Component className = Component.empty();
    private long dismissUntil, lastButton;
    private int reach = 8;

    public static void open(ServerPlayer p, Soldier s) { open(p, s, 8); }
    /** @param reach how far away he may be. The army screen opens it from a distance. */
    public static void open(ServerPlayer p, Soldier s, int reach) {
        if (s.viewer != null && s.viewer != p && s.viewer.containerMenu instanceof SoldierMenu m && m.soldier == s) { p.displayClientMessage(Component.translatable("bannerhost.refused.busy"), true); return; }
        var offers = Market.offers(p, s);
        s.viewer = p;
        p.openMenu(new SimpleMenuProvider((id, inv, who) -> { var m = new SoldierMenu(id, inv, s, offers); m.reach = reach; return m; }, s.getName()), b -> describe(s, offers, b));
    }

    /** What the client cannot know by itself. That includes the class. */
    public static void describe(Soldier s, List<Market.Offer> offers, RegistryFriendlyByteBuf b) {
        b.writeVarInt(s.getId());
        Write.list(b, offers, (x, o) -> { x.writeEnum(o.kind()); x.writeResourceLocation(o.id()); Write.text(x, o.title()); Write.text(x, o.price()); Write.maybe(x, o.reason()); });
        Write.text(b, Rank.title(s.intendedClass(), s.service));
        Write.list(b, places(s), (x, id) -> x.writeUtf(id));
    }

    /** Client side. */
    public SoldierMenu(int id, Inventory inv, RegistryFriendlyByteBuf b) {
        this(id, inv, inv.player.level().getEntity(b.readVarInt()) instanceof Soldier s ? s : null,
                Write.list(b, x -> new Market.Offer(x.readEnum(Market.Kind.class), x.readResourceLocation(), Write.text(x), Write.text(x), Write.maybe(x))),
                new SimpleContainer(OWN), new SimpleContainerData(10));
        className = Write.text(b);
        trinkets(Write.list(b, x -> x.readUtf()), null);
    }
    private SoldierMenu(int id, Inventory inv, Soldier s, List<Market.Offer> offers) { this(id, inv, s, offers, new Carried(s), new Numbers(s)); trinkets(places(s), s); ((Numbers) data).menu = this; className = Rank.title(s.intendedClass(), s.service); }

    private SoldierMenu(int id, Inventory inv, @Nullable Soldier s, List<Market.Offer> offers, Container gear, ContainerData data) {
        super(Bannerhost.SOLDIER_MENU.get(), id);
        soldier = s; this.offers = offers; this.data = data; player = inv.player;
        for (int i = 0; i < GEAR.length; i++) addSlot(new GearSlot(gear, i, i < 4 ? 8 : 80, i < 4 ? 18 + i * 18 : 18 + (i - 4) * 18));
        for (int i = 0; i < PACK; i++) addSlot(new Slot(gear, GEAR.length + i, 8 + i * 18, 94));
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, 9 + r * 9 + c, 8 + c * 18, 126 + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 8 + c * 18, 184));
        addDataSlots(data);
    }

    private static List<String> places(Soldier s) { var t = CompatManager.trinkets(); return t == null ? List.of() : t.places(s); }

    /** Places from Curios, below the pack. They come last, so all other slots keep their numbers. */
    private void trinkets(List<String> places, @Nullable Soldier s) {
        extra = places.size();
        if (extra == 0) return;
        for (int i = 0; i < slots.size(); i++) if (i >= OWN) slots.set(i, lower(slots.get(i)));
        var in = s == null ? new SimpleContainer(extra) : new Worn(s, extra);
        for (int i = 0; i < extra; i++) addSlot(new TrinketSlot(in, i, places.get(i)));
    }
    /** A slot's place is final, so the player's own slots are made again further down. */
    private static Slot lower(Slot old) { var x = new Slot(old.container, old.getContainerSlot(), old.x, old.y + LOWER); x.index = old.index; return x; }
    public static final int LOWER = 22;
    public int extra;

    @Override
    public boolean stillValid(Player p) {
        return soldier != null && soldier.isAlive() && !soldier.isRemoved() && soldier.level() == p.level() && soldier.distanceToSqr(p) < reach * reach && (p.level().isClientSide || soldier.mayEquip(p.getUUID()));
    }

    @Override public void removed(Player p) { super.removed(p); if (soldier != null && soldier.viewer == p) soldier.viewer = null; }

    @Override
    public boolean clickMenuButton(Player who, int button) {
        if (!(who instanceof ServerPlayer p) || soldier == null || !stillValid(p)) return false;
        long now = p.level().getGameTime();
        if (now - lastButton < 4) return false;
        lastButton = now;
        boolean owner = p.getUUID().equals(soldier.standing.owner);
        if ((button == FOLLOW || button == GUARD) && !soldier.mayOrder(p.getUUID())) return refuse(p, Component.translatable("bannerhost.refused.owner"));
        if (button == FOLLOW) { soldier.command(Order.follow(p.getUUID())); return true; }
        if (button == GUARD) { soldier.guardHere(); return true; }
        if (button == DISMISS) {
            if (!owner) return refuse(p, Component.translatable("bannerhost.refused.owner"));
            if (now > dismissUntil) { dismissUntil = now + 60; return true; } // the button now asks "really?"
            dismiss();
            p.closeContainer();
            return true;
        }
        int i = button - OFFERS;
        if (i < 0 || i >= offers.size()) return false;
        var why = Market.accept(p, soldier, offers.get(i).kind(), offers.get(i).id());
        if (why != null) return refuse(p, why);
        open(p, soldier, reach); // fresh offers
        return true;
    }

    private static boolean refuse(ServerPlayer p, Component why) { p.displayClientMessage(why, true); return false; }

    /** The soldier leaves for good and puts everything it carried on the ground. */
    private void dismiss() {
        for (var slot : EquipmentSlot.values()) { var i = soldier.getItemBySlot(slot); if (!i.isEmpty()) { soldier.setItemSlot(slot, ItemStack.EMPTY); soldier.spawnAtLocation(i); } }
        var t = CompatManager.trinkets();
        if (t != null) for (int i = 0; i < t.places(soldier).size(); i++) { var x = t.get(soldier, i); if (!x.isEmpty()) { t.set(soldier, i, ItemStack.EMPTY); soldier.spawnAtLocation(x); } }
        for (var i : soldier.pack.removeAllItems()) soldier.spawnAtLocation(i);
        var host = HostStore.get();
        var e = host == null ? null : host.entry(soldier.soldierId);
        if (e != null) { e.state = RosterEntry.State.DISMISSED; host.changed(); }
        soldier.discard();
    }

    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        var slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        var stack = slot.getItem(); var before = stack.copy();
        int first = slots.size() - extra;
        if (index < OWN || index >= first) { if (!moveItemStackTo(stack, OWN, first, true)) return ItemStack.EMPTY; }
        else {
            var fits = soldier == null ? EquipmentSlot.MAINHAND : soldier.getEquipmentSlotForItem(stack);
            boolean moved = false;
            for (int i = 0; i < GEAR.length && !moved; i++) if (GEAR[i] == fits && !slots.get(i).hasItem() && slots.get(i).mayPlace(stack)) moved = moveItemStackTo(stack, i, i + 1, false);
            for (int i = first; i < slots.size() && !moved; i++) if (!slots.get(i).hasItem() && slots.get(i).mayPlace(stack)) moved = moveItemStackTo(stack, i, i + 1, false);
            if (!moved && !moveItemStackTo(stack, GEAR.length, OWN, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        if (stack.getCount() == before.getCount()) return ItemStack.EMPTY;
        slot.onTake(p, stack);
        return before;
    }

    private final class GearSlot extends Slot {
        private final EquipmentSlot gear;
        GearSlot(Container c, int i, int x, int y) { super(c, i, x, y); gear = GEAR[i]; }
        @Override public int getMaxStackSize() { return gear.isArmor() ? 1 : super.getMaxStackSize(); }
        @Override public boolean mayPlace(ItemStack s) {
            if (gear.isArmor() && (soldier == null || !s.canEquip(gear, soldier))) return false;
            // The client only knows the class rules in singleplayer. The server always decides.
            return player.level().isClientSide || soldier != null && ClassRegistry.get(soldier.activeClass()).allows(gear, s);
        }
    }

    public final class TrinketSlot extends Slot {
        public final String place;
        TrinketSlot(Container c, int i, String place) { super(c, i, 8 + i * 18, 114); this.place = place; }
        @Override public int getMaxStackSize() { return 1; }
        @Override public boolean mayPlace(ItemStack s) { var t = CompatManager.trinkets(); return t != null && soldier != null && t.fits(soldier, getContainerSlot(), s); }
    }
    private record Worn(Soldier s, int size) implements Container {
        @Override public int getContainerSize() { return size; }
        @Override public boolean isEmpty() { for (int i = 0; i < size; i++) if (!getItem(i).isEmpty()) return false; return true; }
        @Override public ItemStack getItem(int i) { return CompatManager.trinkets().get(s, i); }
        @Override public ItemStack removeItem(int i, int n) { var x = getItem(i); if (x.isEmpty() || n <= 0) return ItemStack.EMPTY; x = x.copy(); var out = x.split(n); setItem(i, x); return out; }
        @Override public ItemStack removeItemNoUpdate(int i) { var x = getItem(i); setItem(i, ItemStack.EMPTY); return x; }
        @Override public void setItem(int i, ItemStack x) { CompatManager.trinkets().set(s, i, x); }
        @Override public void setChanged() {}
        @Override public boolean stillValid(Player p) { return s.isAlive(); }
        @Override public void clearContent() { for (int i = 0; i < size; i++) setItem(i, ItemStack.EMPTY); }
    }

    /** The soldier's own slots seen as a container. */
    private record Carried(Soldier s) implements Container {
        @Override public int getContainerSize() { return OWN; }
        @Override public boolean isEmpty() { for (int i = 0; i < OWN; i++) if (!getItem(i).isEmpty()) return false; return true; }
        @Override public ItemStack getItem(int i) { return i < GEAR.length ? s.getItemBySlot(GEAR[i]) : s.pack.getItem(i - GEAR.length); }
        @Override public ItemStack removeItem(int i, int n) { var x = getItem(i); if (x.isEmpty() || n <= 0) return ItemStack.EMPTY; var out = x.split(n); if (x.isEmpty()) setItem(i, ItemStack.EMPTY); return out; }
        @Override public ItemStack removeItemNoUpdate(int i) { var x = getItem(i); setItem(i, ItemStack.EMPTY); return x; }
        @Override public void setItem(int i, ItemStack x) { if (i < GEAR.length) s.setItemSlot(GEAR[i], x); else s.pack.setItem(i - GEAR.length, x); }
        @Override public void setChanged() {}
        @Override public boolean stillValid(Player p) { return s.isAlive(); }
        @Override public void clearContent() { for (int i = 0; i < OWN; i++) setItem(i, ItemStack.EMPTY); }
    }

    public static final int EXPERIENCE = 0, HEALTH = 1, MAX_HEALTH = 2, ARMOR = 3, ORDER = 4, REALLY = 5, ATTACK = 6, SERVICE = 7, MORALE = 8, MOOD = 9;
    private static final class Numbers implements ContainerData {
        private final Soldier s; private SoldierMenu menu;
        Numbers(Soldier s) { this.s = s; }
        @Override public int get(int i) {
            return switch (i) {
                case EXPERIENCE -> Math.min(32000, s.experience); case HEALTH -> (int) Math.ceil(s.getHealth()); case MAX_HEALTH -> Math.round(s.getMaxHealth()); case ARMOR -> s.getArmorValue();
                case ORDER -> s.order.kind().ordinal(); case REALLY -> menu != null && s.level().getGameTime() <= menu.dismissUntil ? 1 : 0;
                case ATTACK -> (int) Math.round(s.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) * 10);
                case SERVICE -> Math.min(32000, s.service); case MORALE -> s.morale.value(); case MOOD -> s.morale.mood().ordinal(); default -> 0;
            };
        }
        @Override public void set(int i, int v) {}
        @Override public int getCount() { return 10; }
    }

    public Component className() { return className; }
}
