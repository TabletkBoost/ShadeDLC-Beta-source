package dev.tabex.shadedlc.ui.hud;

import dev.tabex.shadedlc.render.brand.ShadeBrandRenderer;
import dev.tabex.shadedlc.render.font.ShadeFontRenderer;
import dev.tabex.shadedlc.render.font.ShadeFontRenderer.FontFamily;
import dev.tabex.shadedlc.render.pipeline.GlassRenderEngine;
import dev.tabex.shadedlc.theme.ShadePalette;

/** Compact segmented ShadeDLC watermark. */
public final class WatermarkHud {

    private float x = 10f;
    private float y = 10f;

    public void setPosition(float x, float y) {
        this.x = x;
        this.y = y;
    }

    public void render(GlassRenderEngine gfx, ShadeFontRenderer fonts, int fps, int pingMs) {
        final float height = 30f;
        final float radius = 9f;
        final float pad = 8f;
        final float iconSize = 18f;
        final float titleSize = 12f;
        final float labelSize = 6.5f;
        final float valueSize = 10f;

        String brandName = "Shade";
        String fpsValue = Integer.toString(Math.max(0, fps));
        String pingValue = Integer.toString(Math.max(0, pingMs));
        float brandW = fonts.getStringWidth(FontFamily.PLUS_JAKARTA_SEMIBOLD, brandName, titleSize);
        float badgeW = fonts.getStringWidth(FontFamily.JETBRAINS_MONO_MEDIUM, "DLC", 8f) + 11f;
        float statW = Math.max(34f,
                fonts.getStringWidth(FontFamily.JETBRAINS_MONO_MEDIUM, "9999", valueSize) + 12f);
        float gap = 6f;
        float dividerPad = 8f;
        float brandWTotal = iconSize + 6f + brandW + 6f + badgeW;
        float totalW = pad + brandWTotal + dividerPad + 1f + dividerPad
                + statW + gap + statW + pad;

        gfx.drawGlassPanel(
                x, y, totalW, height, radius, 13f,
                ShadePalette.HUD_PANEL_BG,
                ShadePalette.STROKE_DEFAULT
        );

        // A restrained lavender rail gives the mark a recognizable edge.
        gfx.drawRoundedRect(
                x + 1.5f, y + 7f, 2f, height - 14f, 1f,
                ShadePalette.ACCENT_START, 0, 0f
        );

        float cursorX = x + pad;
        float centerY = y + height * 0.5f;
        ShadeBrandRenderer.drawIcon(
                gfx, cursorX, centerY - iconSize * 0.5f,
                iconSize, 1f, 1f
        );
        cursorX += iconSize + 6f;

        float titleY = centerY
                - fonts.getLineHeight(FontFamily.PLUS_JAKARTA_SEMIBOLD, titleSize) * 0.5f;
        fonts.drawString(
                FontFamily.PLUS_JAKARTA_SEMIBOLD, brandName,
                cursorX, titleY, titleSize, ShadePalette.TEXT_PRIMARY
        );
        cursorX += brandW + 6f;

        float badgeH = 14f;
        float actualBadgeW = ShadeBrandRenderer.drawDlcBadge(
                gfx, fonts, cursorX, centerY - badgeH * 0.5f,
                badgeH, 8f, 1f, 1f
        );
        cursorX += actualBadgeW + dividerPad;

        gfx.drawRoundedRect(
                cursorX, centerY - 7f, 1f, 14f, 0f,
                ShadePalette.STROKE_DIVIDER, 0, 0f
        );
        cursorX += 1f + dividerPad;

        drawStat(gfx, fonts, cursorX, y + 5f, statW, 20f,
                "FPS", fpsValue, labelSize, valueSize);
        cursorX += statW + gap;
        drawStat(gfx, fonts, cursorX, y + 5f, statW, 20f,
                "PING", pingValue + " ms", labelSize, valueSize);
    }

    private static void drawStat(
            GlassRenderEngine gfx,
            ShadeFontRenderer fonts,
            float x, float y, float width, float height,
            String label, String value,
            float labelSize, float valueSize
    ) {
        gfx.drawRoundedRect(
                x, y, width, height, 5f,
                ShadePalette.scaleAlpha(ShadePalette.CARD_BG, 0.88f),
                ShadePalette.scaleAlpha(ShadePalette.STROKE_SUBTLE, 0.9f),
                0.75f
        );
        fonts.drawString(
                FontFamily.JETBRAINS_MONO_MEDIUM, label,
                x + 6f, y + 2f, labelSize,
                ShadePalette.TEXT_SECONDARY
        );
        fonts.drawString(
                FontFamily.JETBRAINS_MONO_MEDIUM, value,
                x + 6f, y + 9f, valueSize,
                ShadePalette.TEXT_PRIMARY
        );
    }
}
