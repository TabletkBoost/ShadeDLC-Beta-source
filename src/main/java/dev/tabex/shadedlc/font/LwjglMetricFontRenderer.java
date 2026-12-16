package dev.tabex.shadedlc.render.font;

import dev.tabex.shadedlc.render.pipeline.GlassRenderEngine;
import dev.tabex.shadedlc.render.pipeline.GlassRenderEngine.PassType;
import java.util.Locale;

public final class LwjglMetricFontRenderer implements ShadeFontRenderer {

    @FunctionalInterface
    public interface TextDrawSink {
        void onDrawText(FontFamily family, String text, float x, float y, float sizePx, int argb);
    }

    private final GlassRenderEngine.ShaderCommandBackend backend;
    private final TextDrawSink textSink;

    public LwjglMetricFontRenderer(GlassRenderEngine.ShaderCommandBackend backend, TextDrawSink textSink) {
        this.backend = backend;
        this.textSink = textSink;
    }

    @Override
    public void drawString(FontFamily family, String text, float x, float y, float sizePx, int argb) {
        if (text == null || text.isEmpty() || sizePx <= 0f) return;
        if (textSink != null) {
            textSink.onDrawText(family, text, x, y, sizePx, argb);
            return;
        }
        // Fallback geometric glyph-block submission without vanilla textures
        float cursorX = x;
        float h = getLineHeight(family, sizePx);
        float baselineY = y + h * 0.25f;
        float glyphH = Math.max(2f, h * 0.55f);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            float gw = charWidth(family, c, sizePx);
            if (!Character.isWhitespace(c) && backend != null) {
                float w = Math.max(1.5f, gw * 0.72f);
                backend.execute2DCommand(
                        PassType.SDF_ROUNDED_RECT,
                        cursorX, baselineY, w, glyphH,
                        Math.min(1.5f, w * 0.35f), 0f,
                        argb, argb, 0, 0f
                );
            }
            cursorX += gw;
        }
    }

    @Override
    public float getStringWidth(FontFamily family, String text, float sizePx) {
        if (text == null || text.isEmpty() || sizePx <= 0f) return 0f;
        float sum = 0f;
        for (int i = 0; i < text.length(); i++) {
            sum += charWidth(family, text.charAt(i), sizePx);
        }
        return sum;
    }

    @Override
    public float getLineHeight(FontFamily family, float sizePx) {
        if (sizePx <= 0f) return 0f;
        float factor = (family == FontFamily.JETBRAINS_MONO_MEDIUM) ? 1.24f : 1.20f;
        return sizePx * factor;
    }

    private static float charWidth(FontFamily family, char c, float sizePx) {
        if (family == FontFamily.JETBRAINS_MONO_MEDIUM) {
            return sizePx * 0.60f;
        }
        if (c == ' ') {
            return sizePx * 0.28f;
        }
        char upper = Character.toUpperCase(c);
        return switch (upper) {
            case 'I', 'L', '1', '.', ',', ':', ';', '!', '|' -> sizePx * 0.32f;
            case 'W', 'M', '@', '%' -> sizePx * 0.78f;
            case 'T', 'J', 'F', '7', '/' -> sizePx * 0.48f;
            default -> (family == FontFamily.PLUS_JAKARTA_SEMIBOLD) ? sizePx * 0.56f : sizePx * 0.52f;
        };
    }

    public static String formatDebugTag(FontFamily family, String text) {
        return family.name().toLowerCase(Locale.ROOT) + ":" + text;
    }
}