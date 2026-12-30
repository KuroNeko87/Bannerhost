// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.client;

import com.kuroneko87.bannerhost.host.Order;
import com.kuroneko87.bannerhost.menu.SoldierMenu;
import com.kuroneko87.bannerhost.soldier.Morale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Drawn with plain shapes, no texture. The wide part on the right lists what can be bought. */
public final class SoldierScreen extends AbstractContainerScreen<SoldierMenu> {
    private static final int SIDE = 128, SHOWN = 6;
    private Button follow, guard, dismiss;

    public SoldierScreen(SoldierMenu m, Inventory inv, Component title) { super(m, inv, title); imageWidth = 176 + SIDE; imageHeight = 208 + (m.extra > 0 ? SoldierMenu.LOWER : 0); inventoryLabelY = 115 + imageHeight - 208; }

    private void press(int id) { if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id); }

    @Override
    protected void init() {
        super.init();
        int x = leftPos + 180, y = topPos + 18;
        follow = addRenderableWidget(Button.builder(Component.translatable("bannerhost.screen.follow"), b -> press(SoldierMenu.FOLLOW)).bounds(x, y, 58, 18).build());
        guard = addRenderableWidget(Button.builder(Component.translatable("bannerhost.screen.guard"), b -> press(SoldierMenu.GUARD)).bounds(x + 61, y, 58, 18).build());
        offers.clear();
        for (int i = 0; i < menu.offers.size(); i++) {
            var o = menu.offers.get(i); int id = SoldierMenu.OFFERS + i;
            var tip = Component.empty().append(o.price());
            if (o.reason() != null) tip.append("\n").append(o.reason());
            var b = Button.builder(Component.translatable("bannerhost.screen." + o.kind().name().toLowerCase(java.util.Locale.ROOT), o.title()), z -> press(id)).bounds(x, y, 119, 18).tooltip(Tooltip.create(tip)).build();
            b.active = o.reason() == null;
            offers.add(addRenderableWidget(b));
        }
        up = down = null;
        if (menu.offers.size() > SHOWN) {
            up = addRenderableWidget(Button.builder(Component.literal("\u25B2"), b -> scroll(-1)).bounds(x + 89, y + 21, 14, 14).tooltip(Tooltip.create(Component.translatable("bannerhost.screen.more"))).build());
            down = addRenderableWidget(Button.builder(Component.literal("\u25BC"), b -> scroll(1)).bounds(x + 105, y + 21, 14, 14).tooltip(Tooltip.create(Component.translatable("bannerhost.screen.more"))).build());
        }
        scroll(0);
        dismiss = addRenderableWidget(Button.builder(Component.translatable("bannerhost.screen.dismiss"), b -> press(SoldierMenu.DISMISS)).bounds(x, topPos + imageHeight - 24, 119, 18).build());
    }

    private final java.util.List<Button> offers = new java.util.ArrayList<>();
    @javax.annotation.Nullable private Button up, down;
    private int first;
    /** Shows six offers at a time, also when a pack has many. */
    private void scroll(int by) {
        int last = Math.max(0, offers.size() - SHOWN);
        first = Math.max(0, Math.min(last, first + by));
        for (int i = 0; i < offers.size(); i++) { var b = offers.get(i); b.visible = i >= first && i < first + SHOWN; b.setY(topPos + 54 + (i - first) * 21); }
        if (up != null) { up.active = first > 0; down.active = first < last; }
    }
    @Override public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (mx < leftPos + 178 || dy == 0) return super.mouseScrolled(mx, my, dx, dy);
        scroll(dy > 0 ? -1 : 1); return true;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        int o = menu.data.get(SoldierMenu.ORDER);
        follow.active = o != Order.Kind.FOLLOW.ordinal();
        guard.active = o != Order.Kind.GUARD.ordinal();
        dismiss.setMessage(Component.translatable(menu.data.get(SoldierMenu.REALLY) == 1 ? "bannerhost.screen.really" : "bannerhost.screen.dismiss"));
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF2B2118);
        g.fill(x + 2, y + 2, x + imageWidth - 2, y + imageHeight - 2, 0xFFCDBB95);
        g.fill(x + 176, y + 2, x + 177, y + imageHeight - 2, 0xFF7D6A47);
        for (var s : menu.slots) { g.fill(x + s.x - 1, y + s.y - 1, x + s.x + 17, y + s.y + 17, 0xFF5B4A30); g.fill(x + s.x, y + s.y, x + s.x + 16, y + s.y + 16, 0xFFA18D66); }
        g.fill(x + 28, y + 17, x + 76, y + 89, 0xFF3A2F20);
        if (menu.soldier == null) return;
        SoldierRenderer.portrait = true;
        try { InventoryScreen.renderEntityInInventoryFollowsMouse(g, x + 28, y + 17, x + 76, y + 89, 30, 0.0625F, mx, my, menu.soldier); }
        finally { SoldierRenderer.portrait = false; }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        int ink = 0xFF2B2118;
        g.drawString(font, title, 8, 6, ink, false);
        g.drawString(font, playerInventoryTitle, 8, inventoryLabelY, ink, false);
        var d = menu.data; int y = 18;
        for (var line : font.split(menu.className(), 74)) { g.drawString(font, line, 100, y, ink, false); y += 9; }
        y++;
        var mood = Morale.Mood.values()[Math.floorMod(d.get(SoldierMenu.MOOD), Morale.Mood.values().length)];
        for (var line : new Component[]{Component.translatable("bannerhost.screen.health", d.get(SoldierMenu.HEALTH), d.get(SoldierMenu.MAX_HEALTH)), Component.translatable("bannerhost.screen.attack", d.get(SoldierMenu.ATTACK) / 10.0),
                Component.translatable("bannerhost.screen.armor", d.get(SoldierMenu.ARMOR)), Component.translatable("bannerhost.screen.experience", d.get(SoldierMenu.EXPERIENCE)), Component.translatable("bannerhost.screen.service", d.get(SoldierMenu.SERVICE))}) { g.drawString(font, font.plainSubstrByWidth(line.getString(), 74), 100, y, ink, false); y += 9; }
        int color = switch (mood) { case EAGER -> 0xFF3E6A28; case STEADY -> ink; case SHAKEN -> 0xFF8F5A12; case BROKEN -> 0xFF9A2A20; };
        g.drawString(font, font.plainSubstrByWidth(Component.translatable("bannerhost.mood." + mood.name().toLowerCase(java.util.Locale.ROOT), d.get(SoldierMenu.MORALE)).getString(), 74), 100, y, color, false);
        g.drawString(font, Component.translatable("bannerhost.screen.orders"), 180, 6, ink, false);
        if (!menu.offers.isEmpty()) g.drawString(font, Component.translatable("bannerhost.screen.offers"), 180, 43, ink, false);
    }

    @Override public void render(GuiGraphics g, int mx, int my, float partial) { super.render(g, mx, my, partial); renderTooltip(g, mx, my);
        if (hoveredSlot instanceof SoldierMenu.TrinketSlot t && !t.hasItem() && menu.getCarried().isEmpty()) g.renderTooltip(font, Component.translatable("curios.identifier." + t.place), mx, my);
    }
}
