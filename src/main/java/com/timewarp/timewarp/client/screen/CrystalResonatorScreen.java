package com.timewarp.timewarp.client.screen;

import com.timewarp.timewarp.TimeWarp;
import com.timewarp.timewarp.blockentity.CrystalResonatorBlockEntity;
import com.timewarp.timewarp.client.gui.components.UIColors;
import com.timewarp.timewarp.client.gui.components.UIPanel;
import com.timewarp.timewarp.client.gui.components.UIProgressBar;
import com.timewarp.timewarp.client.gui.components.UISlot;
import com.timewarp.timewarp.init.TimeWarpItems;
import com.timewarp.timewarp.menu.SimpleMachineMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Redesigned Crystal Resonator GUI using professional UI components.
 *
 * Layout:
 * - Main panel with input/output slots
 * - Crystal portrait panel (left) showing the memory crystal
 * - Center: Recipe preview showing what will be produced
 * - Bottom: Status indicator showing ready/complete state
 *
 * Note: This is an instant-crafting machine (SimpleMachineBlockEntity).
 * No progress bar, no playback controls - the result is computed immediately
 * when both inputs are present.
 */
public class CrystalResonatorScreen extends AbstractContainerScreen<SimpleMachineMenu> {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation(TimeWarp.MODID, "textures/gui/container/crystal_resonator.png");
    private static final int TEX_W = 176;
    private static final int TEX_H = 166;

    // UI Components
    private UIPanel mainPanel;
    private UIPanel crystalPanel;
    private UIPanel previewPanel;

    private UISlot inputSlot;
    private UISlot materialSlot;
    private UISlot outputSlot;

    private UIProgressBar statusBar;

    public CrystalResonatorScreen(SimpleMachineMenu menu, Inventory playerInv, Component title) {
        super(menu, playerInv, title);
        this.imageWidth = TEX_W;
        this.imageHeight = TEX_H;
        this.inventoryLabelY = 10000;
        this.titleLabelY = 10000;
    }

    @Override
    protected void init() {
        super.init();

        int centerX = width / 2;
        int centerY = height / 2;
        int panelX = centerX - TEX_W / 2;
        int panelY = centerY - TEX_H / 2;

        initPanels(panelX, panelY);
        initSlots(panelX, panelY);
        initStatusBar(panelX, panelY);
    }

    private void initPanels(int panelX, int panelY) {
        // Main background panel
        mainPanel = new UIPanel(
            panelX, panelY, TEX_W, TEX_H,
            UIColors.PANEL_BG_DARK, UIColors.PANEL_BORDER,
            UIPanel.CornerStyle.RUNIC, UIPanel.BorderStyle.RUNIC, 1, 6
        );

        // Crystal portrait panel (left)
        crystalPanel = new UIPanel(
            panelX + 10, panelY + 8, 50, 50,
            UIColors.PANEL_BG_MEDIUM, UIColors.TEMPORAL_CYAN_DIM,
            UIPanel.CornerStyle.ROUNDED_MEDIUM, UIPanel.BorderStyle.GLOWING, 1, 4
        );

        // Preview panel (center) - shows what will be crafted
        previewPanel = new UIPanel(
            panelX + 70, panelY + 8, 96, 50,
            UIColors.PANEL_BG_MEDIUM, UIColors.VIOLET_DIM,
            UIPanel.CornerStyle.ROUNDED_SMALL, UIPanel.BorderStyle.SINGLE, 1, 3
        );
    }

    private void initSlots(int panelX, int panelY) {
        int slotSize = 18;

        // Input slot (memory crystal) - left panel area
        inputSlot = new UISlot(panelX + 22, panelY + 48, slotSize, 0)
            .setGhostStack(new ItemStack(TimeWarpItems.MEMORY_CRYSTAL_001.get()))
            .setTooltipProvider(slot -> List.of(
                Component.translatable("gui.timewarp.crystal_resonator.slot_crystal"),
                Component.translatable("gui.timewarp.crystal_resonator.slot_crystal_desc")
            ));

        // Material slot (temporalite) - below input
        materialSlot = new UISlot(panelX + 22, panelY + 48 + slotSize + 4, slotSize, 1)
            .setGhostStack(new ItemStack(TimeWarpItems.TEMPORALITE.get()))
            .setTooltipProvider(slot -> List.of(
                Component.translatable("gui.timewarp.crystal_resonator.slot_temporalite"),
                Component.translatable("gui.timewarp.crystal_resonator.slot_temporalite_desc")
            ));

        // Output slot (temporal rune) - right side
        outputSlot = new UISlot(panelX + 134, panelY + 48, slotSize, 2)
            .setState(UISlot.State.OUTPUT)
            .setAnimated(true)
            .setShowStackSize(false)
            .setTooltipProvider(slot -> List.of(
                Component.translatable("gui.timewarp.crystal_resonator.slot_output"),
                Component.translatable("gui.timewarp.crystal_resonator.slot_output_desc")
            ));
    }

