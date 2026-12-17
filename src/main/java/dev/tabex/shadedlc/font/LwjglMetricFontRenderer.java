package dev.tabex.shadedlc.render.font;

import dev.tabex.shadedlc.render.pipeline.GlassRenderEngine;
import dev.tabex.shadedlc.render.pipeline.GlassRenderEngine.PassType;
import java.util.Locale;
import net.minecraft.client.Minecraft;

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
        if (backend != null) {
            backend.executeTextCommand(text, x, y, sizePx, argb);
        }
    }

    @Override
    public float getStringWidth(FontFamily family, String text, float sizePx) {
        if (text == null || text.isEmpty() || sizePx <= 0f) return 0f;
        return Minecraft.getInstance().font.width(text) * (sizePx / 9.0f);
    }

    @Override
    public float getLineHeight(FontFamily family, float sizePx) {
        if (sizePx <= 0f) return 0f;
        return Minecraft.getInstance().font.lineHeight * (sizePx / 9.0f);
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