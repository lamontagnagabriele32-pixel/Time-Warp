package com.timewarp.timewarp.client.gui;

import com.mojang.math.Axis;
import com.timewarp.timewarp.TimeWarp;
import com.timewarp.timewarp.network.TimelineCancelPacket;
import com.timewarp.timewarp.network.TimelineConfirmPacket;
import com.timewarp.timewarp.network.TimelineDataPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * TimeWarp V - the Timeline GUI.
 *
 * Two clearly distinct states, per spec:
 *  - TIMELINE: minimalist, only the (centered) vertical timeline and a Cancel button.
 *  - PREVIEW: after picking a moment, the timeline shifts left and a panel slides in from the
 *    right with the full snapshot detail (position, dimension, player state, armor, inventory).
 *
 * A fatal hit is postponed while this screen is open; closing it any other way than a successful
 * Confirm applies the postponed hit (see TimelineCancelPacket). Confirm sends only the chosen
 * snapshot's timestamp to the server - the server re-validates and performs the actual rewind.
 */
public class TimeWarpTimelineGUI extends Screen {

    private static final ResourceLocation XP_BAR_TEXTURE = ResourceLocation.parse("textures/gui/icons.png");
    private static final int SLOT = 18;

    private static final float MIN_ZOOM = 0.5f;
    private static final float MAX_ZOOM = 3f;
    private static final float BASE_PX_PER_SAMPLE = 16f;
    private static final int MIN_MARKER_GAP_PX = 6;

    private static final int OPEN_ANIM_TICKS = 15;
    private static final int TRANSITION_FLASH_TICKS = 4;   // ~200ms at 20 ticks/s - short, as requested
    private static final int CONFIRM_ANIM_TICKS = 16;

    // ---- palette (temporal / sci-fi, matches TimeWarp's portal-purple particles) ----
    private static final int C_BG = 0xE60A0512;
    private static final int C_BORDER = 0xFF7A5CFF;
    private static final int C_BORDER_DIM = 0xFF3D2E80;
    private static final int C_PANEL_BG = 0xCC120A24;
    private static final int C_PANEL_HEADER = 0xFF9C7CFF;
    private static final int C_TEXT = 0xFFEDEBFF;
    private static final int C_TEXT_DIM = 0xFF8C84B8;
    private static final int C_TEXT_FAINT = 0xFF5C5480;
    private static final int C_ACCENT = 0xFF7FE0FF;
    private static final int C_SELECTED = 0xFF56F077;

    private enum GuiState { TIMELINE, PREVIEW }

    private final UUID playerId;
    private final List<TimelineDataPacket.SnapshotEntry> snapshots;

    private GuiState state = GuiState.TIMELINE;
    private int selectedIndex = -1;
    private int hoveredIndex = -1;

    private float scrollOffset = 0f;
    private float zoom = 1f;

    /** Ticks remaining in the brief flash shown right after switching between Timeline/Preview. */
    private int flashTicks = 0;

    private boolean confirming = false;
    private int confirmTicks = 0;
    private int openTicks = 0;
    private int animTick = 0;
    private boolean locked = false;
    private boolean outcomeSent = false;

    /** Set during panel rendering when the mouse hovers a non-empty slot; drawn at the end of render(). */
    private ItemStack tooltipStack = null;

    // ---- layout, recomputed every frame from this.width/this.height (adaptive, no hardcoded 1920x1080) ----
    private int margin, headerH, footerH;
    private int contentTop, contentBottom;
    private int trackX, trackTop, trackBottom, barThickness;
    private int footerY, btnW, btnH, cancelBtnX, backBtnX, confirmBtnX;
    private int zoomInX, zoomOutX, zoomBtnY;

