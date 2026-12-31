// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.client;

import com.kuroneko87.bannerhost.host.Order;
import com.kuroneko87.bannerhost.host.RosterEntry;
import com.kuroneko87.bannerhost.host.Squad;
import com.kuroneko87.bannerhost.menu.ArmyMenu;
import com.kuroneko87.bannerhost.net.Net;
import com.kuroneko87.bannerhost.soldier.Morale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;
import javax.annotation.Nullable;

import java.util.*;

/** All soldiers on the left. On the right the one who is chosen, or the squad, or a summary. Fits the smallest window. */
public final class ArmyScreen extends AbstractContainerScreen<ArmyMenu> {
    private static final int ROW = 16, TOP = 36, SHOWN = 11, LIST = 194, INK = 0xFF2B2118, PALE = 0xFF6B5636, PEOPLE = 4;
    private static final UUID NOBODY = new UUID(0, 0);

    /** 0 for all. */
    private int squad, first, page;
    @Nullable private UUID chosen;
    private ArmyMenu.Data shown = ArmyMenu.Data.EMPTY;
    @Nullable private EditBox name;

    public ArmyScreen(ArmyMenu m, Inventory inv, Component title) { super(m, inv, title); imageWidth = 312; imageHeight = 222; }

    private void wish(ArmyMenu.Wish what, UUID who, int n, String text) { PacketDistributor.sendToServer(new Net.Wish(what, who, n, text)); }
    private List<ArmyMenu.Row> rows() { return squad == 0 ? menu.data.rows() : menu.data.rows().stream().filter(r -> r.squad() == squad).toList(); }
    @Nullable private ArmyMenu.Row row() { return chosen == null ? null : menu.data.rows().stream().filter(r -> r.id().equals(chosen)).findFirst().orElse(null); }
    private ArmyMenu.SquadInfo info() { return squad >= 1 && squad <= menu.data.squads().size() ? menu.data.squads().get(squad - 1) : new ArmyMenu.SquadInfo("", 0, 0, List.of()); }

    /** The first click on "Let go" only asks. */
    private boolean sure;
    private Button button(String key, int x, int y, int w, Runnable what) { return button(key, x, y, w, 16, what); }
    private Button button(String key, int x, int y, int w, int h, Runnable what) {
        return addRenderableWidget(Button.builder(Component.translatable("bannerhost.army." + key), b -> what.run()).bounds(leftPos + x, topPos + y, w, h).tooltip(Tooltip.create(Component.translatable("bannerhost.army." + key + ".tip"))).build());
    }
    private void show(int n) { saveName(); squad = n; first = 0; page = 0; chosen = null; rebuildWidgets(); }

