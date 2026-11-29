package com.timewarp.timewarp.client.gui.components;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.Slot;

/**
 * Custom slot rendering component with validation states, ghost icons, and animations.
 */
public class UISlot {

    public enum State {
        EMPTY,
        HOVERED,
        FILLED,
        INVALID,      // Item doesn't match filter
        DISABLED,     // Slot not available
        PROCESSING,   // Currently processing
        OUTPUT        // Output-only slot
    }

    private final int x, y;
    private final int size;
    private final int slotIndex;
    private State state = State.EMPTY;
    private ItemStack stack = ItemStack.EMPTY;
    private ItemStack ghostStack = ItemStack.EMPTY;
    private String ghostLabel = "";
    private int borderColor = UIColors.SLOT_BORDER;
    private int bgColor = UIColors.SLOT_BG;
    private boolean showStackSize = true;
    private boolean animated = false;
    private float animationProgress = 0f;
    private long animationStartTime = 0;
    private Runnable onClick;
    private TooltipProvider tooltipProvider;

    public UISlot(int x, int y, int slotIndex) {
        this(x, y, 18, slotIndex);
    }

    public UISlot(int x, int y, int size, int slotIndex) {
        this.x = x;
        this.y = y;
        this.size = size;
        this.slotIndex = slotIndex;
    }

    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, Font font) {
        // Determine visual state
        State visualState = getVisualState(mouseX, mouseY);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        // Background
        renderBackground(guiGraphics, visualState);

        // Border
        renderBorder(guiGraphics, visualState);

        // Ghost icon (when empty)
        if (stack.isEmpty() && !ghostStack.isEmpty()) {
            renderGhostIcon(guiGraphics, visualState);
        }

        // Actual item stack
        if (!stack.isEmpty()) {
            renderItemStack(guiGraphics, visualState, font);
        }

        // State overlay (processing, invalid, etc.)
        renderStateOverlay(guiGraphics, visualState);

        RenderSystem.disableBlend();
    }

    private State getVisualState(int mouseX, int mouseY) {
        if (state == State.DISABLED) return State.DISABLED;
        if (state == State.OUTPUT) return State.OUTPUT;
        if (state == State.INVALID) return State.INVALID;
        if (state == State.PROCESSING) return State.PROCESSING;

        boolean hovered = mouseX >= x && mouseX < x + size && mouseY >= y && mouseY < y + size;
        if (hovered && stack.isEmpty()) return State.HOVERED;
        if (!stack.isEmpty()) return State.FILLED;
        return State.EMPTY;
    }

    private void renderBackground(GuiGraphics guiGraphics, State visualState) {
        int bg = switch (visualState) {
            case HOVERED -> UIColors.SLOT_HOVER;
            case INVALID -> UIColors.SLOT_INVALID;
            case DISABLED -> UIColors.SLOT_BG;
            case PROCESSING -> (UIColors.TEMPORAL_CYAN & 0x00FFFFFF) | 0x20000000;
            case OUTPUT -> UIColors.PANEL_BG_LIGHT;
            default -> bgColor;
        };

        guiGraphics.fill(x, y, x + size, y + size, bg);
    }

    private void renderBorder(GuiGraphics guiGraphics, State visualState) {
        int border = switch (visualState) {
            case HOVERED -> UIColors.TEMPORAL_CYAN;
            case FILLED -> UIColors.SLOT_BORDER;
            case INVALID -> UIColors.ERROR_RED;
            case DISABLED -> UIColors.TEXT_DISABLED;
            case PROCESSING -> UIColors.TEMPORAL_CYAN_BRIGHT;
            case OUTPUT -> UIColors.VIOLET_ACCENT;
            default -> borderColor;
        };

        // Animated border for processing
        if (visualState == State.PROCESSING && animated) {
            long elapsed = System.currentTimeMillis() - animationStartTime;
            float pulse = (float)(Math.sin(elapsed / 150.0) * 0.5 + 0.5);
            int r = (int)Mth.lerp(pulse, (UIColors.TEMPORAL_CYAN_DIM >> 16) & 0xFF, (UIColors.TEMPORAL_CYAN_BRIGHT >> 16) & 0xFF);
            int g = (int)Mth.lerp(pulse, (UIColors.TEMPORAL_CYAN_DIM >> 8) & 0xFF, (UIColors.TEMPORAL_CYAN_BRIGHT >> 8) & 0xFF);
            int b = (int)Mth.lerp(pulse, UIColors.TEMPORAL_CYAN_DIM & 0xFF, UIColors.TEMPORAL_CYAN_BRIGHT & 0xFF);
            border = 0xFF000000 | (r << 16) | (g << 8) | b;
        }

        // Double border for hover
        if (visualState == State.HOVERED) {
            guiGraphics.fill(x - 1, y - 1, x + size + 1, y, border);
            guiGraphics.fill(x - 1, y + size, x + size + 1, y + size + 1, border);
            guiGraphics.fill(x - 1, y - 1, x, y + size + 1, border);
            guiGraphics.fill(x + size, y - 1, x + size + 1, y + size + 1, border);
        } else {
            guiGraphics.fill(x, y, x + size, y + 1, border);
            guiGraphics.fill(x, y + size - 1, x + size, y + size, border);
            guiGraphics.fill(x, y, x + 1, y + size, border);
            guiGraphics.fill(x + size - 1, y, x + size, y + size, border);
        }

        // Runic corner marks for special slots
        if (visualState == State.OUTPUT || visualState == State.PROCESSING) {
            int cs = 3;
            guiGraphics.fill(x, y, x + cs, y + 1, border);
            guiGraphics.fill(x, y, x + 1, y + cs, border);
            guiGraphics.fill(x + size - cs, y, x + size, y + 1, border);
            guiGraphics.fill(x + size - 1, y, x + size, y + cs, border);
            guiGraphics.fill(x, y + size - cs, x + cs, y + size, border);
            guiGraphics.fill(x, y + size - 1, x + 1, y + size, border);
            guiGraphics.fill(x + size - cs, y + size - cs, x + size, y + size, border);
            guiGraphics.fill(x + size - 1, y + size - 1, x + size, y + size, border);
        }
    }

    private void renderGhostIcon(GuiGraphics guiGraphics, State visualState) {
        if (ghostStack.isEmpty()) return;

        float alpha = switch (visualState) {
            case HOVERED -> 0.6f;
            case DISABLED -> 0.2f;
            default -> 0.35f;
        };

        // Use renderItem with transparency for ghost rendering
        int ghostX = x + (size - 16) / 2;
        int ghostY = y + (size - 16) / 2;

        guiGraphics.setColor(1.0f, 1.0f, 1.0f, alpha);
        guiGraphics.renderItem(ghostStack, ghostX, ghostY);
        guiGraphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
    }

    private void renderItemStack(GuiGraphics guiGraphics, State visualState, Font font) {
        // Render the actual item
        guiGraphics.renderItem(stack, x + 1, y + 1);

        // Render stack size
        if (showStackSize && stack.getCount() > 1) {
            guiGraphics.renderItemDecorations(font, stack, x + 1, y + 1, String.valueOf(stack.getCount()));
        }

        // Highlight invalid items
        if (visualState == State.INVALID) {
            guiGraphics.fill(x, y, x + size, y + size, (UIColors.ERROR_RED & 0x00FFFFFF) | 0x60000000);
        }
    }

    private void renderStateOverlay(GuiGraphics guiGraphics, State visualState) {
        if (visualState == State.PROCESSING) {
            // Spinning indicator
            long elapsed = System.currentTimeMillis() - animationStartTime;
            float angle = (elapsed % 1000) / 1000.0f * 360;

            int centerX = x + size / 2;
            int centerY = y + size / 2;
            int radius = size / 2 - 2;

            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();

            // Draw rotating arc
            for (int i = 0; i < 4; i++) {
                float a = angle + i * 90;
                float rad = (float)Math.toRadians(a);
                int x1 = centerX + (int)(Math.cos(rad) * (radius - 2));
                int y1 = centerY + (int)(Math.sin(rad) * (radius - 2));
                int x2 = centerX + (int)(Math.cos(rad) * radius);
                int y2 = centerY + (int)(Math.sin(rad) * radius);

                float alpha = 1.0f - i * 0.2f;
                int color = (UIColors.TEMPORAL_CYAN & 0x00FFFFFF) | ((int)(alpha * 255) << 24);
                guiGraphics.fill(Math.min(x1, x2), Math.min(y1, y2), Math.max(x1, x2) + 1, Math.max(y1, y2) + 1, color);
            }

            RenderSystem.disableBlend();
        }
    }

    // Setters
    public UISlot setStack(ItemStack stack) {
        this.stack = stack;
        return this;
    }

    public UISlot setGhostStack(ItemStack ghostStack) {
        this.ghostStack = ghostStack;
        return this;
    }

    public UISlot setGhostLabel(String label) {
        this.ghostLabel = label;
        return this;
    }

    public UISlot setState(State state) {
        this.state = state;
        return this;
    }

    public UISlot setAnimated(boolean animated) {
        this.animated = animated;
        if (animated && animationStartTime == 0) {
            animationStartTime = System.currentTimeMillis();
        }
        return this;
    }

    public UISlot setBorderColor(int color) {
        this.borderColor = color;
        return this;
    }

    public UISlot setBgColor(int color) {
        this.bgColor = color;
        return this;
    }

    public UISlot setShowStackSize(boolean show) {
        this.showStackSize = show;
        return this;
    }

    public UISlot setOnClick(Runnable onClick) {
        this.onClick = onClick;
        return this;
    }

    public UISlot setTooltipProvider(TooltipProvider provider) {
        this.tooltipProvider = provider;
        return this;
    }

    public ItemStack getStack() {
        return stack;
    }

    public State getState() {
        return state;
    }

    public int getX() { return x; }
    public int getY() { return y; }
    public int getSize() { return size; }
    public int getSlotIndex() { return slotIndex; }

    public boolean isMouseOver(int mouseX, int mouseY) {
        return mouseX >= x && mouseX < x + size && mouseY >= y && mouseY < y + size;
    }

    public void onClick(int mouseX, int mouseY) {
        if (onClick != null && isMouseOver(mouseX, mouseY) && state != State.DISABLED) {
            onClick.run();
        }
    }

    public interface TooltipProvider {
        java.util.List<net.minecraft.network.chat.Component> getTooltip(UISlot slot);
    }
}