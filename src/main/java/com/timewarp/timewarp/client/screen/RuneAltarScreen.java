package com.timewarp.timewarp.client.screen;

import com.timewarp.timewarp.TimeWarp;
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
import net.minecraft.world.item.enchantment.Enchantment;

import java.util.ArrayList;
import java.util.List;

/**
 * Redesigned Rune Altar GUI using professional UI components.
 *
 * Layout:
 * - Left Panel: Armor slot with ghost icon and enchantment preview
 * - Center Panel: Process visualization with status bar and result preview
 * - Right Panel: Rune slot (Stability/Flow/Echo/Convergence) with ghost icon
 * - Bottom Panel: Status, requirements checklist showing current enchantment level
 *
 * Note: This is an instant-crafting machine (SimpleMachineBlockEntity).
 * The "progress" bar is replaced with a status indicator since enchantment
 * upgrade is immediate when both armor and rune are present.
 */
public class RuneAltarScreen extends AbstractContainerScreen<SimpleMachineMenu> {

    // UI Components
    private UIPanel leftPanel;
    private UIPanel centerPanel;
    private UIPanel rightPanel;
    private UIPanel bottomPanel;

    private UISlot armorSlot;
    private UISlot runeSlot;
    private UISlot outputSlot;

    private UIProgressBar statusBar;

    // Animation
    private float progressGlowIntensity = 0f;
    private int progressGlowDirection = 1;

    public RuneAltarScreen(SimpleMachineMenu menu, Inventory playerInv, Component title) {
        super(menu, playerInv, title);
        this.imageWidth = 280;
        this.imageHeight = 220;
        this.inventoryLabelY = 10000;
        this.titleLabelY = 10000;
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

        initPanels(startX, panelY, panelWidth, panelHeight, panelGap);
        initSlots(startX, panelY, panelWidth, panelHeight, panelGap);
        initStatusBar();
    }

    private void initPanels(int startX, int panelY, int panelWidth, int panelHeight, int panelGap) {
        // Left panel - Armor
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

        // Right panel - Rune
        rightPanel = new UIPanel(
            startX + (panelWidth + panelGap) * 2, panelY, panelWidth, panelHeight,
            UIColors.PANEL_BG_MEDIUM, UIColors.PANEL_BORDER,
            UIPanel.CornerStyle.RUNIC, UIPanel.BorderStyle.RUNIC, 1, 6
        );

        // Bottom panel - Status
        int bottomY = panelY + panelHeight + 10;
        int bottomWidth = panelWidth * 3 + panelGap * 2;
        int bottomHeight = 70;
        bottomPanel = new UIPanel(
            startX, bottomY, bottomWidth, bottomHeight,
            UIColors.PANEL_BG_DARK, UIColors.PANEL_BORDER,
            UIPanel.CornerStyle.ROUNDED_MEDIUM, UIPanel.BorderStyle.DOUBLE, 1, 4
        );
    }

    private void initSlots(int startX, int panelY, int panelWidth, int panelHeight, int panelGap) {
        int slotSize = 22;
        int panelCenterX = startX + panelWidth / 2;
        int slotY = panelY + panelHeight / 2 - slotSize / 2;

        // Armor slot (left panel)
        armorSlot = new UISlot(panelCenterX - slotSize / 2, slotY, slotSize, 0)
            .setGhostStack(new ItemStack(TimeWarpItems.VOIDSCARLET_CHESTPLATE.get()))
            .setTooltipProvider(slot -> List.of(
                Component.translatable("gui.timewarp.rune_altar.slot_armor"),
                Component.translatable("gui.timewarp.rune_altar.slot_armor_desc")
            ));

        // Rune slot (right panel) - Any rune
        int runePanelX = startX + (panelWidth + panelGap) * 2;
        int runeCenterX = runePanelX + panelWidth / 2;
        runeSlot = new UISlot(runeCenterX - slotSize / 2, slotY, slotSize, 1)
            .setGhostStack(new ItemStack(TimeWarpItems.RUNE_STABILITY.get()))
            .setTooltipProvider(slot -> List.of(
                Component.translatable("gui.timewarp.rune_altar.slot_rune"),
                Component.translatable("gui.timewarp.rune_altar.slot_rune_desc")
            ));

        // Output slot (center panel) - Upgraded armor
        int outputCenterX = startX + panelWidth + panelGap + panelWidth / 2;
        outputSlot = new UISlot(outputCenterX - slotSize / 2, slotY, slotSize + 4, 2)
            .setState(UISlot.State.OUTPUT)
            .setAnimated(true)
            .setShowStackSize(false)
            .setTooltipProvider(slot -> List.of(
                Component.translatable("gui.timewarp.rune_altar.slot_output"),
                Component.translatable("gui.timewarp.rune_altar.slot_output_desc")
            ));
    }