    @Override
    protected void init() {
        super.init();
        name = null;
        for (int i = 0; i <= Squad.MOST; i++) {
            int n = i;
            var b = addRenderableWidget(Button.builder(i == 0 ? Component.translatable("bannerhost.army.all") : Component.literal(String.valueOf(i)), x -> show(n)).bounds(leftPos + (i == 0 ? 6 : 14 + i * 18), topPos + 18, i == 0 ? 24 : 17, 15).build());
            b.active = squad != n;
        }
        int x = LIST + 8, w = 106;
        var r = row();
        if (menu.data.armies() > 0) button("switch", x, 200, w, () -> { chosen = null; wish(ArmyMenu.Wish.ARMY, NOBODY, 0, ""); });
        if (r != null) {
            if (r.guest() == null || r.guest().opens()) button(r.guest() == null ? "open" : "details", x, 122, w, () -> wish(ArmyMenu.Wish.OPEN, r.id(), 0, "")).active = r.state() == RosterEntry.State.ACTIVE.ordinal() && r.distance() >= 0 && r.distance() <= ArmyMenu.REACH;
            if (r.guest() != null && menu.data.own()) button(sure ? "really" : "let_go", x, 157, w, 12, () -> { if (sure) wish(ArmyMenu.Wish.DISMISS, r.id(), 0, ""); sure = !sure; rebuildWidgets(); });
            button("pick", x, 140, w, () -> wish(ArmyMenu.Wish.PICK, r.id(), 0, "")).active = r.state() == RosterEntry.State.ACTIVE.ordinal();
            if (menu.data.own()) {
                button("squad_less", x, 170, 20, () -> wish(ArmyMenu.Wish.SQUAD, r.id(), Math.floorMod(r.squad() - 1, Squad.MOST + 1), ""));
                button("squad_more", x + w - 20, 170, 20, () -> wish(ArmyMenu.Wish.SQUAD, r.id(), (r.squad() + 1) % (Squad.MOST + 1), ""));
            }
        } else if (squad > 0 && menu.data.own()) {
            name = addRenderableWidget(new EditBox(font, leftPos + x, topPos + 30, w, 16, Component.translatable("bannerhost.army.name")));
            name.setMaxLength(Squad.NAME); name.setValue(info().name()); name.setHint(Component.translatable("bannerhost.army.name"));
            var all = info().grants(); page = Math.max(0, Math.min(page, (all.size() - 1) / PEOPLE));
            for (int i = 0; i < PEOPLE && page * PEOPLE + i < all.size(); i++) {
                var g = all.get(page * PEOPLE + i); int y = 100 + i * 22;
                right(g, Squad.ORDERS, "orders", x, y + 9); right(g, Squad.GEAR, "gear", x + 36, y + 9); right(g, Squad.PROMOTE, "promote", x + 72, y + 9);
            }
            if (all.size() > PEOPLE) addRenderableWidget(Button.builder(Component.literal("\u25BC"), b -> { page = (page + 1) * PEOPLE >= all.size() ? 0 : page + 1; saveName(); rebuildWidgets(); }).bounds(leftPos + x + w - 14, topPos + 84, 14, 12).build());
        }
    }
    private void right(ArmyMenu.Grant g, int bit, String key, int x, int y) {
        boolean on = (g.bits() & bit) != 0;
        addRenderableWidget(Button.builder(Component.translatable("bannerhost.army.right." + key).withStyle(on ? net.minecraft.ChatFormatting.GREEN : net.minecraft.ChatFormatting.GRAY), b -> { saveName(); wish(ArmyMenu.Wish.RIGHT, g.player(), squad | bit << 4, ""); })
                .bounds(leftPos + x, topPos + y, 34, 12).tooltip(Tooltip.create(Component.translatable("bannerhost.army.right." + key + ".tip"))).build());
    }

    /** New numbers from the server. A name that is being typed stays. */
    @Override
    protected void containerTick() {
        super.containerTick();
        if (shown == menu.data) return;
        shown = menu.data;
        var typed = name != null && name.isFocused() ? name.getValue() : null; int at = typed == null ? 0 : name.getCursorPosition();
        if (chosen != null && row() == null) chosen = null;
        rebuildWidgets();
        scroll(0);
        if (typed != null && name != null) { name.setValue(typed); name.moveCursorTo(at, false); setFocused(name); }
    }
    private void saveName() { if (name != null && !name.getValue().strip().equals(info().name())) wish(ArmyMenu.Wish.NAME, NOBODY, squad, name.getValue()); }
    @Override public void removed() { saveName(); super.removed(); }

