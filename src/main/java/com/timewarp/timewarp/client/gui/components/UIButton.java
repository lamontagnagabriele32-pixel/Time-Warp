package com.timewarp.timewarp.client.gui.components;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Professional button component with custom rendering, multiple states,
 * icon support, and tooltip integration.
 */
public class UIButton extends AbstractButton {

    public enum Style {
        PRIMARY,      // Temporal cyan
        SECONDARY,    // Violet
        DANGER,       // Red
        GHOST,        // Transparent with border
        RUNIC,        // Ancient runic style
        ENERGY        // Energy channel style
    }

    public enum Size {
        SMALL(20, 10),
        MEDIUM(24, 12),
        LARGE(28, 14),
        ICON_ONLY(24, 24);

        public final int height;
        public final int paddingY;

        Size(int height, int paddingY) {
            this.height = height;
            this.paddingY = paddingY;
        }
    }

    private Style style;
    private final Size size;
    private final ResourceLocation icon;
    private final int iconU, iconV;
    private final int iconSize;
    private boolean showIcon = true;
    private boolean toggleState = false;
    private boolean drawBackground = true;
    private boolean drawBorder = true;
    private Runnable onClick;
    private TooltipData tooltip;
    private long pressTime = 0;
    private float hoverProgress = 0f;
    private float pressProgress = 0f;

    public UIButton(int x, int y, int width, Component message, Style style, Runnable onClick) {
        this(x, y, width, Size.MEDIUM.height, message, style, onClick);
    }

    public UIButton(int x, int y, int width, int height, Component message, Style style, Runnable onClick) {
        super(x, y, width, height, message);
        this.style = style;
        this.size = Size.MEDIUM;
        this.icon = null;
        this.iconU = 0;
        this.iconV = 0;
        this.iconSize = 16;
        this.onClick = onClick;
    }

    public UIButton(int x, int y, int width, int height, Component message, Style style,
                    ResourceLocation icon, int iconU, int iconV, int iconSize, Runnable onClick) {
        super(x, y, width, height, message);
        this.style = style;
        this.size = Size.MEDIUM;
        this.icon = icon;
        this.iconU = iconU;
        this.iconV = iconV;
        this.iconSize = iconSize;
        this.onClick = onClick;
    }

    @Override
    public void onPress() {
        if (onClick != null && active) {
            pressTime = System.currentTimeMillis();
            pressProgress = 1.0f;
            onClick.run();
            playDownSound(Minecraft.getInstance().getSoundManager());
        }
    }

    @Override
    public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        updateAnimation(partialTick);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        int bgColor = getBackgroundColor();
        int borderColor = getBorderColor();
        int textColor = getTextColor();

