// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.menu;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.api.unit.UnitState;
import com.kuroneko87.bannerhost.foreign.Unit;
import com.kuroneko87.bannerhost.host.*;
import com.kuroneko87.bannerhost.military.Rank;
import com.kuroneko87.bannerhost.net.Net;
import com.kuroneko87.bannerhost.net.Write;
import com.kuroneko87.bannerhost.soldier.Morale;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import javax.annotation.Nullable;

import java.util.*;

/** Everybody a player owns or commands, wherever they are. The server sends the list and decides about every wish. */
public final class ArmyMenu extends AbstractContainerMenu {
    public static final int REACH = 48;
    /** Morale of somebody who is not loaded. */
    public static final int UNKNOWN = -999;

    /**
     * What there is to know only about soldiers of other mods.
     *
     * @param entity his number in the world while he is here, or -1
     * @param opens  whether his mod has a screen of its own for him
     */
    public record Guest(String mod, Component state, List<Component> lines, boolean opens, int entity) {
        void write(RegistryFriendlyByteBuf b) { b.writeUtf(mod); Write.text(b, state); Write.list(b, lines, Write::text); b.writeBoolean(opens); b.writeVarInt(entity + 1); }
        static Guest read(RegistryFriendlyByteBuf b) { return new Guest(b.readUtf(), Write.text(b), Write.list(b, Write::text), b.readBoolean(), b.readVarInt() - 1); }
    }
    /** Distance of somebody who is nowhere in the world: packed, fallen, or his mod is missing. */
    public static final int NOWHERE = -2;
    /** @param distance -1 in another dimension */
    public record Row(UUID id, String name, Component title, int squad, int health, int maxHealth, int morale, int mood, int state, int order, int distance, String place, @Nullable Guest guest) {
        void write(RegistryFriendlyByteBuf b) { b.writeUUID(id); b.writeUtf(name); Write.text(b, title); b.writeByte(squad); b.writeVarInt(health); b.writeVarInt(maxHealth); b.writeInt(morale); b.writeByte(mood); b.writeByte(state); b.writeByte(order); b.writeInt(distance); b.writeUtf(place); b.writeBoolean(guest != null); if (guest != null) guest.write(b); }
        static Row read(RegistryFriendlyByteBuf b) { return new Row(b.readUUID(), b.readUtf(), Write.text(b), b.readByte(), b.readVarInt(), b.readVarInt(), b.readInt(), b.readByte(), b.readByte(), b.readByte(), b.readInt(), b.readUtf(), b.readBoolean() ? Guest.read(b) : null); }
    }
    public record Grant(UUID player, String name, int bits, boolean online) {
        void write(RegistryFriendlyByteBuf b) { b.writeUUID(player); b.writeUtf(name); b.writeByte(bits); b.writeBoolean(online); }
        static Grant read(RegistryFriendlyByteBuf b) { return new Grant(b.readUUID(), b.readUtf(), b.readByte(), b.readBoolean()); }
    }
    public record SquadInfo(String name, int duty, int points, List<Grant> grants) {
        void write(RegistryFriendlyByteBuf b) { b.writeUtf(name); b.writeByte(duty); b.writeByte(points); Write.list(b, grants, (x, g) -> g.write(x)); }
        static SquadInfo read(RegistryFriendlyByteBuf b) { return new SquadInfo(b.readUtf(), b.readByte(), b.readByte(), Write.list(b, Grant::read)); }
    }
    /** @param armies how many others have given this player rights */
    public record Data(String owner, boolean own, int armies, List<Row> rows, List<SquadInfo> squads) {
        public static final Data EMPTY = new Data("", true, 0, List.of(), List.of());
        public void write(RegistryFriendlyByteBuf b) { b.writeUtf(owner); b.writeBoolean(own); b.writeVarInt(armies); Write.list(b, rows, (x, r) -> r.write(x)); Write.list(b, squads, (x, s) -> s.write(x)); }
        public static Data read(RegistryFriendlyByteBuf b) { return new Data(b.readUtf(), b.readBoolean(), b.readVarInt(), Write.list(b, Row::read), Write.list(b, SquadInfo::read)); }
    }
    /** What a player can wish for on this screen. */
    public enum Wish { OPEN, SQUAD, NAME, RIGHT, ARMY, PICK, DISMISS }

    /** On the client: what came last. */
    public Data data = Data.EMPTY;
    @Nullable private final ServerPlayer player;
    private long lastOpen;

    public ArmyMenu(int id) { this(id, null); }
    private ArmyMenu(int id, @Nullable ServerPlayer p) { super(Bannerhost.ARMY_MENU.get(), id); player = p; }

