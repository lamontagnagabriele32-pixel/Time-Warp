package com.timewarp.timewarp.client.screen;

import com.timewarp.timewarp.TimeWarp;
import com.timewarp.timewarp.client.gui.components.UIColors;
import com.timewarp.timewarp.client.gui.components.UIPanel;
import com.timewarp.timewarp.client.gui.components.UIProgressBar;
import com.timewarp.timewarp.client.gui.components.UISlot;
import com.timewarp.timewarp.init.TimeWarpBlocks;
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
 * Redesigned Ancient Research Device GUI using professional UI components.
 *
 * Layout:
 * - Left Panel: Input slot (Void Deepslate/Void Stone) with ghost icon
 * - Center Panel: Process visualization with status bar and result preview
 * - Right Panel: Material slot (Temporalite) with ghost icon
 * - Bottom Panel: Status, requirements checklist
 *
 * Note: This is an instant-crafting machine (SimpleMachineBlockEntity).
 * The original tab system (DATABASE, CRYSTALS, RUNES, CIVILIZATION, TECHNOLOGY, GATE)
 * was purely decorative with no backend data - removed.
 * The progress bar is replaced with a status indicator since saturation
 * is immediate when both inputs are present.
 */
public class AncientResearchDeviceScreen extends AbstractContainerScreen<SimpleMachineMenu> {

    // UI Components
    private UIPanel leftPanel;
    private UIPanel centerPanel;
    private UIPanel rightPanel;
    private UIPanel bottomPanel;

    private UISlot inputSlot;
    private UISlot materialSlot;
    private UISlot outputSlot;

    private UIProgressBar statusBar;

    // Animation
    private float progressGlowIntensity = 0f;
    private int progressGlowDirection = 1;

    public AncientResearchDeviceScreen(SimpleMachineMenu menu, Inventory playerInv, Component title) {
        super(menu, playerInv, title);
        this.imageWidth = 280;
        this.imageHeight = 220;
        this.inventoryLabelY = 10000; // Hide vanilla inventory label
        this.titleLabelY = 10000;     // Hide vanilla title (we render our own)
    }

    @Override
    protected void init() {
        super.init();

        int centerX = width / 2;
        int centerY = height / 2;
        int panelWidth = 84;
        int panelHeight = 140;
        int panelGap = 10;
        int startX = centerX - (panelWidth * 3 + panelGap * 2) / 2;
        int panelY = centerY - panelHeight / 2 - 15;

        // Initialize panels
        initPanels(startX, panelY, panelWidth, panelHeight, panelGap);

        // Initialize slots
        initSlots(startX, panelY, panelWidth, panelHeight, panelGap);

        // Initialize status bar
        initStatusBar();
    }

    private void initPanels(int startX, int panelY, int panelWidth, int panelHeight, int panelGap) {
        // Left panel - Input
        leftPanel = new UIPanel(
            startX, panelY, panelWidth, panelHeight,
            UIColors.PANEL_BG_MEDIUM, UIColors.PANEL_BORDER,
            UIPanel.CornerStyle.RUNIC, UIPanel.BorderStyle.RUNIC, 1, 6
        );

        // Center panel - Process
        centerPanel = new UIPanel(
            startX + panelWidth + panelGap, panelY, panelWidth, panelHeight,
            UIColors.PANEL_BG_DARK, UIColors.ENERGY_ORANGE,
            UIPanel.CornerStyle.TEMPORAL, UIPanel.BorderStyle.ENERGY_CHANNEL, 2, 8
        );

        // Right panel - Material
        rightPanel = new UIPanel(
            startX + (panelWidth + panelGap) * 2, panelY, panelWidth, panelHeight,
            UIColors.PANEL_BG_MEDIUM, UIColors.PANEL_BORDER,
            UIPanel.CornerStyle.RUNIC, UIPanel.BorderStyle.RUNIC, 1, 6
        );

        // Bottom panel - Status
        int bottomY = panelY + panelHeight + 10;
        int bottomWidth = panelWidth * 3 + panelGap * 2;
        int bottomHeight = 60;
        bottomPanel = new UIPanel(
            startX, bottomY, bottomWidth, bottomHeight,
            UIColors.PANEL_BG_DARK, UIColors.PANEL_BORDER,
            UIPanel.CornerStyle.ROUNDED_MEDIUM, UIPanel.BorderStyle.DOUBLE, 1, 4
        );
    }