    private void initStatusBar() {
        int centerPanelX = leftPanel.getX() + leftPanel.getWidth() + 10;
        int centerPanelY = leftPanel.getY();
        int barWidth = leftPanel.getWidth() - 16;
        int barHeight = 8;
        int barX = centerPanelX + 8;

        // Status bar - shows "Ready to Upgrade" or "Upgrade Complete" state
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
        updateSlotStates();

        boolean hasArmor = !menu.getSlot(0).getItem().isEmpty();
        boolean hasRune = !menu.getSlot(1).getItem().isEmpty();
        boolean hasOutput = !menu.getSlot(2).getItem().isEmpty();

        // Check if armor has Time Warp enchantment and is not at max level
        Enchantment timeWarp = com.timewarp.timewarp.enchantment.SpaceEnchantmentEvents.getTimeWarpEnchantment();
        boolean hasTimeWarp = false;
        boolean notMaxed = false;
        if (timeWarp != null && hasArmor) {
            ItemStack armorStack = menu.getSlot(0).getItem();
            int level = net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantments(armorStack).getOrDefault(timeWarp, 0);
            hasTimeWarp = level > 0;
            notMaxed = level < timeWarp.getMaxLevel();
        }

        boolean canUpgrade = hasArmor && hasRune && hasTimeWarp && notMaxed;

        if (canUpgrade) {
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
            statusBar.setLabel("Ready to Upgrade");
        } else if (hasOutput) {
            centerPanel.setGlow(0.5f, UIColors.GLOW_VIOLET);
            statusBar.setProgress(1.0f);
            statusBar.setLabel("Upgrade Complete");
        } else {
            centerPanel.setGlow(0f);
            progressGlowIntensity = 0f;
            progressGlowDirection = 1;
            statusBar.setProgress(0f);
            if (!hasArmor) {
                statusBar.setLabel("Awaiting Armor");
            } else if (!hasTimeWarp) {
                statusBar.setLabel("Armor needs Time Warp enchantment");
            } else if (!notMaxed) {
                statusBar.setLabel("Already at maximum level");
            } else if (!hasRune) {
                statusBar.setLabel("Awaiting Rune");
            } else {
                statusBar.setLabel("Awaiting Armor & Rune");
            }
        }
    }

