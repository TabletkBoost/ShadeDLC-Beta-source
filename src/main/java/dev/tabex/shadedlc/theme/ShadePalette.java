package dev.tabex.shadedlc.theme;

public final class ShadePalette {
    private ShadePalette() {}

    // Base surfaces
    public static final int PANEL_BG_HEX         = 0x0D0F14; // #0D0F14
    public static final int SECONDARY_BG_HEX     = 0x161922; // #161922
    public static final int ICON_SURFACE_HEX     = 0x13161E; // #13161E

    // Ready-to-use ARGB colors
    public static final int HUD_PANEL_BG         = withAlpha(PANEL_BG_HEX, 0.80f);
    public static final int CARD_BG              = withAlpha(SECONDARY_BG_HEX, 0.90f);
    public static final int BADGE_BG             = withAlpha(SECONDARY_BG_HEX, 0.95f);
    public static final int ICON_BG              = withAlpha(ICON_SURFACE_HEX, 0.85f);

    // Strokes (1px)
    public static final int STROKE_SUBTLE        = withAlpha(0xFFFFFF, 0.08f);
    public static final int STROKE_DEFAULT       = withAlpha(0xFFFFFF, 0.10f);
    public static final int STROKE_DIVIDER       = withAlpha(0xFFFFFF, 0.12f);

    // Typography
    public static final int TEXT_PRIMARY         = 0xFFF3F4F6; // #F3F4F6
    public static final int TEXT_SECONDARY       = 0xFF8B92A5; // #8B92A5

    // Accent & Glow
    public static final int ACCENT_START         = 0xFF9B7BFF; // #9B7BFF Lavender
    public static final int ACCENT_END           = 0xFFA88BFA; // #A88BFA Soft lavender
    public static final int ACCENT_GLOW          = withAlpha(0x9B7BFF, 0.38f);
    public static final int PARTICLE_TINT        = 0xFFD8CCFF; // #D8CCFF

    // Eclipse second circle
    public static final int ECLIPSE_FILL         = withAlpha(PANEL_BG_HEX, 0.75f);
    public static final int ECLIPSE_STROKE       = withAlpha(0xFFFFFF, 0.35f);

    public static int withAlpha(int rgbOrArgb, float alpha) {
        int a = Math.max(0, Math.min(255, Math.round(alpha * 255f)));
        return (a << 24) | (rgbOrArgb & 0x00FFFFFF);
    }

    public static int scaleAlpha(int argb, float factor) {
        int origA = (argb >>> 24) & 0xFF;
        int nextA = Math.max(0, Math.min(255, Math.round(origA * factor)));
        return (nextA << 24) | (argb & 0x00FFFFFF);
    }

    public static int lerpColor(int c1, int c2, float t) {
        float k = Math.max(0f, Math.min(1f, t));
        int a1 = (c1 >>> 24) & 0xFF, r1 = (c1 >>> 16) & 0xFF, g1 = (c1 >>> 8) & 0xFF, b1 = c1 & 0xFF;
        int a2 = (c2 >>> 24) & 0xFF, r2 = (c2 >>> 16) & 0xFF, g2 = (c2 >>> 8) & 0xFF, b2 = c2 & 0xFF;
        int a = Math.round(a1 + (a2 - a1) * k);
        int r = Math.round(r1 + (r2 - r1) * k);
        int g = Math.round(g1 + (g2 - g1) * k);
        int b = Math.round(b1 + (b2 - b1) * k);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}