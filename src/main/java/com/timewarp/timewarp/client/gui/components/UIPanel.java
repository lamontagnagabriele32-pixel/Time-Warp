package com.timewarp.timewarp.client.gui.components;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Reusable panel rendering system with customizable borders, corners, and backgrounds.
 * Supports 9-slice scaling for panels of any size.
 */
public class UIPanel {

    public enum CornerStyle {
        SQUARE,
        ROUNDED_SMALL,
        ROUNDED_MEDIUM,
        ROUNDED_LARGE,
        RUNIC,       // Ancient runic corners
        TEMPORAL     // Temporal energy corners
    }

    public enum BorderStyle {
        NONE,
        SINGLE,
        DOUBLE,
        GLOWING,
        RUNIC,
        ENERGY_CHANNEL
    }

    private final int x, y, width, height;
    private final int bgColor;
    private final int borderColor;
    private final CornerStyle cornerStyle;
    private final BorderStyle borderStyle;
    private final int borderWidth;
    private final int cornerRadius;
    private final boolean drawBackground;
    private final boolean drawBorder;
    private float glowIntensity = 0.0f;
    private int glowColor = UIColors.GLOW_CYAN;

    public UIPanel(int x, int y, int width, int height) {
        this(x, y, width, height, UIColors.PANEL_BG_MEDIUM, UIColors.PANEL_BORDER);
    }

    public UIPanel(int x, int y, int width, int height, int bgColor, int borderColor) {
        this(x, y, width, height, bgColor, borderColor, CornerStyle.ROUNDED_SMALL, BorderStyle.SINGLE, 1, 4);
    }

