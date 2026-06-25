package com.voidbank.void_bank.client.theme;

/**
 * Create-mod-inspired color palette for Void Bank GUI.
 * Uses brass/copper/andesite tones: warm industrial palette
 * instead of blue-purple tech colors.
 */
public final class CreateColors {
    private CreateColors() {}

    // ── Backgrounds (Create-style dark, warm charcoal) ─────────
    public static final int WINDOW_BG      = 0xFF1C1C26;
    public static final int WINDOW_BG_TOP  = 0xFF262636;
    public static final int PANEL           = 0xFF2A2A3A;
    public static final int PANEL_BORDER   = 0xFF4A4C5E;
    public static final int CARD            = 0xFF22222E;
    public static final int CARD_ALT        = 0xFF282838;
    public static final int OVERLAY_DROP    = 0xCC080810;
    public static final int OVERLAY_PANEL   = 0xFF2A2A3A;
    public static final int OVERLAY_HEADER  = 0xFF4A4430;
    public static final int TAB_BG          = 0xFF161622;
    public static final int TAB_ACTIVE      = 0xFF363648;

    // ── Text (warm industrial parchment/cream tones) ───────────
    public static final int TEXT_PRIMARY    = 0xDED5C4;
    public static final int TEXT_SECONDARY  = 0x9E9880;
    public static final int TEXT_ACCENT     = 0xD4A44A;
    public static final int TEXT_HIGHLIGHT  = 0xE8D080;
    public static final int TEXT_ERROR      = 0xD44A4A;
    public static final int TEXT_SUCCESS    = 0x6AAA6A;
    public static final int TEXT_WARNING    = 0xCC9040;
    public static final int TEXT_BRIGHT     = 0xF0ECD8;
    public static final int TEXT_MUTED      = 0x686A7C;
    public static final int TEXT_TITLE      = 0xD4A44A;

    // ── Widget States (mechanical button feel) ────────────────
    public static final int BTN_IDLE        = 0xFF38384A;
    public static final int BTN_HOVER       = 0xFF48485E;
    public static final int BTN_ACTIVE      = 0xFF585A6E;
    public static final int BTN_PRESSED     = 0xFF28283A;
    public static final int BTN_DISABLED    = 0xFF1C1C2A;
    public static final int BTN_ACCENT      = 0xFF584A30;

    // ── Slider (mechanical brass track) ───────────────────────
    public static final int SLIDER_TRACK    = 0xFF181826;
    public static final int SLIDER_FILL     = 0xFF8A6830;
    public static final int SLIDER_KNOB     = 0xFFD4A44A;
    public static final int SLIDER_KNOB_HOV = 0xFFE8C060;

    // ── Dividers / borders ───────────────────────────────────
    public static final int DIVIDER         = 0xFF3A3A4E;
    public static final int BORDER_LIGHT    = 0xFF5A5C70;
    public static final int BORDER_DARK     = 0xFF1A1A28;

    // ── Scroll fade ──────────────────────────────────────────
    public static final int SCROLL_FADE     = 0xAA000000;

    // ── Penalty ──────────────────────────────────────────────
    public static final int PENALTY_LIGHT   = 0xDDA0A0C0;
    public static final int PENALTY_MEDIUM  = 0xDDE0B080;
    public static final int PENALTY_HEAVY   = 0xDDE04040;

    // ── Helpers ──────────────────────────────────────────────
    public static int lerpColor(int a, int b, float t) {
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        int r = (int)(ar + (br - ar) * t);
        int g = (int)(ag + (bg - ag) * t);
        int bl = (int)(ab + (bb - ab) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }
}
