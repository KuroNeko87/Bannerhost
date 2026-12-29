// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.client;

import com.kuroneko87.bannerhost.host.Order;
import com.kuroneko87.bannerhost.host.Squad;
import com.kuroneko87.bannerhost.menu.CommandMenu;
import com.kuroneko87.bannerhost.military.Formation;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.Locale;

/** Squads on the left, orders on the right. A click on a squad selects it. Fits the smallest window. */
public final class CommandScreen extends AbstractContainerScreen<CommandMenu> {
    private static final int ROW = 20, TOP = 32, LIST = 186, INK = 0xFF2B2118, PALE = 0xFF6B5636;

    public CommandScreen(CommandMenu m, Inventory inv, Component title) { super(m, inv, title); imageWidth = 312; imageHeight = 234; }

    private void press(int id) { if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id); }
    private void button(String key, int id, int x, int y, int w, boolean closes) {
        addRenderableWidget(Button.builder(Component.translatable("bannerhost.command_screen." + key), b -> { press(id); if (closes) onClose(); })
                .bounds(leftPos + x, topPos + y, w, 16).tooltip(Tooltip.create(Component.translatable("bannerhost.command_screen." + key + ".tip"))).build());
    }
    static Component name(Formation f) { return Component.translatable("bannerhost.formation." + f.name().toLowerCase(Locale.ROOT)); }

    @Override
    protected void init() {
        super.init();
        for (int i = 1; i <= Squad.MOST; i++) {
            int id = CommandMenu.JOIN + i;
            addRenderableWidget(Button.builder(Component.literal("+"), b -> press(id)).bounds(leftPos + LIST - 18, topPos + TOP + (i - 1) * ROW + 1, 16, 16).tooltip(Tooltip.create(Component.translatable("bannerhost.command_screen.join.tip"))).build());
        }
        int x = LIST + 8, w = 56, x2 = x + w + 2;
        button("follow", CommandMenu.FOLLOW, x, 18, w, true); button("guard", CommandMenu.GUARD, x2, 18, w, true);
        button("go", CommandMenu.GO, x, 36, w, true); button("attack", CommandMenu.ATTACK, x2, 36, w, true);
        button("retreat", CommandMenu.RETREAT, x, 54, w, true); button("regroup", CommandMenu.REGROUP, x2, 54, w, true);
        button("flank", CommandMenu.FLANK, x, 72, w * 2 + 2, true);
        for (var f : Formation.values()) {
            int i = (f.ordinal() + Formation.values().length - 1) % Formation.values().length; // "none" comes last
            addRenderableWidget(Button.builder(name(f), b -> press(CommandMenu.FORMATION + f.ordinal())).bounds(leftPos + (i % 2 == 0 ? x : x2), topPos + 104 + i / 2 * 18, w, 16)
                    .tooltip(Tooltip.create(Component.translatable("bannerhost.formation." + f.name().toLowerCase(Locale.ROOT) + ".tip"))).build());
        }
        button("engage", CommandMenu.ENGAGE, x, 172, w, false); button("hold", CommandMenu.HOLD, x2, 172, w, false);
        button("none", CommandMenu.NONE, x, 208, w, false); button("leave", CommandMenu.JOIN, x2, 208, w, false);
    }

    private int row(double mx, double my) {
        double x = mx - leftPos, y = my - topPos - TOP;
        return x >= 6 && x < LIST - 20 && y >= 0 && y < Squad.MOST * ROW ? (int) (y / ROW) + 1 : 0;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int n = button == 0 ? row(mx, my) : 0;
        if (n > 0) { press(CommandMenu.SELECT + n); return true; }
        return super.mouseClicked(mx, my, button);
    }
    /** The number keys select squads too. */
    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        int n = key - 48;
        if (n >= 1 && n <= Squad.MOST) { press(CommandMenu.SELECT + n); return true; }
        if (ClientHooks.COMMAND.matches(key, scan)) { onClose(); return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, INK);
        g.fill(x + 2, y + 2, x + imageWidth - 2, y + imageHeight - 2, 0xFFCDBB95);
        g.fill(x + LIST + 2, y + 2, x + LIST + 3, y + imageHeight - 2, 0xFF7D6A47);
        int over = row(mx, my);
        for (int n = 1; n <= Squad.MOST; n++) {
            int b = y + TOP + (n - 1) * ROW; boolean on = (menu.of(n, CommandMenu.STATE) & CommandMenu.SELECTED) != 0;
            g.fill(x + 6, b, x + LIST - 20, b + ROW - 2, on ? 0xFF7E1F1B : n == over ? 0xFF7D6A47 : 0xFFA18D66);
            g.fill(x + 7, b + 1, x + LIST - 21, b + ROW - 3, on ? 0xFFF0D9A0 : n == over ? 0xFFE6D8B0 : 0xFFDACBA3);
            int health = menu.of(n, CommandMenu.HEALTH);
            if (menu.of(n, CommandMenu.COUNT) > 0) { g.fill(x + 7, b + ROW - 5, x + LIST - 21, b + ROW - 3, 0xFFB9A678); g.fill(x + 7, b + ROW - 5, x + 7 + (LIST - 28) * health / 100, b + ROW - 3, health > 60 ? 0xFF4E7A35 : health > 30 ? 0xFFB98A2B : 0xFFA2352B); }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, 8, 6, INK, false);
        g.drawString(font, font.plainSubstrByWidth(Component.translatable("bannerhost.command_screen.picked", menu.data.get(CommandMenu.PICKED)).getString(), LIST - 16), 8, 19, PALE, false);
        for (int n = 1; n <= Squad.MOST; n++) {
            int y = TOP + (n - 1) * ROW + 4, count = menu.of(n, CommandMenu.COUNT), here = menu.of(n, CommandMenu.HERE), state = menu.of(n, CommandMenu.STATE);
            g.drawString(font, String.valueOf(n), 11, y, INK, false);
            if (count == 0) { g.drawString(font, Component.translatable("bannerhost.command_screen.empty"), 24, y, PALE, false); continue; }
            var form = Formation.values()[Math.floorMod(menu.of(n, CommandMenu.FORM), Formation.values().length)];
            var kind = Order.Kind.values()[Math.floorMod(state >> 2, Order.Kind.values().length)];
            g.drawString(font, here == count ? String.valueOf(count) : here + "/" + count, 24, y, INK, false);
            var text = Component.empty().append(name(form)).append((state & CommandMenu.HOLDS) != 0 ? ", " : "").append((state & CommandMenu.HOLDS) != 0 ? Component.translatable("bannerhost.command_screen.hold") : Component.empty())
                    .append(", ").append(Component.translatable("bannerhost.command_screen.order." + kind.name().toLowerCase(Locale.ROOT)));
            int flee = menu.of(n, CommandMenu.FLEEING);
            if (flee > 0) g.drawString(font, font.plainSubstrByWidth(Component.translatable("bannerhost.command_screen.fleeing", flee).getString(), LIST - 24 - 54), 52, y, 0xFF9A2A20, false);
            else g.drawString(font, font.plainSubstrByWidth(text.getString(), LIST - 24 - 54), 52, y, PALE, false);
        }
        g.drawString(font, Component.translatable("bannerhost.screen.orders"), LIST + 8, 6, INK, false);
        g.drawString(font, Component.translatable("bannerhost.command_screen.formation"), LIST + 8, 93, INK, false);
        g.drawString(font, Component.translatable("bannerhost.command_screen.fighting"), LIST + 8, 161, INK, false);
        g.drawString(font, Component.translatable("bannerhost.command_screen.selection"), LIST + 8, 197, INK, false);
    }

    @Override public void render(GuiGraphics g, int mx, int my, float partial) { super.render(g, mx, my, partial); }
}
