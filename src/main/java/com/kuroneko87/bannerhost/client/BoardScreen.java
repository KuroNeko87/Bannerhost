// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.client;

import com.kuroneko87.bannerhost.board.BoardMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.ArrayList;

/** A wooden board with one sheet of paper for each person. Plain shapes and the faces of the soldiers' skins. Fits the smallest window. */
public final class BoardScreen extends AbstractContainerScreen<BoardMenu> {
    private static final int W = 144, H = 56, GAP = 8, TOP = 22, INK = 0xFF2B2118, PALE = 0xFF6B5636, LIGHT = 0xFFF3E6C4;

    public BoardScreen(BoardMenu m, Inventory inv, Component title) {
        super(m, inv, title);
        imageWidth = GAP * 3 + W * 2;
        imageHeight = TOP + Math.max(1, (m.notices.size() + 1) / 2) * (H + GAP) + 14;
    }

    private int x(int i) { return GAP + i % 2 * (W + GAP); }
    private int y(int i) { return TOP + i / 2 * (H + GAP); }

    @Override
    protected void init() {
        super.init();
        for (int i = 0; i < menu.notices.size(); i++) {
            int id = i;
            var b = Button.builder(Component.translatable("bannerhost.board.hire"), z -> { if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id); })
                    .bounds(leftPos + x(i) + W - 46, topPos + y(i) + H - 20, 40, 16).build();
            b.active = menu.notices.get(i).reason() == null;
            addRenderableWidget(b);
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        int x = leftPos, y = topPos;
        g.fill(x - 4, y - 4, x + imageWidth + 4, y + imageHeight + 4, 0xFF24170C);
        g.fill(x - 3, y - 3, x + imageWidth + 3, y + imageHeight + 3, 0xFF4A3018);
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF7A5630);
        for (int i = 14; i < imageHeight; i += 14) g.fill(x, y + i, x + imageWidth, y + i + 1, 0xFF674626); // planks
        for (int i = 0; i < menu.notices.size(); i++) {
            var n = menu.notices.get(i); int a = x + x(i), b = y + y(i);
            g.fill(a + 2, b + 2, a + W + 2, b + H + 2, 0x60000000);
            g.fill(a, b, a + W, b + H, 0xFFB9A678);
            g.fill(a + 1, b + 1, a + W - 1, b + H - 1, 0xFFE6D8B0);
            g.fill(a + W / 2 - 2, b - 2, a + W / 2 + 2, b + 2, 0xFF7E1F1B); g.fill(a + W / 2 - 1, b - 1, a + W / 2 + 1, b + 1, 0xFFC23B32); // pin
            g.fill(a + 6, b + 6, a + 32, b + 32, 0xFF7D6A47);
            var skin = SoldierRenderer.skin(n.look());
            g.blit(skin, a + 7, b + 7, 24, 24, 8, 8, 8, 8, 64, 64);
            g.blit(skin, a + 7, b + 7, 24, 24, 40, 8, 8, 8, 64, 64); // hair or hood
            for (int k = 0; k < Math.min(2, n.equipment().size()); k++) g.renderItem(n.equipment().get(k), a + W - 22 - k * 17, b + 14);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, GAP, 7, LIGHT, true);
        var count = Component.translatable("bannerhost.board.soldiers", menu.soldiers, menu.limit);
        if (GAP * 3 + font.width(title) + font.width(count) < imageWidth) g.drawString(font, count, imageWidth - GAP - font.width(count), 7, LIGHT, true);
        for (int i = 0; i < menu.notices.size(); i++) {
            var n = menu.notices.get(i); int a = x(i), b = y(i), room = W - 42 - 17 * Math.min(2, n.equipment().size());
            g.drawString(font, font.plainSubstrByWidth(n.name(), W - 42), a + 36, b + 6, INK, false);
            g.drawString(font, font.plainSubstrByWidth(n.type().getString(), room), a + 36, b + 18, PALE, false);
            // A long price takes two lines.
            var price = font.split(n.price(), W - 48); int lines = Math.min(2, price.size());
            for (int k = 0; k < lines; k++) g.drawString(font, price.get(k), a + 7, b + H - 16 - (lines - 1 - k) * 9 + (lines - 1) * 3, INK, false);
        }
        if (menu.notices.isEmpty()) g.drawCenteredString(font, Component.translatable("bannerhost.board.empty"), imageWidth / 2, TOP + H / 2 - 4, LIGHT);
        g.drawCenteredString(font, Component.translatable("bannerhost.board.next", menu.minutes), imageWidth / 2, imageHeight - 12, LIGHT);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        for (int i = 0; i < menu.notices.size(); i++) {
            int a = leftPos + x(i), b = topPos + y(i);
            if (mx < a || my < b || mx >= a + W || my >= b + H) continue;
            var n = menu.notices.get(i); var lines = new ArrayList<Component>();
            lines.add(Component.literal(n.name() + ", ").append(n.type()));
            lines.add(n.price());
            if (n.equipment().isEmpty()) lines.add(Component.translatable("bannerhost.board.unequipped").withStyle(net.minecraft.ChatFormatting.GRAY));
            for (var item : n.equipment()) lines.add(Component.literal("+ ").append(item.getHoverName()).withStyle(net.minecraft.ChatFormatting.GRAY));
            if (n.reason() != null) lines.add(n.reason().copy().withStyle(net.minecraft.ChatFormatting.RED));
            g.renderComponentTooltip(font, lines, mx, my);
        }
    }
}
