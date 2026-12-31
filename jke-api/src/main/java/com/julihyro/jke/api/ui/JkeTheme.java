package com.julihyro.jke.api.ui;

/**
 * Default color palette for JKE code-drawn UIs.
 * Matches classic Minecraft container styling while keeping JKE's signature recessed gold energy bar.
 */
public final class JkeTheme {
    // Classic Minecraft container base colors
    public static final int VANILLA_BG           = 0xFFC6C6C6;
    public static final int VANILLA_OUTER_BORDER = 0xFF000000;
    public static final int VANILLA_HIGHLIGHT    = 0xFFFFFFFF;
    public static final int VANILLA_SHADOW       = 0xFF555555;
    public static final int VANILLA_SLOT_SHADOW  = 0xFF373737;
    public static final int VANILLA_SLOT_CORNER  = 0xFF8B8B8B;
    public static final int VANILLA_SLOT_BG      = 0xFF8B8B8B;
    public static final int VANILLA_DIVIDER      = 0xFF9E9E9E;

    // Readable text colors on vanilla #C6C6C6 surfaces
    public static final int TEXT_PRIMARY         = 0xFF404040;
    public static final int TEXT_SECONDARY       = 0xFF606060;
    public static final int TEXT_ON_DARK         = 0xFFF4EFE6;
    public static final int TEXT_MUTED_ON_DARK   = 0xFFB8B0A4;
    public static final int ACCENT_GOLD          = 0xFFE2C27A;
    public static final int ACCENT_GOLD_DARK     = 0xFF7A5610;

    // High-contrast IO port colors (world overlays & GUI text)
    public static final int PORT_INPUT           = 0xFF3B82F6;
    public static final int PORT_INPUT_LIGHT     = 0xFF60A5FA;
    public static final int PORT_INPUT_TEXT      = 0xFF1B6AC9;
    public static final int PORT_OUTPUT          = 0xFFF97316;
    public static final int PORT_OUTPUT_LIGHT    = 0xFFFB923C;
    public static final int PORT_OUTPUT_TEXT     = 0xFFC45A11;

    // Recessed energy bar (slot-matched 3D bevel + gold/brass fill)
    public static final int BAR_BG               = 0xFF1E1E1E;
    public static final int BAR_START            = 0xFF9E7322;
    public static final int BAR_MID              = 0xFFD4A53C;
    public static final int BAR_END              = 0xFFF2D27A;
    public static final int BAR_GLOSS            = 0x50FFF6D1;
    public static final int BAR_TICK             = 0x40000000;

    // List / panel accents
    public static final int PANEL_INNER          = 0xFF8B8B8B;
    public static final int LIST_ROW_HOVER       = 0xFFA5A5A5;
    public static final int LIST_ROW_SELECTED    = 0xFF6D6D6D;
    public static final int BORDER_BRASS         = 0xFFC9A45C;
    public static final int BORDER_DIM           = 0xFF555555;
    public static final int BUTTON_BG            = 0xFFC6C6C6;
    public static final int BUTTON_HOVER         = 0xFFD6D6D6;
    public static final int BUTTON_ACTIVE        = 0xFF8C7438;
    public static final int TAB_INACTIVE_BG      = 0xFF8B8B8B;
    public static final int TAB_ACTIVE_BG        = 0xFFC6C6C6;
    public static final int SLOT_BG              = 0xFF8B8B8B;
    public static final int OVERLAY_SCRIM        = 0x90000000;

    // Legacy dark palette aliases kept for addon compatibility
    public static final int PANEL_BG_TOP         = VANILLA_BG;
    public static final int PANEL_BG_BOTTOM      = VANILLA_BG;

    private JkeTheme() {}
}