    private void scroll(int by) { first = Math.max(0, Math.min(Math.max(0, rows().size() - SHOWN), first + by)); }
    @Override public boolean mouseScrolled(double mx, double my, double dx, double dy) { if (mx > leftPos + LIST || dy == 0) return super.mouseScrolled(mx, my, dx, dy); scroll(dy > 0 ? -1 : 1); return true; }
    private int over(double mx, double my) { double x = mx - leftPos, y = my - topPos - TOP; int i = (int) Math.floor(y / ROW); return x >= 6 && x < LIST - 4 && i >= 0 && i < SHOWN && first + i < rows().size() ? first + i : -1; }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int i = button == 0 ? over(mx, my) : -1;
        if (i >= 0) { saveName(); var id = rows().get(i).id(); chosen = id.equals(chosen) ? null : id; sure = false; rebuildWidgets(); return true; }
        return super.mouseClicked(mx, my, button);
    }
    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (name != null && name.isFocused()) {
            if (key == 257 || key == 335) { saveName(); setFocused(null); return true; }
            if (key != 256) { name.keyPressed(key, scan, mods); return true; } // letters are for the name, not for closing the screen
        }
        return super.keyPressed(key, scan, mods);
    }

    static int color(int mood) { return switch (Morale.Mood.values()[Math.floorMod(mood, Morale.Mood.values().length)]) { case EAGER -> 0xFF3E6A28; case STEADY -> INK; case SHAKEN -> 0xFF8F5A12; case BROKEN -> 0xFF9A2A20; }; }
    private void slide(GuiGraphics g, Component c, int x, int y, int w, int color) { CommandScreen.slide(g, font, c, x, y, w, color, leftPos, topPos); }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, INK);
        g.fill(x + 2, y + 2, x + imageWidth - 2, y + imageHeight - 2, 0xFFCDBB95);
        g.fill(x + LIST + 2, y + 2, x + LIST + 3, y + imageHeight - 2, 0xFF7D6A47);
        var all = rows(); int over = over(mx, my);
        for (int i = 0; i < SHOWN && first + i < all.size(); i++) {
            var r = all.get(first + i); int b = y + TOP + i * ROW; boolean on = r.id().equals(chosen);
            g.fill(x + 6, b, x + LIST - 4, b + ROW - 1, on ? 0xFF7E1F1B : first + i == over ? 0xFF7D6A47 : 0xFFA18D66);
            g.fill(x + 7, b + 1, x + LIST - 5, b + ROW - 2, on ? 0xFFF0D9A0 : first + i == over ? 0xFFE6D8B0 : 0xFFDACBA3);
            int health = r.maxHealth() == 0 ? 0 : r.health() * 100 / r.maxHealth(), w = LIST - 12;
            g.fill(x + 7, b + ROW - 4, x + 7 + w * health / 100, b + ROW - 2, health > 60 ? 0xFF4E7A35 : health > 30 ? 0xFFB98A2B : 0xFFA2352B);
        }
        var r = row();
        if (r != null && r.guest() != null && r.guest().entity() >= 0 && minecraft != null && minecraft.level != null && minecraft.level.getEntity(r.guest().entity()) instanceof net.minecraft.world.entity.LivingEntity he) {
            int left = x + imageWidth - 34, top = y + 78; int size = (int) Math.max(4, Math.min(20, 36 / Math.max(he.getBbHeight(), he.getBbWidth() * 1.3F)));
            net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventoryFollowsMouse(g, left, top, left + 28, top + 42, size, 0.0625F, mx, my, he);
        }
        if (all.size() > SHOWN) { int h = SHOWN * ROW - 1, t = Math.max(8, h * SHOWN / all.size()), at = (h - t) * first / (all.size() - SHOWN); g.fill(x + LIST - 3, y + TOP + at, x + LIST, y + TOP + at + t, 0xFF7D6A47); }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        var d = menu.data;
        slide(g, d.own() ? title : Component.translatable("bannerhost.army.of", d.owner()), 8, 6, LIST - 12, INK);
        var all = rows();
        if (all.isEmpty()) g.drawWordWrap(font, Component.translatable(squad == 0 ? "bannerhost.army.nobody" : "bannerhost.army.squad_empty"), 10, TOP + 6, LIST - 20, PALE);
        for (int i = 0; i < SHOWN && first + i < all.size(); i++) {
            var r = all.get(first + i); int y = TOP + i * ROW + 3;
            g.drawString(font, r.squad() == 0 ? "-" : String.valueOf(r.squad()), 10, y, PALE, false);
            var where = where(r, true); int right = font.width(where);
            g.drawString(font, where, LIST - 8 - right, y, PALE, false);
            slide(g, plain(r) ? r.title() : Component.literal(r.name() + ", ").append(r.title()), 20, y, LIST - 36 - right, r.morale() == ArmyMenu.UNKNOWN ? PALE : color(r.mood()));
        }
        int x = LIST + 8, w = 106, y = 6;
        var r = row();
        if (r != null) {
            slide(g, plain(r) ? r.title() : Component.literal(r.name()), x, y, w, INK); y += 11;
            if (!plain(r)) for (var line : font.split(r.title(), w)) { g.drawString(font, line, x, y, INK, false); y += 9; }
            y += 3;
            var lines = new ArrayList<MutableComponent>();
            lines.add(Component.translatable("bannerhost.screen.health", r.health(), r.maxHealth()));
            lines.add(Component.translatable("bannerhost.army.order." + (r.squad() > 0 && r.order() == Order.Kind.GUARD.ordinal() ? Squad.Duty.values()[Math.floorMod(d.squads().get(r.squad() - 1).duty(), 3)].name().toLowerCase(Locale.ROOT) : "none").replace("none", Order.Kind.values()[Math.floorMod(r.order(), 3)].name().toLowerCase(Locale.ROOT))));
            lines.add(Component.empty().append(where(r, false))); lines.add(Component.literal(r.place()));
            for (var line : lines) { slide(g, line, x, y, w, INK); y += 10; }
            if (r.morale() != ArmyMenu.UNKNOWN) slide(g, Component.translatable("bannerhost.mood." + Morale.Mood.values()[Math.floorMod(r.mood(), 4)].name().toLowerCase(Locale.ROOT), r.morale()), x, y, w, color(r.mood()));
            if (r.guest() != null) {
                var he = r.guest().entity() < 0 || minecraft == null || minecraft.level == null ? null : minecraft.level.getEntity(r.guest().entity());
                int wide = he instanceof net.minecraft.world.entity.LivingEntity ? w - 30 : w, line = y + 11;
                slide(g, Component.literal(r.guest().mod()), x, y, wide, PALE);
                for (var l : r.guest().lines()) { if (line > 111) break; slide(g, l, x, line, wide, INK); line += 10; }
            }
            var label = r.squad() == 0 ? Component.translatable("bannerhost.army.no_squad") : Component.translatable("bannerhost.army.squad", r.squad());
            g.drawString(font, label, x + (w - font.width(label)) / 2, 174, INK, false);
        } else if (squad > 0) {
            g.drawString(font, Component.translatable("bannerhost.army.squad", squad), x, y, INK, false);
            slide(g, Component.translatable("bannerhost.army.members", all.size()), x, 18, w, PALE);
            if (!d.own()) { if (!info().name().isEmpty()) slide(g, Component.literal(info().name()), x, 34, w, INK); return; }
            g.drawWordWrap(font, Component.translatable("bannerhost.army.duty." + Squad.Duty.values()[Math.floorMod(info().duty(), 3)].name().toLowerCase(Locale.ROOT), info().points()), x, 52, w, PALE);
            g.drawString(font, Component.translatable("bannerhost.army.rights"), x, 86, INK, false);
            var grants = info().grants();
            if (grants.isEmpty()) g.drawWordWrap(font, Component.translatable("bannerhost.army.no_players"), x, 98, w, PALE);
            for (int i = 0; i < PEOPLE && page * PEOPLE + i < grants.size(); i++) { var p = grants.get(page * PEOPLE + i); g.drawString(font, font.plainSubstrByWidth(p.name(), w), x, 100 + i * 22, p.online() ? INK : PALE, false); }
        } else {
            g.drawString(font, Component.translatable("bannerhost.army.summary"), x, y, INK, false);
            int here = 0, flee = 0, asleep = 0, hurt = 0;
            for (var e : d.rows()) { if (e.state() == RosterEntry.State.ACTIVE.ordinal() && e.distance() >= 0) here++; else asleep++; if (e.morale() != ArmyMenu.UNKNOWN && e.mood() == Morale.Mood.BROKEN.ordinal()) flee++; if (e.health() * 2 < e.maxHealth()) hurt++; }
            y = 22;
            for (var c : List.of(Component.translatable("bannerhost.army.count", d.rows().size()), Component.translatable("bannerhost.army.here", here), Component.translatable("bannerhost.army.away", asleep), Component.translatable("bannerhost.army.hurt", hurt), Component.translatable("bannerhost.army.fleeing", flee))) { slide(g, c, x, y, w, INK); y += 11; }
            g.drawWordWrap(font, Component.translatable("bannerhost.army.hint"), x, 88, w, PALE);
        }
    }
    /** Without a name of his own he is called what he is, and once is enough. */
    private static boolean plain(ArmyMenu.Row r) { return r.guest() != null && r.name().isEmpty(); }
    private static Component where(ArmyMenu.Row r, boolean brief) {
        if (r.distance() == ArmyMenu.NOWHERE && r.guest() != null) return r.guest().state();
        if (r.distance() < 0) return Component.translatable("bannerhost.army.elsewhere");
        if (r.state() != RosterEntry.State.ACTIVE.ordinal()) return Component.translatable(brief ? "bannerhost.army.asleep_brief" : "bannerhost.army.asleep", r.distance());
        return Component.translatable(brief ? "bannerhost.army.meters_brief" : "bannerhost.army.meters", r.distance());
    }
}