    private void updateSlotStates() {
        // Update armor slot
        ItemStack armorStack = menu.getSlot(0).getItem();
        armorSlot.setStack(armorStack);
        if (!armorStack.isEmpty() && !(armorStack.getItem() instanceof net.minecraft.world.item.ArmorItem)) {
            armorSlot.setState(UISlot.State.INVALID);
        } else {
            armorSlot.setState(UISlot.State.EMPTY);
        }

        // Update rune slot
        ItemStack runeStack = menu.getSlot(1).getItem();
        runeSlot.setStack(runeStack);
        boolean validRune = runeStack.isEmpty() ||
            runeStack.is(TimeWarpItems.RUNE_STABILITY.get()) ||
            runeStack.is(TimeWarpItems.RUNE_FLOW.get()) ||
            runeStack.is(TimeWarpItems.RUNE_ECHO.get()) ||
            runeStack.is(TimeWarpItems.RUNE_CONVERGENCE.get());
        if (!runeStack.isEmpty() && !validRune) {
            runeSlot.setState(UISlot.State.INVALID);
        } else {
            runeSlot.setState(UISlot.State.EMPTY);
        }

        // Update output slot
        ItemStack outputStack = menu.getSlot(2).getItem();
        outputSlot.setStack(outputStack);
        boolean hasArmor = !menu.getSlot(0).getItem().isEmpty();
        boolean hasRune = !menu.getSlot(1).getItem().isEmpty();
        if (!outputStack.isEmpty()) {
            outputSlot.setState(UISlot.State.FILLED);
            outputSlot.setAnimated(true);
        } else {
            outputSlot.setState(UISlot.State.OUTPUT);
            outputSlot.setAnimated(hasArmor && hasRune);
        }
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        leftPanel.render(guiGraphics);
        centerPanel.render(guiGraphics);
        rightPanel.render(guiGraphics);
        bottomPanel.render(guiGraphics);

        renderPanelTitles(guiGraphics);
        armorSlot.render(guiGraphics, mouseX, mouseY, font);
        runeSlot.render(guiGraphics, mouseX, mouseY, font);
        outputSlot.render(guiGraphics, mouseX, mouseY, font);
        statusBar.render(guiGraphics, font);
        renderResultPreview(guiGraphics);
        renderRequirements(guiGraphics);
        renderEnchantmentInfo(guiGraphics);
    }

    private void renderPanelTitles(GuiGraphics guiGraphics) {
        String leftTitle = Component.translatable("gui.timewarp.rune_altar.panel.armor").getString();
        int leftTitleX = leftPanel.getX() + (leftPanel.getWidth() - font.width(leftTitle)) / 2;
        guiGraphics.drawString(font, leftTitle, leftTitleX, leftPanel.getY() - 14, UIColors.TEXT_LIGHT, false);

        String centerTitle = Component.translatable("gui.timewarp.rune_altar.panel.process").getString();
        int centerTitleX = centerPanel.getX() + (centerPanel.getWidth() - font.width(centerTitle)) / 2;
        guiGraphics.drawString(font, centerTitle, centerTitleX, centerPanel.getY() - 14, UIColors.ENERGY_ORANGE, false);

        String rightTitle = Component.translatable("gui.timewarp.rune_altar.panel.rune").getString();
        int rightTitleX = rightPanel.getX() + (rightPanel.getWidth() - font.width(rightTitle)) / 2;
        guiGraphics.drawString(font, rightTitle, rightTitleX, rightPanel.getY() - 14, UIColors.TEXT_LIGHT, false);
    }

    private void renderResultPreview(GuiGraphics guiGraphics) {
        ItemStack armorStack = menu.getSlot(0).getItem();
        ItemStack runeStack = menu.getSlot(1).getItem();

        if (!armorStack.isEmpty() && !runeStack.isEmpty()) {
            String previewText = Component.translatable("gui.timewarp.rune_altar.preview.upgrade").getString();
            int textX = centerPanel.getX() + (centerPanel.getWidth() - font.width(previewText)) / 2;
            int textY = centerPanel.getY() + centerPanel.getHeight() - 28;
            guiGraphics.drawString(font, previewText, textX, textY, UIColors.TEXT_LIGHT, false);
        } else {
            String waitingText = Component.translatable("gui.timewarp.rune_altar.waiting").getString();
            int textX = centerPanel.getX() + (centerPanel.getWidth() - font.width(waitingText)) / 2;
            int textY = centerPanel.getY() + centerPanel.getHeight() - 28;
            guiGraphics.drawString(font, waitingText, textX, textY, UIColors.TEXT_MEDIUM, false);
        }
    }