        // Background
        if (drawBackground) {
            guiGraphics.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), bgColor);
        }

        // Border
        if (drawBorder) {
            renderBorder(guiGraphics, borderColor);
        }

        // Icon
        if (showIcon && icon != null) {
            renderIcon(guiGraphics, textColor);
        }

        // Text
        if (getMessage() != null) {
            renderText(guiGraphics, textColor);
        }

        // Toggle indicator
        if (toggleState) {
            renderToggleIndicator(guiGraphics);
        }

        // Focus/hover highlight
        if (isHoveredOrFocused()) {
            renderFocusHighlight(guiGraphics);
        }

        RenderSystem.disableBlend();

        // Render tooltip if hovered
        if (tooltip != null && isHovered()) {
            tooltip.render(guiGraphics, Minecraft.getInstance().font, mouseX, mouseY);
        }
    }

    private void updateAnimation(float partialTick) {
        float targetHover = isHovered() && active ? 1.0f : 0.0f;
        hoverProgress = Mth.lerp(partialTick * 0.15f, hoverProgress, targetHover);

        if (pressProgress > 0) {
            long elapsed = System.currentTimeMillis() - pressTime;
            pressProgress = Mth.clamp(1.0f - elapsed / 150.0f, 0.0f, 1.0f);
        }
    }

    private int getBackgroundColor() {
        int baseColor;
        int hoverColor;
        int pressColor;
        int disabledColor = UIColors.BTN_DISABLED;

        if (!active) return disabledColor;

        switch (style) {
            case PRIMARY -> {
                baseColor = UIColors.BTN_NORMAL;
                hoverColor = UIColors.BTN_HOVER;
                pressColor = UIColors.BTN_PRESSED;
            }
            case SECONDARY -> {
                baseColor = UIColors.VIOLET_DIM & 0xFF3A3A5A;
                hoverColor = UIColors.VIOLET_ACCENT & 0xFF4A3A6A;
                pressColor = UIColors.VIOLET_DIM & 0xFF2A2A4A;
            }
            case DANGER -> {
                baseColor = 0xFF3A1A1A;
                hoverColor = 0xFF4A1A1A;
                pressColor = 0xFF2A1A1A;
            }
            case GHOST -> {
                baseColor = 0x00000000;
                hoverColor = 0x20FFFFFF;
                pressColor = 0x40FFFFFF;
            }
            case RUNIC -> {
                baseColor = UIColors.PANEL_BG_MEDIUM;
                hoverColor = UIColors.PANEL_BG_LIGHT;
                pressColor = UIColors.PANEL_BG_DARK;
            }
            case ENERGY -> {
                baseColor = UIColors.PANEL_BG_DARK;
                hoverColor = (UIColors.TEMPORAL_CYAN & 0x00FFFFFF) | 0x30000000;
                pressColor = (UIColors.TEMPORAL_CYAN & 0x00FFFFFF) | 0x50000000;
            }
            default -> {
                baseColor = UIColors.BTN_NORMAL;
                hoverColor = UIColors.BTN_HOVER;
                pressColor = UIColors.BTN_PRESSED;
            }
        }

        // Interpolate between states
        if (pressProgress > 0) {
            return lerpColor(hoverColor, pressColor, pressProgress);
        }
        return lerpColor(baseColor, hoverColor, hoverProgress);
    }

    private int getBorderColor() {
        if (!active) return UIColors.TEXT_DISABLED;

        switch (style) {
            case PRIMARY -> {
                return lerpColor(UIColors.BTN_BORDER, UIColors.BTN_BORDER_HOVER, hoverProgress);
            }
            case SECONDARY -> {
                return lerpColor(UIColors.VIOLET_DIM, UIColors.VIOLET_ACCENT, hoverProgress);
            }
            case DANGER -> {
                return lerpColor(0xFF552222, UIColors.ERROR_RED, hoverProgress);
            }
            case GHOST -> {
                return lerpColor(UIColors.BTN_BORDER, UIColors.BTN_BORDER_HOVER, hoverProgress);
            }
            case RUNIC -> {
                return UIColors.PANEL_BORDER;
            }
            case ENERGY -> {
                return lerpColor(UIColors.TEMPORAL_CYAN_DIM, UIColors.TEMPORAL_CYAN_BRIGHT, hoverProgress);
            }
            default -> {
                return UIColors.BTN_BORDER;
            }
        }
    }

    private int getTextColor() {
        if (!active) return UIColors.BTN_TEXT_DISABLED;

        return switch (style) {
            case DANGER -> UIColors.ERROR_RED;
            case GHOST -> lerpColor(UIColors.TEXT_MEDIUM, UIColors.TEXT_WHITE, hoverProgress);
            case ENERGY -> lerpColor(UIColors.ICE_BLUE, UIColors.TEMPORAL_CYAN_BRIGHT, hoverProgress);
            default -> UIColors.BTN_TEXT;
        };
    }

    private void renderBorder(GuiGraphics guiGraphics, int color) {
        int x = getX();
        int y = getY();
        int w = getWidth();
        int h = getHeight();
        int bw = 1;

        guiGraphics.fill(x, y, x + w, y + bw, color);
        guiGraphics.fill(x, y + h - bw, x + w, y + h, color);
        guiGraphics.fill(x, y, x + bw, y + h, color);
        guiGraphics.fill(x + w - bw, y, x + w, y + h, color);

        // Runic style corner marks
        if (style == Style.RUNIC) {
            int cs = 3;
            guiGraphics.fill(x, y, x + cs, y + 1, color);
            guiGraphics.fill(x, y, x + 1, y + cs, color);
            guiGraphics.fill(x + w - cs, y, x + w, y + 1, color);
            guiGraphics.fill(x + w - 1, y, x + w, y + cs, color);
            guiGraphics.fill(x, y + h - cs, x + cs, y + h, color);
            guiGraphics.fill(x, y + h - 1, x + 1, y + h, color);
            guiGraphics.fill(x + w - cs, y + h - cs, x + w, y + h, color);
            guiGraphics.fill(x + w - 1, y + h - 1, x + w, y + h, color);
        }
    }

    private void renderIcon(GuiGraphics guiGraphics, int color) {
        if (icon == null) return;

        int iconX = getX() + (getWidth() - iconSize) / 2;
        int iconY = getY() + (getHeight() - iconSize) / 2;

        // Adjust for text
        if (getMessage() != null && getMessage().getString().length() > 0) {
            iconX = getX() + 8;
            iconY = getY() + (getHeight() - iconSize) / 2;
        }

        guiGraphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
        guiGraphics.blit(icon, iconX, iconY, iconU, iconV, iconSize, iconSize, 256, 256);
    }

    private void renderText(GuiGraphics guiGraphics, int color) {
        Font font = Minecraft.getInstance().font;
        int textX = getX() + (getWidth() - font.width(getMessage())) / 2;
        int textY = getY() + (getHeight() - 8) / 2;

        // Adjust for icon
        if (showIcon && icon != null && getMessage().getString().length() > 0) {
            textX = getX() + 8 + iconSize + 4;
        }

        // Press offset
        if (pressProgress > 0) {
            textY += 1;
        }

        guiGraphics.drawString(font, getMessage(), textX, textY, color, false);
    }

    private void renderToggleIndicator(GuiGraphics guiGraphics) {
        int x = getX() + getWidth() - 10;
        int y = getY() + (getHeight() - 6) / 2;
        guiGraphics.fill(x, y, x + 6, y + 6, UIColors.SUCCESS_GREEN);
    }

    private void renderFocusHighlight(GuiGraphics guiGraphics) {
        int x = getX();
        int y = getY();
        int w = getWidth();
        int h = getHeight();
        int highlightColor = (UIColors.TEMPORAL_CYAN & 0x00FFFFFF) | 0x30000000;

        guiGraphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, highlightColor);
    }

    private int lerpColor(int color1, int color2, float t) {
        int r = (int)Mth.lerp(t, (color1 >> 16) & 0xFF, (color2 >> 16) & 0xFF);
        int g = (int)Mth.lerp(t, (color1 >> 8) & 0xFF, (color2 >> 8) & 0xFF);
        int b = (int)Mth.lerp(t, color1 & 0xFF, color2 & 0xFF);
        int a = (int)Mth.lerp(t, (color1 >> 24) & 0xFF, (color2 >> 24) & 0xFF);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    // Configuration methods
    public UIButton setStyle(Style style) {
        this.style = style;
        return this;
    }

    public Style getStyle() {
        return this.style;
    }

    public UIButton setToggleState(boolean state) {
        this.toggleState = state;
        return this;
    }

    public boolean getToggleState() {
        return toggleState;
    }

    public UIButton setShowIcon(boolean show) {
        this.showIcon = show;
        return this;
    }

    public UIButton setDrawBackground(boolean draw) {
        this.drawBackground = draw;
        return this;
    }

    public UIButton setDrawBorder(boolean draw) {
        this.drawBorder = draw;
        return this;
    }

    public UIButton setTooltip(String title, String... lines) {
        this.tooltip = new TooltipData(title, lines);
        return this;
    }

    public UIButton setTooltip(Component title, Component... lines) {
        this.tooltip = new TooltipData(title, lines);
        return this;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
        defaultButtonNarrationText(narrationElementOutput);
    }

    // Tooltip data class
    public static class TooltipData {
        private final Component title;
        private final Component[] lines;

        public TooltipData(String title, String... lines) {
            this.title = Component.literal(title);
            this.lines = new Component[lines.length];
            for (int i = 0; i < lines.length; i++) {
                this.lines[i] = Component.literal(lines[i]);
            }
        }

        public TooltipData(Component title, Component... lines) {
            this.title = title;
            this.lines = lines;
        }

        public void render(GuiGraphics guiGraphics, Font font, int mouseX, int mouseY) {
            int maxWidth = 0;
            int titleWidth = font.width(title);
            maxWidth = Math.max(maxWidth, titleWidth);

            for (Component line : lines) {
                maxWidth = Math.max(maxWidth, font.width(line));
            }

            int padding = 8;
            int width = maxWidth + padding * 2;
            int height = 12 + lines.length * 10 + padding * 2;

            int x = mouseX + 16;
            int y = mouseY - height - 8;

            // Clamp to screen
            int screenWidth = guiGraphics.guiWidth();
            int screenHeight = guiGraphics.guiHeight();
            if (x + width > screenWidth) x = screenWidth - width - 4;
            if (y < 4) y = mouseY + 16;

            // Background
            guiGraphics.fill(x, y, x + width, y + height, UIColors.TOOLTIP_BG);
            guiGraphics.fill(x, y, x + width, y + 1, UIColors.TOOLTIP_BORDER);
            guiGraphics.fill(x, y + height - 1, x + width, y + height, UIColors.TOOLTIP_BORDER);
            guiGraphics.fill(x, y, x + 1, y + height, UIColors.TOOLTIP_BORDER);
            guiGraphics.fill(x + width - 1, y, x + width, y + height, UIColors.TOOLTIP_BORDER);

            // Title
            guiGraphics.drawString(font, title, x + padding, y + padding, UIColors.TOOLTIP_TEXT, false);

            // Lines
            int lineY = y + padding + 12;
            for (Component line : lines) {
                guiGraphics.drawString(font, line, x + padding, lineY, UIColors.TOOLTIP_TEXT_SECONDARY, false);
                lineY += 10;
            }
        }
    }
}