    public TimeWarpTimelineGUI(UUID playerId, List<TimelineDataPacket.SnapshotEntry> snapshots) {
        super(Component.literal("TimeWarp Timeline"));
        this.playerId = playerId;
        this.snapshots = snapshots != null ? snapshots : new ArrayList<>();
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        animTick++;
        if (openTicks < OPEN_ANIM_TICKS) {
            openTicks++;
        }

        if (flashTicks > 0) {
            flashTicks--;
        }

        if (confirming) {
            confirmTicks++;
            if (confirmTicks >= CONFIRM_ANIM_TICKS) {
                TimelineDataPacket.SnapshotEntry chosen = snapshots.get(selectedIndex);
                sendConfirm(chosen.timestamp);
                this.onClose();
            }
        }
    }

    @Override
    public void onClose() {
        // Covers Escape and any other path out of the screen: exactly one outcome packet is ever sent.
        if (!outcomeSent) {
            outcomeSent = true;
            TimeWarp.NETWORK.send(PacketDistributor.SERVER.noArg(), new TimelineCancelPacket());
        }
        super.onClose();
    }

    private void sendConfirm(long timestamp) {
        if (outcomeSent) return;
        outcomeSent = true;
        TimeWarp.NETWORK.send(PacketDistributor.SERVER.noArg(), new TimelineConfirmPacket(timestamp));
    }

    private void beginConfirm() {
        if (locked || state != GuiState.PREVIEW) return;
        if (selectedIndex < 0 || selectedIndex >= snapshots.size()) return;
        locked = true;
        confirming = true;
        confirmTicks = 0;
    }

    /** Deselects and returns to the Timeline state, WITHOUT closing the GUI or sending any packet. */
    private void goBack() {
        if (locked) return;
        selectedIndex = -1;
        state = GuiState.TIMELINE;
        flashTicks = TRANSITION_FLASH_TICKS;
    }

    // ------------------------------------------------------------------
    // Adaptive layout - proportional to the current window size, not hardcoded pixels
    // ------------------------------------------------------------------

    private void computeLayout() {
        int w = this.width, h = this.height;

        margin = clamp(Math.round(h * 0.035f), 6, 46);
        headerH = clamp(Math.round(h * 0.085f), 32, 92);
        footerH = clamp(Math.round(h * 0.06f), 24, 64);

        contentTop = margin + headerH;
        contentBottom = h - margin - footerH;

        int usableHeight = Math.max(40, contentBottom - contentTop);
        int trackLength = Math.round(usableHeight * 0.76f); // spec: timeline occupies ~70-80% of usable height
        trackTop = contentTop + (usableHeight - trackLength) / 2;
        trackBottom = trackTop + trackLength;

        barThickness = clamp(Math.round(w * 0.021f), 14, 46); // spec reference: ~30-50px @1920 width

        // The timeline is only ever shown on its own (State 1) now - Preview (State 2) is a
        // separate full-screen layout, not a side-by-side split - so the bar just stays centered.
        trackX = w / 2;

        footerY = contentBottom + Math.round(footerH * 0.22f);
        btnH = clamp(Math.round(footerH * 0.62f), 20, 30);
        btnW = clamp(Math.round(w * 0.16f), 130, 190);

        cancelBtnX = (w - btnW) / 2;
        backBtnX = margin + 4;
        confirmBtnX = w - margin - btnW - 4;

        zoomBtnY = contentTop + 4;
        zoomOutX = w - margin - 8 - 34;
        zoomInX = w - margin - 8 - 16;
    }

    private float pxPerSample() {
        return BASE_PX_PER_SAMPLE * zoom;
    }

    /** Vertical pixel position of snapshot {@code index}; present (newest) sits at the top. */
    private float sampleY(int index) {
        int n = snapshots.size();
        int distanceFromPresent = (n - 1) - index;
        return trackTop + distanceFromPresent * pxPerSample() - scrollOffset;
    }

    private float maxScroll() {
        int n = snapshots.size();
        if (n <= 1) return 0f;
        float contentHeight = (n - 1) * pxPerSample();
        float visible = trackBottom - trackTop;
        return Math.max(0f, contentHeight - visible + pxPerSample());
    }

    // ------------------------------------------------------------------
    // Rendering
    // ------------------------------------------------------------------