    private void renderEnchantmentInfo(GuiGraphics guiGraphics) {
        ItemStack armorStack = menu.getSlot(0).getItem();
        if (armorStack.isEmpty()) return;

        Enchantment timeWarp = com.timewarp.timewarp.enchantment.SpaceEnchantmentEvents.getTimeWarpEnchantment();
        if (timeWarp == null) return;

        int level = net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantments(armorStack).getOrDefault(timeWarp, 0);
        if (level <= 0) return;

        String levelText = Component.translatable("gui.timewarp.rune_altar.current_level", level).getString();
        int textX = centerPanel.getX() + (centerPanel.getWidth() - font.width(levelText)) / 2;
        int textY = centerPanel.getY() + centerPanel.getHeight() - 42;
        guiGraphics.drawString(font, levelText, textX, textY, UIColors.TEXT_MEDIUM, false);
    }

    private void renderRequirements(GuiGraphics guiGraphics) {
        int x = bottomPanel.getX() + 12;
        int y = bottomPanel.getY() + 10;
        int lineHeight = 14;

        String reqTitle = Component.translatable("gui.timewarp.rune_altar.requirements").getString();
        guiGraphics.drawString(font, reqTitle, x, y, UIColors.TEXT_WHITE, false);
        y += lineHeight + 2;

        ItemStack armorStack = menu.getSlot(0).getItem();
        ItemStack runeStack = menu.getSlot(1).getItem();

        Enchantment timeWarp = com.timewarp.timewarp.enchantment.SpaceEnchantmentEvents.getTimeWarpEnchantment();
        boolean hasArmor = !armorStack.isEmpty() && armorStack.getItem() instanceof net.minecraft.world.item.ArmorItem;
        boolean hasTimeWarp = timeWarp != null && hasArmor &&
            net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantments(armorStack).getOrDefault(timeWarp, 0) > 0;
        boolean notMaxed = timeWarp != null && hasTimeWarp &&
            net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantments(armorStack).getOrDefault(timeWarp, 0) < timeWarp.getMaxLevel();
        boolean hasRune = !runeStack.isEmpty() &&
            (runeStack.is(TimeWarpItems.RUNE_STABILITY.get()) ||
             runeStack.is(TimeWarpItems.RUNE_FLOW.get()) ||
             runeStack.is(TimeWarpItems.RUNE_ECHO.get()) ||
             runeStack.is(TimeWarpItems.RUNE_CONVERGENCE.get()));

        renderRequirementLine(guiGraphics, x, y, "gui.timewarp.rune_altar.req.armor", hasArmor);
        y += lineHeight;
        renderRequirementLine(guiGraphics, x, y, "gui.timewarp.rune_altar.req.timewarp", hasTimeWarp);
        y += lineHeight;
        renderRequirementLine(guiGraphics, x, y, "gui.timewarp.rune_altar.req.not_maxed", notMaxed);
        y += lineHeight;
        renderRequirementLine(guiGraphics, x, y, "gui.timewarp.rune_altar.req.rune", hasRune);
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
        String title = this.title.getString();
        int titleX = (imageWidth - font.width(title)) / 2;
        guiGraphics.drawString(font, title, titleX, 6, UIColors.TEXT_WHITE, false);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        renderCustomTooltips(guiGraphics, mouseX, mouseY);
    }

    private void renderCustomTooltips(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        if (hoveredSlot != null) {
            int slotIndex = hoveredSlot.index;
            if (slotIndex <= 1 && !hoveredSlot.hasItem()) {
                String[] slotKeys = {
                    "gui.timewarp.rune_altar.slot_armor",
                    "gui.timewarp.rune_altar.slot_rune"
                };
                if (slotIndex < slotKeys.length) {
                    guiGraphics.renderTooltip(font, Component.translatable(slotKeys[slotIndex]), mouseX, mouseY);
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