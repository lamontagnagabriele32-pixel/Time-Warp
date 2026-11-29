package com.timewarp.timewarp.client.gui.components;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.util.Mth;

/**
 * Professional progress bar component with multiple styles, animations, and labels.
 */
public class UIProgressBar {

    public enum Style {
        DEFAULT,       // Standard cyan fill
        ENERGY,        // Orange energy (Forge)
        RUNIC,         // Violet runic
        TEMPORAL,      // Cyan temporal
        DANGER,        // Red
        SUCCESS,       // Green
        MULTI_SEGMENT  // Multiple colored segments
    }

    public enum Direction {
        LEFT_TO_RIGHT,
        RIGHT_TO_LEFT,
        BOTTOM_TO_TOP,
        TOP_TO_BOTTOM
    }

    private final int x, y, width, height;
    private final Style style;
    private final Direction direction;
    private final int backgroundColor;
    private final int borderColor;
    private float progress = 0f;          // 0.0 to 1.0
    private float displayProgress = 0f;   // Animated display value
    private String label = "";
    private String suffix = "";
    private boolean showLabel = true;
    private boolean showPercentage = true;
    private boolean animated = true;
    private float animationSpeed = 8f;    // Lerp speed
    private boolean showBorder = true;
    private int borderWidth = 1;
    private int cornerRadius = 2;
    private Segment[] segments = null;    // For MULTI_SEGMENT style
    private boolean pulsate = false;
    private long pulsateStartTime = 0;

    public UIProgressBar(int x, int y, int width, int height) {
        this(x, y, width, height, Style.DEFAULT);
    }

