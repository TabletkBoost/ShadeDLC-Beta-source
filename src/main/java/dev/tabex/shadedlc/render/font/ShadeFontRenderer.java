package dev.tabex.shadedlc.render.font;

public interface ShadeFontRenderer {
    enum FontFamily {
        PLUS_JAKARTA_SEMIBOLD, // Geometric grotesque: Shade, module titles, headers
        PLUS_JAKARTA_MEDIUM,   // Geometric grotesque: descriptions, labels
        JETBRAINS_MONO_MEDIUM  // Monospace tabular: DLC badge, FPS, PING, keybinds
    }

    void drawString(FontFamily family, String text, float x, float y, float sizePx, int argb);

    float getStringWidth(FontFamily family, String text, float sizePx);

    float getLineHeight(FontFamily family, float sizePx);
}