    private void initSlots(int startX, int panelY, int panelWidth, int panelHeight, int panelGap) {
        int slotSize = 22;
        int slotSpacing = 8;
        int panelCenterX = startX + panelWidth / 2;
        int slotY = panelY + panelHeight / 2 - slotSize / 2;

        // Input slot (left panel) - Void Deepslate or Void Stone
        inputSlot = new UISlot(panelCenterX - slotSize / 2, slotY, slotSize, 0)
            .setGhostStack(new ItemStack(TimeWarpBlocks.VOID_DEEPSLATE.get()))
            .setTooltipProvider(slot -> List.of(
                Component.translatable("gui.timewarp.ancient_research_device.slot_input"),
                Component.translatable("gui.timewarp.ancient_research_device.slot_input_desc")
            ));

        // Material slot (right panel) - Temporalite
        int materialPanelX = startX + (panelWidth + panelGap) * 2;
        int materialCenterX = materialPanelX + panelWidth / 2;
        materialSlot = new UISlot(materialCenterX - slotSize / 2, slotY, slotSize, 1)
            .setGhostStack(new ItemStack(TimeWarpItems.TEMPORALITE.get()))
            .setTooltipProvider(slot -> List.of(
                Component.translatable("gui.timewarp.ancient_research_device.slot_material"),
                Component.translatable("gui.timewarp.ancient_research_device.slot_material_desc")
            ));

        // Output slot (center panel) - Temporalite Ore / Deepslate Temporalite Ore
        int outputCenterX = startX + panelWidth + panelGap + panelWidth / 2;
        outputSlot = new UISlot(outputCenterX - slotSize / 2, slotY, slotSize + 4, 2)
            .setState(UISlot.State.OUTPUT)
            .setAnimated(true)
            .setShowStackSize(false)
            .setTooltipProvider(slot -> List.of(
                Component.translatable("gui.timewarp.ancient_research_device.slot_output"),
                Component.translatable("gui.timewarp.ancient_research_device.slot_output_desc")
            ));
    }

    private void initStatusBar() {
        int centerPanelX = leftPanel.getX() + leftPanel.getWidth() + 10;
        int centerPanelY = leftPanel.getY();
        int barWidth = leftPanel.getWidth() - 16;
        int barHeight = 8;
        int barX = centerPanelX + 8;

        // Status bar - shows "Ready to Saturate" or "Saturation Complete" state
        statusBar = new UIProgressBar(barX, centerPanelY + centerPanel.getHeight() / 2 - 4, barWidth, barHeight, UIProgressBar.Style.ENERGY)
            .setLabel("Status")
            .setShowPercentage(false)
            .setAnimated(true)
            .setCornerRadius(3)
            .setPulsate(false);
    }

    @Override
    protected void containerTick() {
        super.containerTick();

        // Update slot states from menu
        updateSlotStates();

        // Animate status glow when crafting is possible
        boolean hasInput = !menu.getSlot(0).getItem().isEmpty();
        boolean hasMaterial = !menu.getSlot(1).getItem().isEmpty();
        boolean hasOutput = !menu.getSlot(2).getItem().isEmpty();

        if (hasInput && hasMaterial && !hasOutput) {
            progressGlowIntensity += 0.03f * progressGlowDirection;
            if (progressGlowIntensity >= 1.0f) {
                progressGlowIntensity = 1.0f;
                progressGlowDirection = -1;
            } else if (progressGlowIntensity <= 0.3f) {
                progressGlowIntensity = 0.3f;
                progressGlowDirection = 1;
            }
            centerPanel.setGlow(progressGlowIntensity, UIColors.GLOW_WHITE);
            statusBar.setProgress(1.0f);
            statusBar.setLabel("Ready to Saturate");
        } else if (hasOutput) {
            centerPanel.setGlow(0.5f, UIColors.GLOW_VIOLET);
            statusBar.setProgress(1.0f);
            statusBar.setLabel("Saturation Complete");
        } else {
            centerPanel.setGlow(0f);
            progressGlowIntensity = 0f;
            progressGlowDirection = 1;
            statusBar.setProgress(0f);
            if (!hasInput) {
                statusBar.setLabel("Awaiting Void Deepslate or Void Stone");
            } else {
                statusBar.setLabel("Awaiting Temporalite");
            }
        }
    }