    public static void open(ServerPlayer p) {
        if (!p.isAlive() || p.isSpectator() || HostStore.get() == null) return;
        HostStore.get().foreign.look();
        p.openMenu(new SimpleMenuProvider((id, inv, who) -> new ArmyMenu(id, p), Component.translatable("bannerhost.army")));
    }

    @Override public boolean stillValid(Player p) { return p.isAlive(); }
    @Override public ItemStack quickMoveStack(Player p, int slot) { return ItemStack.EMPTY; }

    private int age;
    @Override public void broadcastChanges() {
        super.broadcastChanges();
        if (player != null && age++ % 20 == 0) send();
    }
    @Override public void sendAllDataToRemote() { super.sendAllDataToRemote(); if (player != null) { data = Data.EMPTY; send(); } }
    private void send() { var now = collect(player); if (now.equals(data)) return; data = now; Net.army(player, now); }

    public static String playerName(MinecraftServer server, UUID u) {
        var p = server.getPlayerList().getPlayer(u);
        if (p != null) return p.getGameProfile().getName();
        var cache = server.getProfileCache();
        return cache == null ? "?" : cache.get(u).map(com.mojang.authlib.GameProfile::getName).orElse("?");
    }

    /** Whether he sees and may touch this soldier here: his own, or one of a squad in which he has any right. */
    private static boolean sees(ServerPlayer p, HostStore host, RosterEntry e) {
        var o = e.standing.owner;
        return e.alive() && o != null && o.equals(Command.army(p)) && (o.equals(p.getUUID()) || e.standing.commanders.contains(p.getUUID()) || e.squad > 0 && host.squad(o, e.squad).rights.containsKey(p.getUUID()));
    }

    private static boolean sees(ServerPlayer p, HostStore host, Unit u) { return u.serves() && u.owner.equals(Command.army(p)) && (u.owner.equals(p.getUUID()) || u.squad > 0 && host.squad(u.owner, u.squad).rights.containsKey(p.getUUID())); }

    public static Data collect(ServerPlayer p) {
        var host = HostStore.get(); if (host == null) return Data.EMPTY;
        var owner = Command.army(p); boolean own = owner.equals(p.getUUID()); var here = p.level().dimension().location().toString();
        var rows = new ArrayList<Row>();
        for (var e : host.roster()) if (sees(p, host, e)) {
            var s = host.live(e.id); boolean near = here.equals(e.dimension); var type = ResourceLocation.tryParse(e.type);
            var d = e.dimension.substring(e.dimension.indexOf(':') + 1);
            rows.add(new Row(e.id, e.name, type == null ? Component.literal(e.type) : Rank.title(type, e.service), e.squad, (int) Math.ceil(e.health), Math.round(e.maxHealth), s == null ? UNKNOWN : s.morale.value(), s == null ? Morale.Mood.STEADY.ordinal() : s.morale.mood().ordinal(), e.state.ordinal(), e.order.kind().ordinal(),
                    near ? (int) Math.sqrt(e.pos.distToCenterSqr(p.position())) : -1, (near ? "" : d.replace('_', ' ') + " ") + e.pos.getX() + " " + e.pos.getY() + " " + e.pos.getZ(), null));
        }
        for (var u : host.foreign.units()) if (sees(p, host, u)) {
            var state = host.foreign.state(u); var at = u.place(); boolean near = at != null && at.dimension() == p.level().dimension(), somewhere = at != null && (state == UnitState.ACTIVE || state == UnitState.UNLOADED);
            var lines = new ArrayList<Component>(); if (u.reason() != null) lines.add(u.reason()); lines.addAll(host.foreign.lines(u));
            rows.add(new Row(u.member, u.name(), u.title(), u.squad, (int) Math.ceil(u.health()), Math.round(u.maxHealth()), UNKNOWN, Morale.Mood.STEADY.ordinal(), (state == UnitState.ACTIVE ? RosterEntry.State.ACTIVE : RosterEntry.State.UNLOADED).ordinal(), u.order().kind().ordinal(),
                    !somewhere ? NOWHERE : near ? (int) Math.sqrt(at.pos().distToCenterSqr(p.position())) : -1, !somewhere ? "" : (near ? "" : at.dimension().location().getPath().replace('_', ' ') + " ") + at.pos().getX() + " " + at.pos().getY() + " " + at.pos().getZ(),
                    new Guest(u.mod(), Component.translatable("bannerhost.unit.state." + state.name().toLowerCase(Locale.ROOT)), lines, host.foreign.opens(u, p), u.entity() == null ? -1 : u.entity().getId())));
        }
        rows.sort(Comparator.comparingInt((Row r) -> r.squad == 0 ? 99 : r.squad).thenComparing(Row::name).thenComparing(Row::id));
        var squads = new ArrayList<SquadInfo>();
        for (int n = 1; n <= Squad.MOST; n++) {
            var q = host.squad(owner, n); var grants = new ArrayList<Grant>();
            if (own) {
                for (var x : p.server.getPlayerList().getPlayers()) if (x != p) { var g = q.rights.get(x.getUUID()); grants.add(new Grant(x.getUUID(), x.getGameProfile().getName(), g == null ? 0 : g.bits(), true)); }
                q.rights.forEach((u, g) -> { if (p.server.getPlayerList().getPlayer(u) == null) grants.add(new Grant(u, g.name(), g.bits(), false)); });
            }
            squads.add(new SquadInfo(q.name, q.duty.ordinal(), q.route.size(), grants));
        }
        return new Data(playerName(p.server, owner), own, Command.armies(p).size(), rows, squads);
    }