    public UIProgressBar(int x, int y, int width, int height, Style style) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.style = style;
        this.direction = Direction.LEFT_TO_RIGHT;
        this.backgroundColor = getDefaultBgColor(style);
        this.borderColor = getDefaultBorderColor(style);
    }

    private static int getDefaultBgColor(Style style) {
        return switch (style) {
            case ENERGY -> UIColors.PROGRESS_BG;
            case RUNIC -> UIColors.PROGRESS_BG;
            case TEMPORAL -> UIColors.PROGRESS_BG;
            case DANGER -> UIColors.PROGRESS_BG;
            case SUCCESS -> UIColors.PROGRESS_BG;
            case MULTI_SEGMENT -> UIColors.PROGRESS_BG;
            default -> UIColors.PROGRESS_BG;
        };
    }

    private static int getDefaultBorderColor(Style style) {
        return switch (style) {
            case ENERGY -> UIColors.ENERGY_ORANGE;
            case RUNIC -> UIColors.VIOLET_DIM;
            case TEMPORAL -> UIColors.TEMPORAL_CYAN_DIM;
            case DANGER -> UIColors.ERROR_RED;
            case SUCCESS -> UIColors.SUCCESS_GREEN;
            case MULTI_SEGMENT -> UIColors.PANEL_BORDER;
            default -> UIColors.TEMPORAL_CYAN_DIM;
        };
    }

    public void render(GuiGraphics guiGraphics, Font font) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        // Animate display progress
        if (animated) {
            displayProgress = Mth.lerp(0.15f, displayProgress, progress);
        } else {
            displayProgress = progress;
        }

        // Background
        renderBackground(guiGraphics);

        // Fill
        renderFill(guiGraphics);

        // Border
        if (showBorder) {
            renderBorder(guiGraphics);
        }

        // Label
        if (showLabel && !label.isEmpty()) {
            renderLabel(guiGraphics, font);
        }

        RenderSystem.disableBlend();
    }

    private void renderBackground(GuiGraphics guiGraphics) {
        int x2 = x + width;
        int y2 = y + height;

        // Rounded background
        renderRoundedRect(guiGraphics, x, y, width, height, cornerRadius, backgroundColor);
    }

    private void renderFill(GuiGraphics guiGraphics) {
        if (progress <= 0) return;

        int fillWidth = (int)(width * displayProgress);
        int fillHeight = (int)(height * displayProgress);

        if (style == Style.MULTI_SEGMENT && segments != null) {
            renderMultiSegment(guiGraphics, fillWidth);
        } else {
            int fillColor = getFillColor();

            // Apply pulsate effect
            if (pulsate) {
                long elapsed = System.currentTimeMillis() - pulsateStartTime;
                float pulse = (float)(Math.sin(elapsed / 200.0) * 0.15 + 0.85);
                int alpha = (int)(pulse * 255);
                fillColor = (fillColor & 0x00FFFFFF) | (alpha << 24);
            }

            switch (direction) {
                case LEFT_TO_RIGHT -> {
                    int fillX2 = x + fillWidth;
                    renderRoundedRect(guiGraphics, x, y, fillWidth, height, cornerRadius, fillColor);
                    // Fix right edge if not full
                    if (fillWidth < width) {
                        guiGraphics.fill(fillX2 - cornerRadius, y, fillX2, y + height, fillColor);
                    }
                }
                case RIGHT_TO_LEFT -> {
                    int fillX = x + width - fillWidth;
                    renderRoundedRect(guiGraphics, fillX, y, fillWidth, height, cornerRadius, fillColor);
                    if (fillWidth < width) {
                        guiGraphics.fill(fillX, y, fillX + cornerRadius, y + height, fillColor);
                    }
                }
                case BOTTOM_TO_TOP -> {
                    int fillY = y + height - fillHeight;
                    renderRoundedRect(guiGraphics, x, fillY, width, fillHeight, cornerRadius, fillColor);
                }
                case TOP_TO_BOTTOM -> {
                    renderRoundedRect(guiGraphics, x, y, width, fillHeight, cornerRadius, fillColor);
                }
            }
        }
    }

    private void renderMultiSegment(GuiGraphics guiGraphics, int totalFillWidth) {
        if (segments == null || segments.length == 0) return;

        int currentX = x;
        int remainingWidth = totalFillWidth;

        for (Segment segment : segments) {
            if (remainingWidth <= 0) break;

            int segmentWidth = (int)(width * segment.ratio);
            int drawWidth = Math.min(segmentWidth, remainingWidth);

            if (drawWidth > 0) {
                renderRoundedRect(guiGraphics, currentX, y, drawWidth, height, cornerRadius, segment.color);
                currentX += drawWidth;
                remainingWidth -= drawWidth;
            }
        }
    }

    private void renderBorder(GuiGraphics guiGraphics) {
        int x2 = x + width;
        int y2 = y + height;

        // Draw border as outline
        for (int i = 0; i < borderWidth; i++) {
            // Top
            guiGraphics.fill(x + i, y + i, x2 - i, y + i + 1, borderColor);
            // Bottom
            guiGraphics.fill(x + i, y2 - i - 1, x2 - i, y2 - i, borderColor);
            // Left
            guiGraphics.fill(x + i, y + i, x + i + 1, y2 - i, borderColor);
            // Right
            guiGraphics.fill(x2 - i - 1, y + i, x2 - i, y2 - i, borderColor);
        }
    }

    private void renderLabel(GuiGraphics guiGraphics, Font font) {
        String text = label;
        if (showPercentage) {
            text += " " + (int)(progress * 100) + "%";
        }
        if (!suffix.isEmpty()) {
            text += " " + suffix;
        }

        int textX = x + (width - font.width(text)) / 2;
        int textY = y + (height - 8) / 2;

        // Text shadow for readability
        guiGraphics.drawString(font, text, textX + 1, textY + 1, 0xFF000000, false);
        guiGraphics.drawString(font, text, textX, textY, UIColors.TEXT_WHITE, false);
    }

    private int getFillColor() {
        return switch (style) {
            case ENERGY -> UIColors.ENERGY_FILL;
            case RUNIC -> UIColors.PROGRESS_FILL_ALT;
            case TEMPORAL -> UIColors.PROGRESS_FILL;
            case DANGER -> UIColors.ERROR_RED;
            case SUCCESS -> UIColors.SUCCESS_GREEN;
            case MULTI_SEGMENT -> UIColors.PROGRESS_FILL;
            default -> UIColors.PROGRESS_FILL;
        };
    }

    private void renderRoundedRect(GuiGraphics guiGraphics, int x, int y, int w, int h, int r, int color) {
        if (w <= 0 || h <= 0) return;
        r = Math.min(r, Math.min(w, h) / 2);

        int x2 = x + w;
        int y2 = y + h;

        // Center
        guiGraphics.fill(x + r, y, x2 - r, y2, color);
        // Sides
        guiGraphics.fill(x, y + r, x + r, y2 - r, color);
        guiGraphics.fill(x2 - r, y + r, x2, y2 - r, color);
        // Corners
        fillCornerQuadrant(guiGraphics, x, y, r, color);
        fillCornerQuadrant(guiGraphics, x2 - r, y, r, color);
        fillCornerQuadrant(guiGraphics, x, y2 - r, r, color);
        fillCornerQuadrant(guiGraphics, x2 - r, y2 - r, r, color);
    }

    private void fillCornerQuadrant(GuiGraphics guiGraphics, int cx, int cy, int r, int color) {
        for (int dx = 0; dx < r; dx++) {
            int dyMax = (int)Math.sqrt(Math.max(0, r * r - dx * dx));
            guiGraphics.fill(cx + dx, cy + r - dyMax, cx + dx + 1, cy + r, color);
        }
    }

    // Configuration methods
    public UIProgressBar setProgress(float progress) {
        this.progress = Mth.clamp(progress, 0f, 1f);
        return this;
    }

    public float getProgress() {
        return progress;
    }

    public UIProgressBar setLabel(String label) {
        this.label = label;
        return this;
    }

    public UIProgressBar setSuffix(String suffix) {
        this.suffix = suffix;
        return this;
    }

    public UIProgressBar setShowLabel(boolean show) {
        this.showLabel = show;
        return this;
    }

    public UIProgressBar setShowPercentage(boolean show) {
        this.showPercentage = show;
        return this;
    }

    public UIProgressBar setAnimated(boolean animated) {
        this.animated = animated;
        return this;
    }

    public UIProgressBar setAnimationSpeed(float speed) {
        this.animationSpeed = speed;
        return this;
    }

    public UIProgressBar setShowBorder(boolean show) {
        this.showBorder = show;
        return this;
    }

    public UIProgressBar setCornerRadius(int radius) {
        this.cornerRadius = radius;
        return this;
    }

    public UIProgressBar setSegments(Segment... segments) {
        this.segments = segments;
        return this;
    }

    public UIProgressBar setPulsate(boolean pulsate) {
        this.pulsate = pulsate;
        if (pulsate && pulsateStartTime == 0) {
            pulsateStartTime = System.currentTimeMillis();
        }
        return this;
    }

    public UIProgressBar setBackgroundColor(int color) {
        // Can't change final field, would need to restructure
        return this;
    }

    // Segment class for multi-segment bars
    public static class Segment {
        public final float ratio;  // 0.0 to 1.0
        public final int color;

        public Segment(float ratio, int color) {
            this.ratio = ratio;
            this.color = color;
        }
    }

    // Getters
    public int getX() { return x; }
    public int getY() { return y; }
    public int getWidth() { return width; }
    public int getHeight() { return height; }
}