    private void updateSlotStates() {
        // Update input slot
        ItemStack inputStack = menu.getSlot(0).getItem();
        inputSlot.setStack(inputStack);
        boolean validInput = inputStack.isEmpty() ||
            inputStack.is(TimeWarpBlocks.VOID_DEEPSLATE.get().asItem()) ||
            inputStack.is(TimeWarpBlocks.VOID_STONE.get().asItem());
        if (!inputStack.isEmpty() && !validInput) {
            inputSlot.setState(UISlot.State.INVALID);
        } else {
            inputSlot.setState(UISlot.State.EMPTY);
        }

        // Update material slot
        ItemStack materialStack = menu.getSlot(1).getItem();
        materialSlot.setStack(materialStack);
        if (!materialStack.isEmpty() && !materialStack.is(TimeWarpItems.TEMPORALITE.get())) {
            materialSlot.setState(UISlot.State.INVALID);
        } else {
            materialSlot.setState(UISlot.State.EMPTY);
        }

        // Update output slot
        ItemStack outputStack = menu.getSlot(2).getItem();
        outputSlot.setStack(outputStack);
        boolean hasInput = !menu.getSlot(0).getItem().isEmpty();
        boolean hasMaterial = !menu.getSlot(1).getItem().isEmpty();
        if (!outputStack.isEmpty()) {
            outputSlot.setState(UISlot.State.FILLED);
            outputSlot.setAnimated(true);
        } else {
            outputSlot.setState(UISlot.State.OUTPUT);
            outputSlot.setAnimated(hasInput && hasMaterial);
        }
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        // Render panels
        leftPanel.render(guiGraphics);
        centerPanel.render(guiGraphics);
        rightPanel.render(guiGraphics);
        bottomPanel.render(guiGraphics);

        // Render panel titles
        renderPanelTitles(guiGraphics);

        // Render slots
        inputSlot.render(guiGraphics, mouseX, mouseY, font);
        materialSlot.render(guiGraphics, mouseX, mouseY, font);
        outputSlot.render(guiGraphics, mouseX, mouseY, font);

        // Render status bar
        statusBar.render(guiGraphics, font);

        // Render result preview info in center panel
        renderResultPreview(guiGraphics);

        // Render requirements checklist in bottom panel
        renderRequirements(guiGraphics);
    }

    private void renderPanelTitles(GuiGraphics guiGraphics) {
        // Left panel title
        String leftTitle = Component.translatable("gui.timewarp.ancient_research_device.panel.input").getString();
        int leftTitleX = leftPanel.getX() + (leftPanel.getWidth() - font.width(leftTitle)) / 2;
        guiGraphics.drawString(font, leftTitle, leftTitleX, leftPanel.getY() - 14, UIColors.TEXT_LIGHT, false);

        // Center panel title
        String centerTitle = Component.translatable("gui.timewarp.ancient_research_device.panel.process").getString();
        int centerTitleX = centerPanel.getX() + (centerPanel.getWidth() - font.width(centerTitle)) / 2;
        guiGraphics.drawString(font, centerTitle, centerTitleX, centerPanel.getY() - 14, UIColors.ENERGY_ORANGE, false);

        // Right panel title
        String rightTitle = Component.translatable("gui.timewarp.ancient_research_device.panel.material").getString();
        int rightTitleX = rightPanel.getX() + (rightPanel.getWidth() - font.width(rightTitle)) / 2;
        guiGraphics.drawString(font, rightTitle, rightTitleX, rightPanel.getY() - 14, UIColors.TEXT_LIGHT, false);
    }

