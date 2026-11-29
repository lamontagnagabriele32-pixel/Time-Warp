package com.timewarp.timewarp.client.screen;

import com.timewarp.timewarp.TimeWarp;
import com.timewarp.timewarp.client.gui.components.UIColors;
import com.timewarp.timewarp.menu.SimpleMachineMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Shared screen class for the Input + Material -> Output machines (Rune Research Table,
 * Crystal Resonator, Ancient Research Device, Rune Altar). Each machine gets its own
 * texture (named after the machine) with its own accent colour, emblem and ghost icons
 * baked in; this class just blits it and adds labels, hints and slot tooltips. Slot
 * coordinates in {@link SimpleMachineMenu} match the slot frames baked into the textures.
 */
public class SimpleMachineScreen extends AbstractContainerScreen<SimpleMachineMenu> {

    /** Light lavender label colour: the themed void panel is dark, vanilla's 0x404040 would be unreadable. */
    private static final int TEXT_LIGHT = com.timewarp.timewarp.client.gui.components.UIColors.TEXT_LIGHT & 0xFFFFFF;

    /** Each machine has its own texture and its own slot-hint keys ("gui.timewarp.<machine>.slot1/slot2"). */
    private final ResourceLocation texture;
    private final String machineKey;

    public SimpleMachineScreen(SimpleMachineMenu menu, Inventory playerInv, Component title, String machineKey) {
        super(menu, playerInv, title);
        this.machineKey = machineKey;
        this.texture = ResourceLocation.fromNamespaceAndPath(TimeWarp.MODID, "textures/gui/container/" + machineKey + ".png");
        this.imageWidth = 176;
        this.imageHeight = 166;
        // Standard vanilla placement for a 166-tall single-row machine screen (matches
        // where the real texture's own bottom border sits relative to the player-
        // inventory section it already includes).
        this.inventoryLabelY = 72;
    }

    @Override
    protected void init() {
        super.init();
        // Centre both labels horizontally instead of vanilla's left alignment.
        titleLabelX = (imageWidth - font.width(title)) / 2;
        inventoryLabelX = (imageWidth - font.width(playerInventoryTitle)) / 2;
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        guiGraphics.blit(texture, x, y, 0, 0, imageWidth, imageHeight, 256, 256);
        var result = menu.getSlot(2);
        if (result.hasItem()) {
            float cycle = (net.minecraft.Util.getMillis() % 1600L) / 1600f;
            int alpha = 176 + Math.round(55 * net.minecraft.util.Mth.sin(cycle * net.minecraft.util.Mth.TWO_PI));
            int highlight = (alpha << 24) | (UIColors.TEMPORAL_CYAN & 0xFFFFFF);
            guiGraphics.renderOutline(x + result.x - 1, y + result.y - 1, 18, 18, highlight);
        }
    }

    /** Draws a state read from the existing menu and the machine's recipe diagnostics. */
    private void renderRecipeState(GuiGraphics g) {
        var be = menu.getBlockEntity();
        var inv = be.getInventory();
        var input = inv.getStackInSlot(0);
        var material = inv.getStackInSlot(1);
        if (!menu.getSlot(2).getItem().isEmpty()) {
            drawRecipeLine(g, Component.translatable("gui.timewarp.machine.ready"), UIColors.SUCCESS_GREEN);
            return;
        }
        if (input.isEmpty() || material.isEmpty()) {
            drawRecipeLine(g, Component.translatable("gui.timewarp.machine.waiting"), UIColors.TEXT_MEDIUM);
            return;
        }
        String key = be.describeFailure(input, material);
        if (key == null) return;
        drawRecipeLine(g, Component.translatable(key), UIColors.ERROR_RED);
    }

    private void drawRecipeLine(GuiGraphics g, Component message, int color) {
        var lines = font.split(message, 150);
        int y = 17;
        for (var line : lines) {
            g.drawString(font, line, (imageWidth - font.width(line)) / 2, y, color, false);
            y += 10;
        }
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(font, title, titleLabelX, titleLabelY, TEXT_LIGHT, false);
        guiGraphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TEXT_LIGHT, false);
        renderRecipeState(guiGraphics);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        // Empty input slots name themselves on hover, since the baked-in ghost icons are only hints.
        if (hoveredSlot != null && !hoveredSlot.hasItem() && hoveredSlot.index <= 1) {
            guiGraphics.renderTooltip(font,
                    Component.translatable("gui.timewarp." + machineKey + ".slot" + (hoveredSlot.index + 1)),
                    mouseX, mouseY);
        } else {
            renderTooltip(guiGraphics, mouseX, mouseY);
        }
    }
}