    private void initStatusBar(int panelX, int panelY) {
        int barX = panelX + 10;
        int barY = panelY + TEX_H - 18;
        int barWidth = TEX_W - 20;

        // Status bar - shows "Ready" or "Complete" state, not a progress bar
        statusBar = new UIProgressBar(barX, barY, barWidth, 6, UIProgressBar.Style.TEMPORAL)
            .setLabel("Status")
            .setShowPercentage(false)
            .setAnimated(true)
            .setCornerRadius(2)
            .setPulsate(false);
    }

    @Override
    protected void containerTick() {
        super.containerTick();

        // Update slots
        updateSlotStates();

        // Update status bar based on crafting state (instant crafting)
        boolean hasInput = !menu.getSlot(0).getItem().isEmpty();
        boolean hasMaterial = !menu.getSlot(1).getItem().isEmpty();
        boolean hasOutput = !menu.getSlot(2).getItem().isEmpty();

        if (hasInput && hasMaterial && !hasOutput) {
            // Ready to craft - inputs present, output not yet taken
            statusBar.setProgress(1.0f);
            statusBar.setLabel("Ready to Resonate");
        } else if (hasOutput) {
            // Has result waiting to be taken
            statusBar.setProgress(1.0f);
            statusBar.setLabel("Resonance Complete");
        } else {
            // Waiting for inputs
            statusBar.setProgress(0f);
            statusBar.setLabel("Awaiting Crystal & Temporalite");
        }
    }

    private void updateSlotStates() {
        ItemStack inputStack = menu.getSlot(0).getItem();
        inputSlot.setStack(inputStack);
        if (!inputStack.isEmpty() && !(inputStack.getItem() instanceof com.timewarp.timewarp.item.MemoryCrystalItem)) {
            inputSlot.setState(UISlot.State.INVALID);
        } else {
            inputSlot.setState(UISlot.State.EMPTY);
        }

        ItemStack materialStack = menu.getSlot(1).getItem();
        materialSlot.setStack(materialStack);
        if (!materialStack.isEmpty() && !materialStack.is(TimeWarpItems.TEMPORALITE.get())) {
            materialSlot.setState(UISlot.State.INVALID);
        } else {
            materialSlot.setState(UISlot.State.EMPTY);
        }

        ItemStack outputStack = menu.getSlot(2).getItem();
        outputSlot.setStack(outputStack);
        if (!outputStack.isEmpty()) {
            outputSlot.setState(UISlot.State.FILLED);
            outputSlot.setAnimated(true);
        } else {
            outputSlot.setState(UISlot.State.OUTPUT);
            outputSlot.setAnimated(false);
        }
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        // Render panels
        mainPanel.render(guiGraphics);
        crystalPanel.render(guiGraphics);
        previewPanel.render(guiGraphics);

        // Render panel titles
        renderPanelTitles(guiGraphics);

        // Render crystal portrait
        renderCrystalPortrait(guiGraphics);

        // Render recipe preview
        renderRecipePreview(guiGraphics);

        // Render slots
        inputSlot.render(guiGraphics, mouseX, mouseY, font);
        materialSlot.render(guiGraphics, mouseX, mouseY, font);
        outputSlot.render(guiGraphics, mouseX, mouseY, font);

        // Render status bar
        statusBar.render(guiGraphics, font);
    }

    private void renderPanelTitles(GuiGraphics guiGraphics) {
        String crystalTitle = Component.translatable("gui.timewarp.crystal_resonator.panel.crystal").getString();
        guiGraphics.drawString(font, crystalTitle,
            crystalPanel.getX() + (crystalPanel.getWidth() - font.width(crystalTitle)) / 2,
            crystalPanel.getY() - 12, UIColors.TEXT_LIGHT, false);

        String previewTitle = Component.translatable("gui.timewarp.crystal_resonator.panel.preview").getString();
        guiGraphics.drawString(font, previewTitle,
            previewPanel.getX() + (previewPanel.getWidth() - font.width(previewTitle)) / 2,
            previewPanel.getY() - 12, UIColors.VIOLET_ACCENT, false);
    }

