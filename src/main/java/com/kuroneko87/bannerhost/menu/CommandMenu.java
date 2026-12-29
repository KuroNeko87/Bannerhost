// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.menu;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.host.Command;
import com.kuroneko87.bannerhost.host.HostStore;
import com.kuroneko87.bannerhost.host.Squad;
import com.kuroneko87.bannerhost.item.CommandHornItem;
import com.kuroneko87.bannerhost.military.Formation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.RegistryFriendlyByteBuf;
import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/** All squads of one player at a glance. The client presses numbered buttons, the server decides what they mean. */
public final class CommandMenu extends AbstractContainerMenu {
    /** Select 1 to 8, form 11 to 18 (10 takes the picked ones out of their squads), formations from 20. */
    public static final int NONE = 0, SELECT = 0, JOIN = 10, FORMATION = 20, ENGAGE = 30, HOLD = 31, FOLLOW = 40, GUARD = 41, GO = 42, ATTACK = 43, RETREAT = 44, REGROUP = 45, FLANK = 46, GARRISON = 47, POINT = 48, PATROL = 49, ARMY = 50;
    /** Numbers for each squad, then one for the picked soldiers. */
    public static final int COUNT = 0, HERE = 1, HEALTH = 2, FORM = 3, STATE = 4, FLEEING = 5, WIDTH = 6, PICKED = Squad.MOST * WIDTH;
    /** In STATE: the lowest bits, then the kind of order (2 bits), duty (2 bits), planning (1 bit) and points of the route. */
    public static final int SELECTED = 1, HOLDS = 2;
    public final List<String> names;

    public final ContainerData data;
    @Nullable private final ServerPlayer player;

    public static void open(ServerPlayer p) {
        if (!Command.holdsHorn(p) || !p.isAlive() || p.isSpectator() || HostStore.get() == null || p.containerMenu instanceof CommandMenu) return;
        p.openMenu(new SimpleMenuProvider((id, inv, who) -> new CommandMenu(id, new Numbers(p), p, List.of()), title(p)), b -> { var host = HostStore.get(); for (int n = 1; n <= Squad.MOST; n++) b.writeUtf(host.squad(Command.army(p), n).name); });
    }

    /** Client side. */
    public CommandMenu(int id, RegistryFriendlyByteBuf b) { this(id, new SimpleContainerData(PICKED + 1), null, read(b)); }
    private static List<String> read(RegistryFriendlyByteBuf b) { var out = new ArrayList<String>(); for (int n = 1; n <= Squad.MOST; n++) out.add(b.readUtf()); return out; }
    private static Component title(ServerPlayer p) { var a = Command.army(p); return a.equals(p.getUUID()) ? Component.translatable("bannerhost.command_screen") : Component.translatable("bannerhost.command_screen.of", ArmyMenu.playerName(p.server, a)); }
    private CommandMenu(int id, ContainerData data, @Nullable ServerPlayer p, List<String> names) { super(Bannerhost.COMMAND_MENU.get(), id); this.data = data; this.names = names; player = p; addDataSlots(data); }

    public int of(int squad, int what) { return data.get((squad - 1) * WIDTH + what); }

    @Override public boolean stillValid(Player p) { return Command.holdsHorn(p); }
    @Override public ItemStack quickMoveStack(Player p, int slot) { return ItemStack.EMPTY; }

    @Override
    public boolean clickMenuButton(Player who, int b) {
        if (!(who instanceof ServerPlayer p) || p != player || !stillValid(p)) return false;
        if (b == NONE) Command.selectNone(p);
        else if (b > 0 && b <= Squad.MOST) Command.select(p, b);
        else if (b >= JOIN && b <= JOIN + Squad.MOST) { int n = Command.assign(p, b - JOIN); p.displayClientMessage(n == 0 ? Component.translatable("bannerhost.squad.nobody") : b == JOIN ? Component.translatable("bannerhost.squad.left", n) : Component.translatable("bannerhost.squad.joined", n, b - JOIN), true); }
        else if (b >= FORMATION && b < FORMATION + Formation.values().length) Command.formation(p, Formation.values()[b - FORMATION]);
        else if (b == ENGAGE || b == HOLD) Command.hold(p, b == HOLD);
        else if (b == FOLLOW) CommandHornItem.sound(p, "follow", Command::follow);
        else if (b == GUARD) CommandHornItem.sound(p, "guard", Command::guard);
        else if (b == RETREAT) CommandHornItem.retreat(p);
        else if (b == REGROUP) CommandHornItem.sound(p, "regroup", Command::regroup);
        else if (b == GO) { var to = Command.spot(p); if (to == null) p.displayClientMessage(Component.translatable("bannerhost.horn.no_place"), true); else CommandHornItem.goTo(p, to); }
        else if (b == ARMY) ArmyMenu.open(p);
        else if (b == GARRISON) { var to = Command.spot(p); if (to == null) p.displayClientMessage(Component.translatable("bannerhost.horn.no_place"), true); else CommandHornItem.sound(p, "garrison", x -> Command.garrison(x, to)); }
        else if (b == POINT) {
            var to = Command.spot(p); int n = to == null ? 0 : Command.point(p, to);
            p.displayClientMessage(to == null ? Component.translatable("bannerhost.horn.no_place") : n == 0 ? Component.translatable("bannerhost.route.no_squad") : n == -1 ? Component.translatable("bannerhost.route.too_far") : n == -2 ? Component.translatable("bannerhost.route.full", Squad.POINTS) : Component.translatable(n == 1 ? "bannerhost.route.first" : "bannerhost.route.point", n), true);
        }
        else if (b == PATROL) { if (Command.hasRoute(p)) CommandHornItem.sound(p, "patrol", Command::patrol); else p.displayClientMessage(Component.translatable("bannerhost.route.none"), true); }
        else if (b == FLANK) { var e = Command.enemy(p); if (e == null) p.displayClientMessage(Component.translatable("bannerhost.horn.no_enemy"), true); else CommandHornItem.sound(p, "flank", x -> Command.flank(x, e)); }
        else if (b == ATTACK) { var e = Command.enemy(p); if (e == null) p.displayClientMessage(Component.translatable("bannerhost.horn.no_enemy"), true); else CommandHornItem.sound(p, "attack", x -> Command.attack(x, e)); }
        else return false;
        return true;
    }

    /** Counted anew twice a second. */
    private static final class Numbers implements ContainerData {
        private final ServerPlayer p; private final int[] now = new int[PICKED + 1]; private long at = Long.MIN_VALUE;
        Numbers(ServerPlayer p) { this.p = p; }
        @Override public int get(int i) {
            long t = p.level().getGameTime();
            if (t - at >= 10 || at == Long.MIN_VALUE) { at = t; for (int n = 1; n <= Squad.MOST; n++) { var s = Command.strength(p, n); System.arraycopy(s, 0, now, (n - 1) * WIDTH, 3); now[(n - 1) * WIDTH + FLEEING] = s[3]; } }
            if (i == PICKED) return Command.picked(p);
            int n = i / WIDTH + 1; var host = HostStore.get();
            if (host == null || i % WIDTH < FORM || i % WIDTH == FLEEING) return now[i];
            var q = host.squad(Command.army(p), n);
            return i % WIDTH == FORM ? q.formation.ordinal() : (Command.selected(p, n) ? SELECTED : 0) | (q.hold ? HOLDS : 0) | q.order.kind().ordinal() << 2 | q.duty.ordinal() << 4 | (q.planning ? 1 << 6 : 0) | q.route.size() << 7;
        }
        @Override public void set(int i, int v) {}
        @Override public int getCount() { return PICKED + 1; }
    }
}