    public UIPanel(int x, int y, int width, int height, int bgColor, int borderColor,
                   CornerStyle cornerStyle, BorderStyle borderStyle, int borderWidth, int cornerRadius) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.bgColor = bgColor;
        this.borderColor = borderColor;
        this.cornerStyle = cornerStyle;
        this.borderStyle = borderStyle;
        this.borderWidth = borderWidth;
        this.cornerRadius = cornerRadius;
        this.drawBackground = bgColor != 0;
        this.drawBorder = borderColor != 0 && borderStyle != BorderStyle.NONE;
    }

    public void render(GuiGraphics guiGraphics) {
        if (drawBackground) {
            renderBackground(guiGraphics);
        }
        if (drawBorder) {
            renderBorder(guiGraphics);
        }
        if (glowIntensity > 0) {
            renderGlow(guiGraphics);
        }
    }

    private void renderBackground(GuiGraphics guiGraphics) {
        int r = (bgColor >> 16) & 0xFF;
        int g = (bgColor >> 8) & 0xFF;
        int b = bgColor & 0xFF;
        int a = (bgColor >> 24) & 0xFF;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        switch (cornerStyle) {
            case SQUARE -> guiGraphics.fill(x, y, x + width, y + height, bgColor);
            case ROUNDED_SMALL, ROUNDED_MEDIUM, ROUNDED_LARGE ->
                renderRoundedRect(guiGraphics, x, y, width, height, cornerRadius, bgColor);
            case RUNIC -> renderRunicPanel(guiGraphics, false);
            case TEMPORAL -> renderTemporalPanel(guiGraphics, false);
        }

        RenderSystem.disableBlend();
    }

    private void renderBorder(GuiGraphics guiGraphics) {
        int r = (borderColor >> 16) & 0xFF;
        int g = (borderColor >> 8) & 0xFF;
        int b = borderColor & 0xFF;
        int a = (borderColor >> 24) & 0xFF;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        switch (borderStyle) {
            case SINGLE -> renderSingleBorder(guiGraphics);
            case DOUBLE -> renderDoubleBorder(guiGraphics);
            case GLOWING -> renderGlowingBorder(guiGraphics);
            case RUNIC -> renderRunicPanel(guiGraphics, true);
            case ENERGY_CHANNEL -> renderEnergyChannelBorder(guiGraphics);
        }

        RenderSystem.disableBlend();
    }

    private void renderSingleBorder(GuiGraphics guiGraphics) {
        int bw = borderWidth;
        int x2 = x + width;
        int y2 = y + height;

        // Top
        guiGraphics.fill(x, y, x2, y + bw, borderColor);
        // Bottom
        guiGraphics.fill(x, y2 - bw, x2, y2, borderColor);
        // Left
        guiGraphics.fill(x, y, x + bw, y2, borderColor);
        // Right
        guiGraphics.fill(x2 - bw, y, x2, y2, borderColor);
    }

    private void renderDoubleBorder(GuiGraphics guiGraphics) {
        int bw = borderWidth;
        int x2 = x + width;
        int y2 = y + height;
        int innerColor = UIColors.PANEL_BORDER_LIGHT;

        // Outer border
        renderSingleBorder(guiGraphics);

        // Inner border (inset by 1)
        guiGraphics.fill(x + bw, y + bw, x2 - bw, y + bw + 1, innerColor);
        guiGraphics.fill(x + bw, y2 - bw - 1, x2 - bw, y2 - bw, innerColor);
        guiGraphics.fill(x + bw, y + bw, x + bw + 1, y2 - bw, innerColor);
        guiGraphics.fill(x2 - bw - 1, y + bw, x2 - bw, y2 - bw, innerColor);
    }

    private void renderGlowingBorder(GuiGraphics guiGraphics) {
        int bw = borderWidth;
        int x2 = x + width;
        int y2 = y + height;

        // Outer glow
        int glowCol = (glowColor & 0x00FFFFFF) | ((int)(0x40 * glowIntensity) << 24);
        guiGraphics.fill(x - 2, y - 2, x2 + 2, y + bw, glowCol);
        guiGraphics.fill(x - 2, y2 - bw, x2 + 2, y2 + 2, glowCol);
        guiGraphics.fill(x - 2, y - 2, x + bw, y2 + 2, glowCol);
        guiGraphics.fill(x2 - bw, y - 2, x2 + 2, y2 + 2, glowCol);

        // Main border
        renderSingleBorder(guiGraphics);
    }

    private void renderRunicPanel(GuiGraphics guiGraphics, boolean borderOnly) {
        int x2 = x + width;
        int y2 = y + height;
        int r = cornerRadius;

        if (!borderOnly) {
            // Main background with slightly rounded corners
            guiGraphics.fill(x + r, y, x2 - r, y2, bgColor);
            guiGraphics.fill(x, y + r, x + r, y2 - r, bgColor);
            guiGraphics.fill(x2 - r, y + r, x2, y2 - r, bgColor);

            // Corner quadrants (simplified runic corners)
            fillCornerQuadrant(guiGraphics, x, y, r, bgColor); // TL
            fillCornerQuadrant(guiGraphics, x2 - r, y, r, bgColor); // TR
            fillCornerQuadrant(guiGraphics, x, y2 - r, r, bgColor); // BL
            fillCornerQuadrant(guiGraphics, x2 - r, y2 - r, r, bgColor); // BR
        }

        if (borderOnly) {
            int bw = borderWidth;
            // Runic border - slightly thicker at corners
            guiGraphics.fill(x + r, y, x2 - r, y + bw, borderColor);
            guiGraphics.fill(x + r, y2 - bw, x2 - r, y2, borderColor);
            guiGraphics.fill(x, y + r, x + bw, y2 - r, borderColor);
            guiGraphics.fill(x2 - bw, y + r, x2, y2 - r, borderColor);

            // Corner accents
            drawRunicCorner(guiGraphics, x, y, r, borderColor); // TL
            drawRunicCorner(guiGraphics, x2 - r, y, r, borderColor); // TR
            drawRunicCorner(guiGraphics, x, y2 - r, r, borderColor); // BL
            drawRunicCorner(guiGraphics, x2 - r, y2 - r, r, borderColor); // BR
        }
    }

    private void renderTemporalPanel(GuiGraphics guiGraphics, boolean borderOnly) {
        int x2 = x + width;
        int y2 = y + height;
        int r = cornerRadius;

        if (!borderOnly) {
            // Temporal energy core background - darker center
            guiGraphics.fill(x, y, x2, y2, bgColor);

            // Energy channel lines (subtle)
            int lineColor = (UIColors.TEMPORAL_CYAN & 0x00FFFFFF) | 0x10000000;
            for (int i = 0; i < 3; i++) {
                int lx = x + r + (width - 2 * r) * i / 2;
                guiGraphics.fill(lx, y + r, lx + 1, y2 - r, lineColor);
            }
        }
    }

    private void renderEnergyChannelBorder(GuiGraphics guiGraphics) {
        int bw = borderWidth;
        int x2 = x + width;
        int y2 = y + height;

        // Animated energy channel effect
        long time = System.currentTimeMillis() / 50;
        int phase = (int)(time % 8);

        // Base border
        guiGraphics.fill(x, y, x2, y + bw, borderColor);
        guiGraphics.fill(x, y2 - bw, x2, y2, borderColor);
        guiGraphics.fill(x, y, x + bw, y2, borderColor);
        guiGraphics.fill(x2 - bw, y, x2, y2, borderColor);

        // Energy pulses along edges
        int pulseColor = UIColors.TEMPORAL_CYAN_BRIGHT;
        int pulseWidth = 8;
        int spacing = 24;

        // Top edge pulses
        for (int i = -2; i * spacing < width; i++) {
            int px = x + ((i * spacing + phase * 3) % (width + spacing));
            if (px > x && px + pulseWidth < x2) {
                guiGraphics.fill(px, y, px + pulseWidth, y + bw, pulseColor);
            }
        }
    }

    private void renderRoundedRect(GuiGraphics guiGraphics, int x, int y, int w, int h, int r, int color) {
        int x2 = x + w;
        int y2 = y + h;
        r = Math.min(r, Math.min(w, h) / 2);

        // Center rect
        guiGraphics.fill(x + r, y, x2 - r, y2, color);
        // Side rects
        guiGraphics.fill(x, y + r, x + r, y2 - r, color);
        guiGraphics.fill(x2 - r, y + r, x2, y2 - r, color);
        // Corner quadrants
        fillCornerQuadrant(guiGraphics, x, y, r, color);
        fillCornerQuadrant(guiGraphics, x2 - r, y, r, color);
        fillCornerQuadrant(guiGraphics, x, y2 - r, r, color);
        fillCornerQuadrant(guiGraphics, x2 - r, y2 - r, r, color);
    }

    private void fillCornerQuadrant(GuiGraphics guiGraphics, int cx, int cy, int r, int color) {
        for (int dx = 0; dx < r; dx++) {
            int dyMax = (int)Math.sqrt(r * r - dx * dx);
            guiGraphics.fill(cx + dx, cy + r - dyMax, cx + dx + 1, cy + r, color);
        }
    }

    private void drawRunicCorner(GuiGraphics guiGraphics, int cx, int cy, int r, int color) {
        // Draw small runic corner marks
        int markSize = 3;
        guiGraphics.fill(cx, cy, cx + markSize, cy + 1, color);
        guiGraphics.fill(cx, cy, cx + 1, cy + markSize, color);
        guiGraphics.fill(cx + r - markSize, cy, cx + r, cy + 1, color);
        guiGraphics.fill(cx + r - 1, cy, cx + r, cy + markSize, color);
        guiGraphics.fill(cx, cy + r - markSize, cx + markSize, cy + r, color);
        guiGraphics.fill(cx, cy + r - 1, cx + 1, cy + r, color);
        guiGraphics.fill(cx + r - markSize, cy + r - markSize, cx + r, cy + r, color);
        guiGraphics.fill(cx + r - 1, cy + r - 1, cx + r, cy + r, color);
    }

    private void renderGlow(GuiGraphics guiGraphics) {
        int x2 = x + width;
        int y2 = y + height;
        int glowAlpha = (int)(0x30 * glowIntensity);
        int glowCol = (glowColor & 0x00FFFFFF) | (glowAlpha << 24);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        // Outer glow
        guiGraphics.fill(x - 4, y - 4, x2 + 4, y + 1, glowCol);
        guiGraphics.fill(x - 4, y2 - 1, x2 + 4, y2 + 4, glowCol);
        guiGraphics.fill(x - 4, y - 4, x + 1, y2 + 4, glowCol);
        guiGraphics.fill(x2 - 1, y - 4, x2 + 4, y2 + 4, glowCol);

        RenderSystem.disableBlend();
    }

    // Getters
    public int getX() { return x; }
    public int getY() { return y; }
    public int getWidth() { return width; }
    public int getHeight() { return height; }

    // Setters for animation
    public void setGlow(float intensity, int color) {
        this.glowIntensity = Mth.clamp(intensity, 0.0f, 1.0f);
        this.glowColor = color;
    }

    public void setGlow(float intensity) {
        setGlow(intensity, UIColors.GLOW_CYAN);
    }
}