    private void renderResultPreview(GuiGraphics guiGraphics) {
        ItemStack inputStack = menu.getSlot(0).getItem();
        ItemStack materialStack = menu.getSlot(1).getItem();

        if (!inputStack.isEmpty() && !materialStack.isEmpty()) {
            String previewText;
            if (inputStack.is(TimeWarpBlocks.VOID_DEEPSLATE.get().asItem())) {
                previewText = Component.translatable("gui.timewarp.ancient_research_device.preview.deepslate_temporalite_ore").getString();
            } else if (inputStack.is(TimeWarpBlocks.VOID_STONE.get().asItem())) {
                previewText = Component.translatable("gui.timewarp.ancient_research_device.preview.temporalite_ore").getString();
            } else {
                previewText = Component.translatable("gui.timewarp.ancient_research_device.preview.unknown").getString();
            }

            int textX = centerPanel.getX() + (centerPanel.getWidth() - font.width(previewText)) / 2;
            int textY = centerPanel.getY() + centerPanel.getHeight() - 28;
            guiGraphics.drawString(font, previewText, textX, textY, UIColors.TEXT_LIGHT, false);
        } else {
            String waitingText = Component.translatable("gui.timewarp.ancient_research_device.waiting").getString();
            int textX = centerPanel.getX() + (centerPanel.getWidth() - font.width(waitingText)) / 2;
            int textY = centerPanel.getY() + centerPanel.getHeight() - 28;
            guiGraphics.drawString(font, waitingText, textX, textY, UIColors.TEXT_MEDIUM, false);
        }
    }

    private void renderRequirements(GuiGraphics guiGraphics) {
        int x = bottomPanel.getX() + 12;
        int y = bottomPanel.getY() + 10;
        int lineHeight = 14;

        // Title
        String reqTitle = Component.translatable("gui.timewarp.ancient_research_device.requirements").getString();
        guiGraphics.drawString(font, reqTitle, x, y, UIColors.TEXT_WHITE, false);
        y += lineHeight + 2;

        // Check requirements
        boolean hasInput = !menu.getSlot(0).getItem().isEmpty() &&
            (menu.getSlot(0).getItem().is(TimeWarpBlocks.VOID_DEEPSLATE.get().asItem()) ||
             menu.getSlot(0).getItem().is(TimeWarpBlocks.VOID_STONE.get().asItem()));
        boolean hasMaterial = !menu.getSlot(1).getItem().isEmpty() &&
            menu.getSlot(1).getItem().is(TimeWarpItems.TEMPORALITE.get());

        renderRequirementLine(guiGraphics, x, y, "gui.timewarp.ancient_research_device.req.input", hasInput);
        y += lineHeight;
        renderRequirementLine(guiGraphics, x, y, "gui.timewarp.ancient_research_device.req.material", hasMaterial);
    }

    private void renderRequirementLine(GuiGraphics guiGraphics, int x, int y, String key, boolean met) {
        int checkColor = met ? UIColors.SUCCESS_GREEN : UIColors.ERROR_RED;
        String checkChar = met ? "✓" : "✗";

        guiGraphics.drawString(font, checkChar, x, y, checkColor, false);
        Component text = Component.translatable(key);
        guiGraphics.drawString(font, text, x + 14, y, met ? UIColors.TEXT_LIGHT : UIColors.TEXT_DISABLED, false);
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

        // Custom tooltips for slots
        renderCustomTooltips(guiGraphics, mouseX, mouseY);
    }

    private void renderCustomTooltips(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        if (hoveredSlot != null) {
            int slotIndex = hoveredSlot.index;
            if (slotIndex <= 1 && !hoveredSlot.hasItem()) {
                String[] slotKeys = {
                    "gui.timewarp.ancient_research_device.slot_input",
                    "gui.timewarp.ancient_research_device.slot_material"
                };
                if (slotIndex < slotKeys.length) {
                    guiGraphics.renderTooltip(font,
                        Component.translatable(slotKeys[slotIndex]),
                        mouseX, mouseY);
                    return;
                }
            }
        }

        renderTooltip(guiGraphics, mouseX, mouseY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}