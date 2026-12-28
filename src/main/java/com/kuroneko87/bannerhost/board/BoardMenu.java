// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.board;

import com.kuroneko87.bannerhost.Bannerhost;
import com.kuroneko87.bannerhost.Config;
import com.kuroneko87.bannerhost.economy.Market;
import com.kuroneko87.bannerhost.host.HostStore;
import com.kuroneko87.bannerhost.military.RecruitmentPool;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkHooks;
import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** The notices of one board. Pressing the button with a notice's number hires that person. */
public final class BoardMenu extends AbstractContainerMenu {
    /** What one notice says. The reason is null when the player can hire now. */
    public record Notice(UUID id, String name, int look, Component type, List<ItemStack> equipment, Component price, @Nullable Component reason) {}

    @Nullable private final RecruitmentBoard board;
    public final List<Notice> notices;
    public final int minutes, soldiers, limit;
    /** No button works before this time. After a hire the list moves up, and a double click must not hire the next one too. */
    private long ready;

    public static void open(ServerPlayer p, RecruitmentBoard b) { open(p, b, 0); }
    private static void open(ServerPlayer p, RecruitmentBoard b, long ready) {
        var host = HostStore.get();
        if (host == null) return;
        var notices = Market.notices(p, b); int minutes = b.minutesLeft(), soldiers = (int) host.owned(p.getUUID()), limit = Config.MAX_SOLDIERS.get();
        NetworkHooks.openScreen(p, new SimpleMenuProvider((id, inv, who) -> { var m = new BoardMenu(id, b, notices, minutes, soldiers, limit); m.ready = ready; return m; }, RecruitmentPool.title(b.pool())), x -> {
            x.writeCollection(notices, (y, n) -> { y.writeUUID(n.id); y.writeUtf(n.name); y.writeVarInt(n.look); y.writeComponent(n.type); y.writeCollection(n.equipment, FriendlyByteBuf::writeItem); y.writeComponent(n.price); y.writeNullable(n.reason, FriendlyByteBuf::writeComponent); });
            x.writeVarInt(minutes); x.writeVarInt(soldiers); x.writeVarInt(limit);
        });
    }

    /** Client side. */
    public BoardMenu(int id, Inventory inv, FriendlyByteBuf b) {
        this(id, null, b.readCollection(ArrayList::new, x -> new Notice(x.readUUID(), x.readUtf(), x.readVarInt(), x.readComponent(), x.readCollection(ArrayList::new, FriendlyByteBuf::readItem), x.readComponent(), x.readNullable(FriendlyByteBuf::readComponent))), b.readVarInt(), b.readVarInt(), b.readVarInt());
    }
    private BoardMenu(int id, @Nullable RecruitmentBoard board, List<Notice> notices, int minutes, int soldiers, int limit) {
        super(Bannerhost.BOARD_MENU.get(), id);
        this.board = board; this.notices = notices; this.minutes = minutes; this.soldiers = soldiers; this.limit = limit;
    }

    @Override public boolean stillValid(Player p) { return board == null || !board.isRemoved() && board.getLevel() == p.level() && board.getBlockPos().distToCenterSqr(p.position()) < 64; }
    @Override public ItemStack quickMoveStack(Player p, int slot) { return ItemStack.EMPTY; }

    @Override
    public boolean clickMenuButton(Player who, int i) {
        if (!(who instanceof ServerPlayer p) || board == null || !stillValid(p) || i < 0 || i >= notices.size()) return false;
        long now = p.level().getGameTime();
        if (now < ready) return false;
        var n = notices.get(i);
        var why = Market.recruit(p, board, n.id);
        if (why != null) p.displayClientMessage(why, true);
        else {
            p.displayClientMessage(Component.translatable("bannerhost.board.coming", n.name), true);
            p.serverLevel().playSound(null, board.getBlockPos(), SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.BLOCKS, 1, 0.9F);
        }
        open(p, board, now + (why == null ? 10 : 4)); // the list may have changed, also through somebody else
        return why == null;
    }
}
