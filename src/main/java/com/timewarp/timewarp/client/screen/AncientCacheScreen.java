package com.timewarp.timewarp.client.screen;

import com.timewarp.timewarp.client.gui.components.UIColors;
import com.timewarp.timewarp.client.gui.components.UIPanel;
import com.timewarp.timewarp.menu.AncientCacheMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public final class AncientCacheScreen extends AbstractContainerScreen<AncientCacheMenu> {
    private UIPanel frame;

    public AncientCacheScreen(AncientCacheMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = 168;
        inventoryLabelY = 73;
    }

    @Override
    protected void init() {
        super.init();
        titleLabelX = (imageWidth - font.width(title)) / 2;
        inventoryLabelX = (imageWidth - font.width(playerInventoryTitle)) / 2;
        frame = new UIPanel(leftPos, topPos, imageWidth, imageHeight,
                UIColors.PANEL_BG_MEDIUM, UIColors.PANEL_BORDER_LIGHT,
                UIPanel.CornerStyle.RUNIC, UIPanel.BorderStyle.DOUBLE, 1, 4);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        frame.render(graphics);
        for (Slot slot : menu.slots) {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            int rim = slot.index < 27 ? UIColors.PANEL_BORDER_LIGHT : UIColors.SLOT_BORDER;
            graphics.fill(x - 1, y - 1, x + 17, y + 17, rim);
            graphics.fill(x, y, x + 16, y + 16, UIColors.SLOT_BG);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, UIColors.TEXT_WHITE, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, UIColors.TEXT_LIGHT, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