    private void renderCrystalPortrait(GuiGraphics guiGraphics) {
        // Render the crystal item in the portrait panel
        ItemStack crystalStack = menu.getSlot(0).getItem();
        if (!crystalStack.isEmpty()) {
            int centerX = crystalPanel.getX() + crystalPanel.getWidth() / 2;
            int centerY = crystalPanel.getY() + crystalPanel.getHeight() / 2;

            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate(centerX - 8, centerY - 8, 0);
            guiGraphics.pose().scale(2.0f, 2.0f, 1.0f);
            guiGraphics.renderItem(crystalStack, 0, 0);
            guiGraphics.pose().popPose();
        }

        // Draw crystal type label
        if (!crystalStack.isEmpty() && crystalStack.getItem() instanceof com.timewarp.timewarp.item.MemoryCrystalItem crystalItem) {
            String label = Component.translatable("item.timewarp.memory_crystal_" + String.format("%03d", crystalItem.getRecordingId()) + ".title").getString();
            int labelX = crystalPanel.getX() + (crystalPanel.getWidth() - font.width(label)) / 2;
            guiGraphics.drawString(font, label, labelX, crystalPanel.getY() + crystalPanel.getHeight() + 4, UIColors.TEXT_MEDIUM, false);
        }
    }

    private void renderRecipePreview(GuiGraphics guiGraphics) {
        ItemStack inputStack = menu.getSlot(0).getItem();
        ItemStack materialStack = menu.getSlot(1).getItem();
        ItemStack outputStack = menu.getSlot(2).getItem();

        int centerX = previewPanel.getX() + previewPanel.getWidth() / 2;
        int centerY = previewPanel.getY() + previewPanel.getHeight() / 2;

        if (!inputStack.isEmpty() && !materialStack.isEmpty()) {
            // Show what will be produced
            if (!outputStack.isEmpty()) {
                // Output already computed - show it
                guiGraphics.pose().pushPose();
                guiGraphics.pose().translate(centerX - 8, centerY - 8, 0);
                guiGraphics.pose().scale(2.0f, 2.0f, 1.0f);
                guiGraphics.renderItem(outputStack, 0, 0);
                guiGraphics.pose().popPose();
            } else {
                // Show ghost of output
                ItemStack previewStack = new ItemStack(TimeWarpItems.TEMPORAL_RUNE.get());
                guiGraphics.pose().pushPose();
                guiGraphics.pose().translate(centerX - 8, centerY - 8, 0);
                guiGraphics.pose().scale(2.0f, 2.0f, 1.0f);
                guiGraphics.setColor(1.0f, 1.0f, 1.0f, 0.5f);
                guiGraphics.renderItem(previewStack, 0, 0);
                guiGraphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
                guiGraphics.pose().popPose();
            }

            String readyText = Component.translatable("gui.timewarp.crystal_resonator.ready").getString();
            int textX = previewPanel.getX() + (previewPanel.getWidth() - font.width(readyText)) / 2;
            guiGraphics.drawString(font, readyText, textX, previewPanel.getY() + previewPanel.getHeight() - 10, UIColors.SUCCESS_GREEN, false);
        } else {
            String waitingText = Component.translatable("gui.timewarp.crystal_resonator.waiting").getString();
            int textX = previewPanel.getX() + (previewPanel.getWidth() - font.width(waitingText)) / 2;
            guiGraphics.drawString(font, waitingText, textX, centerY - 4, UIColors.TEXT_MEDIUM, false);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        // Title
        String title = this.title.getString();
        int titleX = (imageWidth - font.width(title)) / 2;
        guiGraphics.drawString(font, title, titleX, 6, UIColors.TEXT_WHITE, false);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);

        // Custom tooltips
        renderCustomTooltips(guiGraphics, mouseX, mouseY);
    }

    private void renderCustomTooltips(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        if (hoveredSlot != null) {
            int slotIndex = hoveredSlot.index;
            if (slotIndex == 0 && !hoveredSlot.hasItem()) {
                guiGraphics.renderTooltip(font,
                    Component.translatable("gui.timewarp.crystal_resonator.slot_crystal"), mouseX, mouseY);
            } else if (slotIndex == 1 && !hoveredSlot.hasItem()) {
                guiGraphics.renderTooltip(font,
                    Component.translatable("gui.timewarp.crystal_resonator.slot_temporalite"), mouseX, mouseY);
            } else if (slotIndex == 2 && !hoveredSlot.hasItem()) {
                guiGraphics.renderTooltip(font,
                    Component.translatable("gui.timewarp.crystal_resonator.slot_output"), mouseX, mouseY);
            }
        }

        renderTooltip(guiGraphics, mouseX, mouseY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}