    @Override
    public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        computeLayout();
        tooltipStack = null;

        renderBackdrop(gg);
        renderHeader(gg);

        if (state == GuiState.TIMELINE) {
            renderTimelineTrackTexture(gg);
            renderTimelineMarkers(gg, mouseX, mouseY);
        } else {
            renderFullPreview(gg, mouseX, mouseY);
        }

        renderButtons(gg, mouseX, mouseY);

        if (flashTicks > 0) {
            renderTransitionFlash(gg);
        }

        if (confirming) {
            renderConfirmOverlay(gg);
        }

        if (tooltipStack != null && !confirming) {
            gg.renderTooltip(this.font, tooltipStack, mouseX, mouseY);
        }
    }

    /** Brief full-screen flash on any Timeline<->Preview switch - quick, not a slide/cross-fade. */
    private void renderTransitionFlash(GuiGraphics gg) {
        float t = flashTicks / (float) TRANSITION_FLASH_TICKS;
        gg.fill(margin, margin, this.width - margin, this.height - margin, withAlpha(0x7FE0FF, 0.35f * t));
    }

    private void renderBackdrop(GuiGraphics gg) {
        gg.fill(0, 0, this.width, this.height, 0xB0000000);

        int left = margin, right = this.width - margin, top = margin, bottom = this.height - margin;
        gg.fill(left, top, right, bottom, C_BG);

        float openT = Math.min(1f, openTicks / (float) OPEN_ANIM_TICKS);
        int borderColor = lerpColor(C_BORDER_DIM, C_BORDER, openT);
        gg.fill(left, top, right, top + 2, borderColor);
        gg.fill(left, bottom - 2, right, bottom, borderColor);
        gg.fill(left, top, left + 2, bottom, borderColor);
        gg.fill(right - 2, top, right, bottom, borderColor);
    }

    private void renderHeader(GuiGraphics gg) {
        int centerX = this.width / 2;
        int y = margin + Math.round(headerH * 0.16f);
        gg.drawCenteredString(this.font, Component.literal("TIMEWARP"), centerX, y, C_TEXT);
        gg.drawCenteredString(this.font, Component.literal("TEMPORAL TIMELINE"), centerX, y + 12, C_ACCENT);

        String hint;
        if (confirming) {
            hint = "Rewinding...";
        } else if (snapshots.isEmpty()) {
            hint = "No temporal history recorded yet";
        } else if (state == GuiState.PREVIEW) {
            hint = "Reviewing a moment - confirm, or go back";
        } else {
            hint = "Select a moment in time to rewind to";
        }
        gg.drawCenteredString(this.font, Component.literal(hint), centerX, y + 30, C_TEXT_DIM);
    }

    /** The timeline's graphic base: the real vanilla XP-bar texture, rotated 90 deg into a vertical axis. */
    private void renderTimelineTrackTexture(GuiGraphics gg) {
        int lengthPx = trackBottom - trackTop;
        if (lengthPx <= 0) {
            return;
        }
        int thickness = barThickness;

        gg.pose().pushPose();
        gg.pose().translate(trackX + thickness / 2.0, trackTop, 0);
        gg.pose().mulPose(Axis.ZP.rotationDegrees(90));

        // Empty groove (background) - full length.
        gg.setColor(1f, 1f, 1f, 1f);
        gg.blit(XP_BAR_TEXTURE, 0, 0, lengthPx, thickness, 0f, 64f, 182, 5, 256, 256);

        // Lit (filled) portion on top - brightens in when the GUI opens.
        float openT = Math.min(1f, openTicks / (float) OPEN_ANIM_TICKS);
        gg.setColor(1f, 1f, 1f, 0.3f + 0.7f * openT);
        gg.blit(XP_BAR_TEXTURE, 0, 0, lengthPx, thickness, 0f, 69f, 182, 5, 256, 256);
        gg.setColor(1f, 1f, 1f, 1f);

        gg.pose().popPose();
    }

    private void renderTimelineMarkers(GuiGraphics gg, int mouseX, int mouseY) {
        drawSmallButton(gg, zoomOutX, zoomBtnY, 16, 14, "-", mouseX, mouseY);
        drawSmallButton(gg, zoomInX, zoomBtnY, 16, 14, "+", mouseX, mouseY);

        if (snapshots.isEmpty()) {
            gg.drawCenteredString(this.font, Component.literal("(no data)"), trackX, (trackTop + trackBottom) / 2, C_TEXT_FAINT);
            hoveredIndex = -1;
            return;
        }

        boolean withinColumn = mouseX >= margin && mouseX <= this.width - margin && mouseY >= trackTop - 10 && mouseY <= trackBottom + 10;
        hoveredIndex = (!locked && withinColumn) ? findNearestSnapshotIndex(mouseY) : -1;

        gg.enableScissor(margin, trackTop - 4, this.width - margin, trackBottom + 4);

        int n = snapshots.size();
        long presentRealTime = snapshots.get(n - 1).realTimeMillis;
        float lastDrawnY = Float.NEGATIVE_INFINITY;

        for (int i = n - 1; i >= 0; i--) {
            float yF = sampleY(i);
            if (yF < trackTop - 20 || yF > trackBottom + 20) {
                continue;
            }

            TimelineDataPacket.SnapshotEntry e = snapshots.get(i);

            boolean isSelected = (i == selectedIndex);
            boolean isNewest = (i == n - 1);
            boolean isHovered = (i == hoveredIndex) && !isSelected;
            boolean forceShow = isSelected || isNewest || isHovered;

            if (!forceShow && Math.abs(yF - lastDrawnY) < MIN_MARKER_GAP_PX) {
                continue;
            }
            lastDrawnY = yF;

            int py = (int) yF;

            if (isSelected) {
                float pulse = 0.5f + 0.5f * (float) Math.sin(animTick * 0.25);
                int glowSize = 5 + Math.round(pulse * 2);
                gg.fill(trackX - glowSize - 2, py - glowSize - 2, trackX + glowSize + 2, py + glowSize + 2, withAlpha(0x56F077, 0.25f + 0.25f * pulse));
                gg.fill(trackX - glowSize, py - glowSize, trackX + glowSize, py + glowSize, C_SELECTED);
                renderSelectionSparkle(gg, trackX, py);
            } else if (isNewest) {
                float pulse = 0.6f + 0.4f * (float) Math.sin(animTick * 0.2);
                gg.fill(trackX - 6, py - 6, trackX + 6, py + 6, withAlpha(0x7FE0FF, 0.25f + 0.25f * pulse));
                gg.fill(trackX - 4, py - 4, trackX + 4, py + 4, C_ACCENT);
            } else {
                int size = isHovered ? 4 : 3;
                int color = isHovered ? 0xFFFFFFFF : 0xFFAFA6E8;
                gg.fill(trackX - size, py - size, trackX + size, py + size, color);
            }

            // Real-world date/time this moment was saved at (not Minecraft's in-game clock).
            String label = formatRealTimeShort(e.realTimeMillis);
            int labelColor = isSelected ? C_SELECTED : (isNewest ? C_ACCENT : C_TEXT_FAINT);
            gg.drawString(this.font, Component.literal(label), trackX + 10, py - 4, labelColor);

            if (isNewest) {
                gg.drawString(this.font, Component.literal("NOW"), trackX - 34, py - 16, C_ACCENT);
            }

            if (isSelected) {
                long rewindMillis = Math.max(0L, presentRealTime - e.realTimeMillis);
                gg.drawString(this.font, Component.literal("SELECTED  -" + formatDurationMillis(rewindMillis)), trackX + 10, py + 6, C_SELECTED);
            }
        }

        gg.disableScissor();
    }

    /** Very light decorative "particle" accents around the selected marker - not the real particle engine. */
    private void renderSelectionSparkle(GuiGraphics gg, int cx, int cy) {
        for (int p = 0; p < 3; p++) {
            double angle = animTick * 0.05 + p * (Math.PI * 2 / 3);
            double dist = 10 + 2 * Math.sin(animTick * 0.1 + p);
            int sx = (int) Math.round(cx + Math.cos(angle) * dist);
            int sy = (int) Math.round(cy + Math.sin(angle) * dist);
            float a = 0.35f + 0.35f * (float) Math.sin(animTick * 0.15 + p * 2);
            gg.fill(sx, sy, sx + 1, sy + 1, withAlpha(0x9CFFB0, a));
        }
    }

    private void drawSmallButton(GuiGraphics gg, int x, int y, int w, int h, String label, int mouseX, int mouseY) {
        boolean hovered = !locked && isInside(mouseX, mouseY, x, y, w, h);
        gg.fill(x, y, x + w, y + h, hovered ? 0xFF3D2E80 : 0xFF241852);
        gg.fill(x, y, x + w, y + 1, C_BORDER_DIM);
        gg.drawCenteredString(this.font, Component.literal(label), x + w / 2, y + (h - this.font.lineHeight) / 2, C_TEXT);
    }

    /**
     * Full-screen Snapshot Preview (State 2): the timeline is completely hidden - not shrunk to a
     * side panel - and this shows the whole snapshot (time, position, stats, armor, inventory)
     * centered in the freed-up space, so there's room to see all of it clearly at once.
     */
    private void renderFullPreview(GuiGraphics gg, int mouseX, int mouseY) {
        if (selectedIndex < 0 || selectedIndex >= snapshots.size()) {
            return;
        }
        TimelineDataPacket.SnapshotEntry e = snapshots.get(selectedIndex);
        int centerX = this.width / 2;
        int lh = this.font.lineHeight;

        int armorW = 5 * SLOT;
        int gridW = 9 * SLOT;
        int blockHeight = (lh + 4) + (lh + 14) + (lh + 4) + SLOT + 16 + (lh + 4) + 3 * SLOT + 3 + SLOT;
        int cy = contentTop + Math.max(0, (contentBottom - contentTop - blockHeight) / 2);

        long rewindMillis = Math.max(0L, snapshots.get(snapshots.size() - 1).realTimeMillis - e.realTimeMillis);
        gg.drawCenteredString(this.font, Component.literal(formatRealTime(e.realTimeMillis) + "   \u00b7   Rewind: " + formatDurationMillis(rewindMillis)), centerX, cy, C_SELECTED);
        cy += lh + 4;

        String line2 = String.format(Locale.ROOT, "X %.0f  Y %.0f  Z %.0f   \u00b7   %s   \u00b7   HP %.0f/20   Food %d/20   XP Lv%d",
                e.x, e.y, e.z, prettyDimension(e.dimension), e.health, e.foodLevel, e.expLevel);
        gg.drawCenteredString(this.font, Component.literal(line2), centerX, cy, C_TEXT_DIM);
        cy += lh + 14;

        gg.drawCenteredString(this.font, Component.literal("ARMOR & OFF-HAND"), centerX, cy, C_TEXT);
        cy += lh + 4;
        int armorX = centerX - armorW / 2;
        for (int i = 0; i < 5; i++) {
            int slotIndex = 36 + i; // 36-39 armor (head..feet), 40 offhand
            drawInventorySlot(gg, armorX + i * SLOT, cy, e.inventory[slotIndex], mouseX, mouseY);
        }
        cy += SLOT + 16;

        gg.drawCenteredString(this.font, Component.literal("INVENTORY"), centerX, cy, C_TEXT);
        cy += lh + 4;
        int gridX = centerX - gridW / 2;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                int slotIndex = 9 + row * 9 + col;
                drawInventorySlot(gg, gridX + col * SLOT, cy + row * SLOT, e.inventory[slotIndex], mouseX, mouseY);
            }
        }
        cy += 3 * SLOT + 3;
        for (int col = 0; col < 9; col++) {
            drawInventorySlot(gg, gridX + col * SLOT, cy, e.inventory[col], mouseX, mouseY);
        }
    }

    /** Preview-only slot: real item render + decorations (count/durability/enchant glint) + tooltip on hover. Not interactive. */
    private void drawInventorySlot(GuiGraphics gg, int x, int y, ItemStack stack, int mouseX, int mouseY) {
        gg.fill(x, y, x + SLOT, y + SLOT, 0xFF373737);
        gg.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, 0xFF8B8B8B);
        gg.fill(x + 1, y + 1, x + SLOT - 1, y + 2, 0xFF555555);
        gg.fill(x + 1, y + 1, x + 2, y + SLOT - 1, 0xFF555555);
        if (stack != null && !stack.isEmpty()) {
            gg.renderItem(stack, x + 1, y + 1);
            gg.renderItemDecorations(this.font, stack, x + 1, y + 1);
            if (mouseX >= x && mouseX < x + SLOT && mouseY >= y && mouseY < y + SLOT) {
                tooltipStack = stack;
            }
        }
    }

    private void renderButtons(GuiGraphics gg, int mouseX, int mouseY) {
        if (state == GuiState.TIMELINE) {
            boolean hover = !locked && isInside(mouseX, mouseY, cancelBtnX, footerY, btnW, btnH);
            gg.fill(cancelBtnX, footerY, cancelBtnX + btnW, footerY + btnH, locked ? 0xFF2A2A2A : (hover ? 0xFFB13030 : 0xFF7A2626));
            gg.fill(cancelBtnX, footerY, cancelBtnX + btnW, footerY + 1, C_BORDER_DIM);
            gg.drawCenteredString(this.font, Component.literal("\u2715 CANCEL"), cancelBtnX + btnW / 2, footerY + (btnH - this.font.lineHeight) / 2, locked ? C_TEXT_FAINT : 0xFFFFFFFF);
            return;
        }

        boolean hoverBack = !locked && isInside(mouseX, mouseY, backBtnX, footerY, btnW, btnH);
        gg.fill(backBtnX, footerY, backBtnX + btnW, footerY + btnH, locked ? 0xFF2A2A2A : (hoverBack ? 0xFF3D2E80 : 0xFF241852));
        gg.fill(backBtnX, footerY, backBtnX + btnW, footerY + 1, C_BORDER_DIM);
        gg.drawCenteredString(this.font, Component.literal("\u2190 BACK"), backBtnX + btnW / 2, footerY + (btnH - this.font.lineHeight) / 2, locked ? C_TEXT_FAINT : C_TEXT);

        boolean confirmEnabled = !locked && selectedIndex >= 0 && selectedIndex < snapshots.size();
        boolean hoverConfirm = confirmEnabled && isInside(mouseX, mouseY, confirmBtnX, footerY, btnW, btnH);
        int confirmBg = !confirmEnabled ? 0xFF2A2A2A : (hoverConfirm ? 0xFF37A83D : 0xFF1F7A24);
        gg.fill(confirmBtnX, footerY, confirmBtnX + btnW, footerY + btnH, confirmBg);
        gg.fill(confirmBtnX, footerY, confirmBtnX + btnW, footerY + 1, confirmEnabled ? 0xFF8CFF9A : C_BORDER_DIM);
        String confirmLabel = (confirmEnabled ? "\u2713 " : "") + "CONFIRM REWIND";
        gg.drawCenteredString(this.font, Component.literal(confirmLabel), confirmBtnX + btnW / 2, footerY + (btnH - this.font.lineHeight) / 2, confirmEnabled ? 0xFFFFFFFF : C_TEXT_FAINT);
    }

    private void renderConfirmOverlay(GuiGraphics gg) {
        float t = Math.min(1f, confirmTicks / (float) CONFIRM_ANIM_TICKS);
        gg.fill(0, 0, this.width, this.height, withAlpha(0x000000, 0.35f + 0.45f * t));

        if (snapshots.isEmpty() || selectedIndex < 0 || selectedIndex >= snapshots.size()) {
            return;
        }

        int cx = this.width / 2;
        int cy = this.height / 2;

        TimelineDataPacket.SnapshotEntry newest = snapshots.get(snapshots.size() - 1);
        TimelineDataPacket.SnapshotEntry target = snapshots.get(selectedIndex);

        gg.drawCenteredString(this.font, Component.literal(formatRealTimeShort(newest.realTimeMillis)), cx, cy - 26, C_TEXT_DIM);
        gg.drawCenteredString(this.font, Component.literal("v"), cx, cy - 13, C_ACCENT);
        gg.drawCenteredString(this.font, Component.literal(formatRealTimeShort(target.realTimeMillis)), cx, cy, C_SELECTED);

        if (t > 0.3f) {
            float pulse = 0.6f + 0.4f * (float) Math.sin(animTick * 0.6);
            gg.drawCenteredString(this.font, Component.literal("REWINDING..."), cx, cy + 20, withAlpha(0x7FE0FF, pulse));
        }
    }

    // ------------------------------------------------------------------
    // Input
    // ------------------------------------------------------------------

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (locked) {
            return true;
        }
        if (button != 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }

        int mx = (int) mouseX, my = (int) mouseY;

        if (state == GuiState.TIMELINE) {
            if (isInside(mx, my, zoomOutX, zoomBtnY, 16, 14)) {
                adjustZoom(1f / 1.4f);
                return true;
            }
            if (isInside(mx, my, zoomInX, zoomBtnY, 16, 14)) {
                adjustZoom(1.4f);
                return true;
            }
            if (isInside(mx, my, cancelBtnX, footerY, btnW, btnH)) {
                this.onClose();
                return true;
            }
            if (!snapshots.isEmpty() && mx >= margin && mx <= this.width - margin && my >= trackTop - 10 && my <= trackBottom + 10) {
                int idx = findNearestSnapshotIndex(my);
                if (idx >= 0) {
                    selectedIndex = idx;
                    state = GuiState.PREVIEW;
                    flashTicks = TRANSITION_FLASH_TICKS;
                    return true;
                }
            }
        } else {
            if (isInside(mx, my, backBtnX, footerY, btnW, btnH)) {
                goBack();
                return true;
            }
            boolean confirmEnabled = selectedIndex >= 0 && selectedIndex < snapshots.size();
            if (confirmEnabled && isInside(mx, my, confirmBtnX, footerY, btnW, btnH)) {
                beginConfirm();
                return true;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (locked || snapshots.isEmpty() || state != GuiState.TIMELINE) {
            return true;
        }
        if (hasControlDown()) {
            adjustZoom(delta > 0 ? 1.15f : 1f / 1.15f);
        } else {
            scrollOffset -= (float) delta * pxPerSample();
            scrollOffset = Math.max(0f, Math.min(maxScroll(), scrollOffset));
        }
        return true;
    }

    private void adjustZoom(float factor) {
        float oldZoom = zoom;
        zoom = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, zoom * factor));
        scrollOffset = Math.max(0f, Math.min(maxScroll(), scrollOffset * (zoom / oldZoom)));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (locked) {
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_BACKSPACE && state == GuiState.PREVIEW) {
            goBack();
            return true;
        }
        // Up/Down browse the timeline itself, so only make sense while it's actually showing;
        // once in the full-screen Preview, Back is the only way to change the selection again.
        if (!snapshots.isEmpty() && state == GuiState.TIMELINE) {
            if (keyCode == GLFW.GLFW_KEY_UP) {
                selectedIndex = (selectedIndex < 0) ? snapshots.size() - 1 : Math.min(snapshots.size() - 1, selectedIndex + 1);
                state = GuiState.PREVIEW;
                flashTicks = TRANSITION_FLASH_TICKS;
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_DOWN) {
                selectedIndex = (selectedIndex < 0) ? snapshots.size() - 1 : Math.max(0, selectedIndex - 1);
                state = GuiState.PREVIEW;
                flashTicks = TRANSITION_FLASH_TICKS;
                return true;
            }
        }
        if ((keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) && state == GuiState.PREVIEW) {
            if (selectedIndex >= 0) {
                beginConfirm();
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /**
     * Maps a click/hover position to the nearest snapshot. Each entry the server sends is already
     * exactly one day (that day's last recorded snapshot), so no further day-snapping is needed
     * here - whatever's nearest is a complete, valid rewind target.
     */
    private int findNearestSnapshotIndex(double mouseY) {
        if (snapshots.isEmpty()) return -1;
        int n = snapshots.size();
        float pxPer = pxPerSample();
        int nearest = -1;
        double bestDist = Double.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            double d = Math.abs(sampleY(i) - mouseY);
            if (d < bestDist) {
                bestDist = d;
                nearest = i;
            }
        }
        if (bestDist > Math.max(8f, pxPer)) return -1;
        return nearest;
    }

    private static boolean isInside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ------------------------------------------------------------------
    // Formatting / math helpers
    // ------------------------------------------------------------------

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    private static String prettyDimension(ResourceLocation dim) {
        String path = dim.getPath();
        if (path.equals("overworld")) return "Overworld";
        if (path.equals("the_nether")) return "The Nether";
        if (path.equals("the_end")) return "The End";
        String[] parts = path.split("_");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1));
        }
        return sb.length() > 0 ? sb.toString() : path;
    }

    private static final DateTimeFormatter REAL_TIME_FORMAT =
            DateTimeFormatter.ofPattern("d MMM HH:mm:ss", Locale.ENGLISH).withZone(ZoneId.systemDefault());
    private static final DateTimeFormatter REAL_TIME_FORMAT_SHORT =
            DateTimeFormatter.ofPattern("d MMM HH:mm", Locale.ENGLISH).withZone(ZoneId.systemDefault());

    /** Real-world date/time the snapshot was taken, in the client's own local timezone. */
    private static String formatRealTime(long epochMillis) {
        if (epochMillis <= 0L) return "unknown time";
        return REAL_TIME_FORMAT.format(Instant.ofEpochMilli(epochMillis));
    }

    private static String formatRealTimeShort(long epochMillis) {
        if (epochMillis <= 0L) return "unknown time";
        return REAL_TIME_FORMAT_SHORT.format(Instant.ofEpochMilli(epochMillis));
    }

    /** Formats a duration given in game ticks (20/second) as a compact "d hh:mm:ss" style string. */
    private static String formatDuration(long ticks) {
        if (ticks < 0) ticks = 0;
        long totalSeconds = ticks / 20L;
        long days = totalSeconds / 86400L;
        long hours = (totalSeconds % 86400L) / 3600L;
        long minutes = (totalSeconds % 3600L) / 60L;
        long seconds = totalSeconds % 60L;
        if (days > 0) return String.format(Locale.ROOT, "%dd %02d:%02d:%02d", days, hours, minutes, seconds);
        if (hours > 0) return String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds);
        return String.format(Locale.ROOT, "%02d:%02d", minutes, seconds);
    }

    /** Same as formatDuration but takes a real-world millisecond span instead of game ticks. */
    private static String formatDurationMillis(long millis) {
        if (millis < 0) millis = 0;
        return formatDuration(millis / 50L);
    }

    private static int lerpColor(int colorA, int colorB, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int aa = (colorA >>> 24) & 0xFF, ar = (colorA >>> 16) & 0xFF, ag = (colorA >>> 8) & 0xFF, ab = colorA & 0xFF;
        int ba = (colorB >>> 24) & 0xFF, br = (colorB >>> 16) & 0xFF, bg = (colorB >>> 8) & 0xFF, bb = colorB & 0xFF;
        int a = (int) (aa + (ba - aa) * t);
        int r = (int) (ar + (br - ar) * t);
        int g = (int) (ag + (bg - ag) * t);
        int b = (int) (ab + (bb - ab) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static int withAlpha(int rgb, float alpha01) {
        int a = Math.max(0, Math.min(255, Math.round(alpha01 * 255)));
        return (a << 24) | (rgb & 0x00FFFFFF);
    }
}
