package dev.tabex.shadedlc.ui.hud;

import dev.tabex.shadedlc.render.brand.ShadeBrandRenderer;
import dev.tabex.shadedlc.render.font.ShadeFontRenderer;
import dev.tabex.shadedlc.render.font.ShadeFontRenderer.FontFamily;
import dev.tabex.shadedlc.render.pipeline.GlassRenderEngine;
import dev.tabex.shadedlc.theme.ShadePalette;

public final class WatermarkHud {

    private float x = 10f;
    private float y = 10f;

    public void setPosition(float x, float y) {
        this.x = x;
        this.y = y;
    }

    public void render(GlassRenderEngine gfx, ShadeFontRenderer fonts, int fps, int pingMs) {
        final float height = 24f;
        final float radius = 7f;
        final float padLeft = 6f;
        final float padRight = 8f;
        final float iconSize = 15f;
        final float titleSize = 12.5f;
        final float monoSize = 11f;

        String brandName = "Shade";
        String fpsNum = Integer.toString(Math.max(0, fps));
        String fpsUnit = " fps";
        String pingNum = Integer.toString(Math.max(0, pingMs));
        String pingUnit = " ms";

        float brandW = fonts.getStringWidth(FontFamily.PLUS_JAKARTA_SEMIBOLD, brandName, titleSize);
        float badgeW = fonts.getStringWidth(FontFamily.JETBRAINS_MONO_MEDIUM, "DLC", 9.5f) + 9f;
        float fpsNumW = fonts.getStringWidth(FontFamily.JETBRAINS_MONO_MEDIUM, fpsNum, monoSize);
        float fpsUnitW = fonts.getStringWidth(FontFamily.JETBRAINS_MONO_MEDIUM, fpsUnit, monoSize);
        float pingNumW = fonts.getStringWidth(FontFamily.JETBRAINS_MONO_MEDIUM, pingNum, monoSize);
        float pingUnitW = fonts.getStringWidth(FontFamily.JETBRAINS_MONO_MEDIUM, pingUnit, monoSize);

        float gap = 6f;
        float divPad = 7f;
        float totalW = padLeft
                + iconSize + 5f
                + brandW + 5f
                + badgeW + divPad
                + 1f + divPad
                + fpsNumW + fpsUnitW + divPad
                + 1f + divPad
                + pingNumW + pingUnitW
                + padRight;

        // Main glass container (#0D0F14 @ 0.80 + blur + 1px #FFFFFF @ 0.08 stroke)
        gfx.drawGlassPanel(
                x, y, totalW, height, radius, 12f,
                ShadePalette.HUD_PANEL_BG,
                ShadePalette.STROKE_SUBTLE
        );

        // Bottom 1.5px accent gradient line (#6366F1 -> #8B5CF6) clipped cleanly inside panel radius
        gfx.pushScissor(x, y, totalW, height);
        gfx.drawGradientRect(
                x, y + height - 1.5f, totalW, 1.5f, 0f,
                ShadePalette.ACCENT_START,
                ShadePalette.ACCENT_END
        );
        gfx.popScissor();

        float cursorX = x + padLeft;
        float centerY = y + height * 0.5f;

        // 1. Mini-icon 15x15px
        ShadeBrandRenderer.drawIcon(gfx, cursorX, centerY - iconSize * 0.5f, iconSize, 1.0f, 1.0f);
        cursorX += iconSize + 5f;

        // 2. "Shade"
        float titleY = centerY - fonts.getLineHeight(FontFamily.PLUS_JAKARTA_SEMIBOLD, titleSize) * 0.5f;
        fonts.drawString(FontFamily.PLUS_JAKARTA_SEMIBOLD, brandName, cursorX, titleY, titleSize, ShadePalette.TEXT_PRIMARY);
        cursorX += brandW + 5f;

        // 3. [DLC] capsule badge
        float badgeH = 15f;
        float drawnBadgeW = ShadeBrandRenderer.drawDlcBadge(
                gfx, fonts, cursorX, centerY - badgeH * 0.5f, badgeH, 9.5f, 1.0f, 1.0f
        );
        cursorX += drawnBadgeW + divPad;

        // 4. Divider 1px (#FFFFFF alpha 0.12)
        float divH = 12f;
        gfx.drawRoundedRect(cursorX, centerY - divH * 0.5f, 1f, divH, 0f, ShadePalette.STROKE_DIVIDER, 0, 0f);
        cursorX += 1f + divPad;

        // 5. <FPS> fps (tabular monospace)
        float monoY = centerY - fonts.getLineHeight(FontFamily.JETBRAINS_MONO_MEDIUM, monoSize) * 0.5f;
        fonts.drawString(FontFamily.JETBRAINS_MONO_MEDIUM, fpsNum, cursorX, monoY, monoSize, ShadePalette.TEXT_PRIMARY);
        cursorX += fpsNumW;
        fonts.drawString(FontFamily.JETBRAINS_MONO_MEDIUM, fpsUnit, cursorX, monoY, monoSize, ShadePalette.TEXT_SECONDARY);
        cursorX += fpsUnitW + divPad;

        // 6. Divider 1px
        gfx.drawRoundedRect(cursorX, centerY - divH * 0.5f, 1f, divH, 0f, ShadePalette.STROKE_DIVIDER, 0, 0f);
        cursorX += 1f + divPad;

        // 7. <PING> ms
        fonts.drawString(FontFamily.JETBRAINS_MONO_MEDIUM, pingNum, cursorX, monoY, monoSize, ShadePalette.TEXT_PRIMARY);
        cursorX += pingNumW;
        fonts.drawString(FontFamily.JETBRAINS_MONO_MEDIUM, pingUnit, cursorX, monoY, monoSize, ShadePalette.TEXT_SECONDARY);
    }
}