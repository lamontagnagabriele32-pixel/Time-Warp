package com.timewarp.timewarp.client.gui.components;

/**
 * Centralized color palette for Time Warp GUI system.
 * Theme: Ancient Technology / Dark Fantasy / Temporal Machinery / Void Civilization
 * Palette: Charcoal masonry, oxidized trim, pale blue-green light and warm forge highlights
 */
public class UIColors {
    // Base background colors
    public static final int PANEL_BG_DARK      = 0xFF0D1215;  // Near black
    public static final int PANEL_BG_MEDIUM    = 0xFF171F23;  // Anthracite
    public static final int PANEL_BG_LIGHT     = 0xFF242D31;  // Deepslate
    public static final int PANEL_BORDER       = 0xFF323E42;  // Subtle border
    public static final int PANEL_BORDER_LIGHT = 0xFF506165;  // Highlight border

    // Temporal accent colors
    public static final int TEMPORAL_CYAN      = 0xFF85C8BC;  // Primary temporal cyan
    public static final int TEMPORAL_CYAN_DIM  = 0xFF568E86;  // Dimmed cyan
    public static final int TEMPORAL_CYAN_BRIGHT = 0xFFB2DBCB; // Bright cyan highlight
    public static final int ICE_BLUE           = 0xFFB4D5DB;  // Ice blue
    public static final int VIOLET_ACCENT      = 0xFFA5A6BC;  // Violet accent
    public static final int VIOLET_DIM         = 0xFF737C95;  // Dimmed violet

    // State colors
    public static final int SUCCESS_GREEN      = 0xFFA9CE9E;
    public static final int WARNING_ORANGE     = 0xFFD4C38C;
    public static final int ERROR_RED          = 0xFFD5857E;
    public static final int ENERGY_ORANGE      = 0xFFC19B71;  // Forge orange

    // Text colors
    public static final int TEXT_WHITE         = 0xFFEDF0E9;  // Cold white
    public static final int TEXT_LIGHT         = 0xFFCBDAD3;  // Lavender light
    public static final int TEXT_MEDIUM        = 0xFF9CAAA9;  // Medium gray
    public static final int TEXT_DARK          = 0xFF77878A;  // Dark gray-blue
    public static final int TEXT_DISABLED      = 0xFF536264;  // Disabled text
    public static final int TEXT_WARM          = 0xFFE9C9A0;  // Warm light (for Forge)

    // Slot/Item colors
    public static final int SLOT_BG            = 0xFF1A2528;
    public static final int SLOT_BORDER        = 0xFF4A5D60;
    public static final int SLOT_HOVER         = 0xFF37494D;
    public static final int SLOT_INVALID       = 0xFF3A1A1A;

    // Progress bar colors
    public static final int PROGRESS_BG        = 0xFF0D1619;
    public static final int PROGRESS_FILL      = 0xFF85C8BC;
    public static final int PROGRESS_FILL_ALT  = 0xFFA5A6BC;
    public static final int ENERGY_FILL        = 0xFFC19B71;

    // Button states
    public static final int BTN_NORMAL         = 0xFF242D31;
    public static final int BTN_HOVER          = 0xFF37494D;
    public static final int BTN_PRESSED        = 0xFF182428;
    public static final int BTN_DISABLED       = 0xFF10171A;
    public static final int BTN_BORDER         = 0xFF4A5D60;
    public static final int BTN_BORDER_HOVER   = 0xFF85C8BC;
    public static final int BTN_TEXT           = 0xFFEDF0E9;
    public static final int BTN_TEXT_DISABLED  = 0xFF536264;

    // Tooltip colors
    public static final int TOOLTIP_BG         = 0xFF1A2528;
    public static final int TOOLTIP_BORDER     = 0xFF4A5D60;
    public static final int TOOLTIP_TEXT       = 0xFFEDF0E9;
    public static final int TOOLTIP_TEXT_SECONDARY = 0xFF9CAAA9;

    // Animation/Effect colors (with alpha)
    public static final int GLOW_CYAN          = 0x4085C8BC;  // 25% alpha cyan glow
    public static final int GLOW_VIOLET        = 0x40A5A6BC;  // 25% alpha violet glow
    public static final int GLOW_WHITE         = 0x30FFFFFF;  // 19% white glow

    // Tab/category colors
    public static final int TAB_ACTIVE         = 0xFF85C8BC;
    public static final int TAB_INACTIVE       = 0xFF242D31;
    public static final int TAB_HOVER          = 0xFF37494D;

    // Category header colors
    public static final int CAT_DATABASE       = 0xFF85C8BC;
    public static final int CAT_CRYSTALS       = 0xFFA5A6BC;
    public static final int CAT_RUNES          = 0xFFC19B71;
    public static final int CAT_CIVILIZATION   = 0xFFB4D5DB;
    public static final int CAT_TECHNOLOGY     = 0xFFA9CE9E;
    public static final int CAT_GATE           = 0xFFD5857E;

    // Locked/Unlocked states
    public static final int UNLOCKED           = 0xFFA9CE9E;
    public static final int LOCKED             = 0xFF77878A;
    public static final int LOCKED_BG          = 0xFF10171A;

    // Waveform colors
    public static final int WAVEFORM_BG        = 0xFF0D1619;
    public static final int WAVEFORM_LINE      = 0xFF85C8BC;
    public static final int WAVEFORM_PLAYHEAD  = 0xFFD5857E;

    // Subtitle colors
    public static final int SUBTITLE_BG        = 0x800D1215;  // 50% alpha dark
    public static final int SUBTITLE_TEXT      = 0xFFEDF0E9;
    public static final int SUBTITLE_CURRENT   = 0xFF85C8BC;
    public static final int SUBTITLE_UPCOMING  = 0xFF9CAAA9;
}