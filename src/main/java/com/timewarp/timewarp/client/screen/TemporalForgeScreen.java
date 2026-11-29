package com.timewarp.timewarp.client.screen;

import com.timewarp.timewarp.TimeWarp;
import com.timewarp.timewarp.client.gui.components.UIColors;
import com.timewarp.timewarp.menu.TemporalForgeMenu;
import com.timewarp.timewarp.network.TemporalizeRequestPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Keeps decoration, the crafting progress and the real menu slots aligned. */
public class TemporalForgeScreen extends AbstractContainerScreen<TemporalForgeMenu> {
    private static final String KEY = "gui.timewarp.temporal_forge.";
    private static final ResourceLocation FRAME = ResourceLocation.fromNamespaceAndPath(TimeWarp.MODID,
            "textures/gui/container/temporal_forge.png");
    private Button temporalize;

    public TemporalForgeScreen(TemporalForgeMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = 176;
        imageHeight = 202;
        inventoryLabelY = 108;
    }

    @Override
    protected void init() {
        super.init();
        titleLabelX = (imageWidth - font.width(title)) / 2;
        temporalize = addRenderableWidget(Button.builder(Component.translatable(KEY + "temporalize"),
                button -> TimeWarp.NETWORK.sendToServer(new TemporalizeRequestPacket(menu.getBlockEntity().getBlockPos())))
                .bounds(leftPos + 38, topPos + 86, 100, 19).build());
        temporalize.active = menu.canStart();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        temporalize.active = menu.canStart();
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(FRAME, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);
        for (Slot slot : menu.slots) {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            int rim = slot.index == 3 && slot.hasItem() ? UIColors.TEMPORAL_CYAN : UIColors.SLOT_BORDER;
            graphics.fill(x - 1, y - 1, x + 17, y + 17, rim);
            graphics.fill(x, y, x + 16, y + 16, UIColors.SLOT_BG);
        }
        graphics.drawString(font, "→", leftPos + 110, topPos + 33,
                menu.canStart() || menu.isProcessing() ? UIColors.TEMPORAL_CYAN : UIColors.TEXT_DARK, false);
        int max = menu.getMaxEnergy();
        drawBar(graphics, topPos + 50, max > 0 ? (float) menu.getEnergy() / max : 0, UIColors.ENERGY_FILL);
        if (menu.isProcessing()) {
            drawBar(graphics, topPos + 79, menu.craftProgress(), UIColors.PROGRESS_FILL);
        }
    }

    private void drawBar(GuiGraphics graphics, int y, float ratio, int color) {
        int x = leftPos + 8;
        graphics.fill(x, y, x + 160, y + 3, UIColors.PROGRESS_BG);
        graphics.fill(x, y, x + Mth.floor(160 * Mth.clamp(ratio, 0, 1)), y + 3, color);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, UIColors.TEXT_WHITE, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, UIColors.TEXT_LIGHT, false);
        String energy = menu.getEnergy() + " / " + menu.getMaxEnergy() + " FE";
        graphics.drawString(font, energy, 8, 56, UIColors.TEXT_LIGHT, false);
        String status = Component.translatable(menu.getAnimationState().getTranslationKey()).getString();
        int x = (imageWidth - font.width(status)) / 2;
        graphics.drawString(font, status, Math.max(8, x), 68, UIColors.TEMPORAL_CYAN, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (hoveredSlot != null && !hoveredSlot.hasItem() && hoveredSlot.index < 3) {
            graphics.renderTooltip(font, Component.translatable(KEY + "slot" + (hoveredSlot.index + 1)), mouseX, mouseY);
        } else if (mouseX >= leftPos + 8 && mouseX < leftPos + 168
                && mouseY >= topPos + 48 && mouseY < topPos + 65) {
            graphics.renderTooltip(font, font.split(Component.translatable(KEY + "energy_hint"), 180), mouseX, mouseY);
        } else {
            renderTooltip(graphics, mouseX, mouseY);
        }
    }
}