    /** Everything is checked again here. The client only names what it wants. */
    public void wish(Wish what, UUID who, int n, String text) {
        var host = HostStore.get(); if (player == null || host == null || player.containerMenu != this || !stillValid(player)) return;
        var p = player; boolean own = Command.army(p).equals(p.getUUID());
        var e = host.entry(who); if (e != null && !sees(p, host, e)) e = null;
        var u = e == null ? host.foreign.byMember(who) : null; if (u != null && sees(p, host, u)) { wish(what, host, u, p, own, n); send(); return; }
        switch (what) {
            case OPEN -> {
                if (e == null || p.level().getGameTime() - lastOpen < 4) return;
                lastOpen = p.level().getGameTime();
                var s = host.live(who);
                if (s == null || s.level() != p.level() || s.distanceToSqr(p) > REACH * REACH) p.displayClientMessage(Component.translatable("bannerhost.army.too_far", e.name, REACH), true);
                else if (!s.mayEquip(p.getUUID())) p.displayClientMessage(Component.translatable("bannerhost.refused.owner"), true);
                else { SoldierMenu.open(p, s, REACH); return; }
            }
            case SQUAD -> { if (e != null && own && n >= 0 && n <= Squad.MOST) Command.assign(p, host, List.of(e), n); }
            case NAME -> { if (own) Command.rename(p, n, text); }
            case RIGHT -> {
                // n: the squad, and above it the right to change
                int squad = n & 15, bit = n >> 4;
                if (!own || squad < 1 || squad > Squad.MOST || bit != Squad.ORDERS && bit != Squad.GEAR && bit != Squad.PROMOTE) return;
                var q = host.squad(p.getUUID(), squad); var other = p.server.getPlayerList().getPlayer(who); var had = q.rights.get(who);
                if (other == null && had == null || other == p) return;
                Command.grant(p, squad, who, other == null ? had.name() : other.getGameProfile().getName(), (had == null ? 0 : had.bits()) ^ bit);
            }
            case DISMISS -> {} // soldiers have a button on their own screen
            case ARMY -> { var all = Command.armies(p); int i = all.indexOf(Command.army(p)); Command.army(p, i + 1 < all.size() ? all.get(i + 1) : null); }
            case PICK -> { var s = host.live(who); if (e != null && s != null && s.mayOrder(p.getUUID())) { boolean now = Command.pick(p, s); p.displayClientMessage(Component.translatable(now ? "bannerhost.horn.picked" : "bannerhost.horn.unpicked", e.name, Command.picked(p)), true); } }
        }
        send();
    }

    /** The same for somebody of another mod. */
    private void wish(Wish what, HostStore host, Unit u, ServerPlayer p, boolean own, int n) {
        switch (what) {
            case OPEN -> {
                if (p.level().getGameTime() - lastOpen < 4) return;
                lastOpen = p.level().getGameTime(); var e = u.entity();
                if (e == null || e.level() != p.level() || e.distanceToSqr(p) > REACH * REACH) p.displayClientMessage(Component.translatable("bannerhost.army.too_far", u.name(), REACH), true);
                else host.foreign.open(u, p);
            }
            case SQUAD -> { if (own && n >= 0 && n <= Squad.MOST) Command.join(p, host, List.of(u), n); }
            case PICK -> { if (u.here() != null && u.here().mayOrder(p.getUUID())) { boolean now = Command.pick(p, u.here()); p.displayClientMessage(Component.translatable(now ? "bannerhost.horn.picked" : "bannerhost.horn.unpicked", u.name(), Command.picked(p)), true); } }
            case DISMISS -> { if (own) { host.foreign.dismiss(u.key); p.displayClientMessage(Component.translatable("bannerhost.unit.let_go", u.name()), true); } }
            default -> {}
        }
    }
}
