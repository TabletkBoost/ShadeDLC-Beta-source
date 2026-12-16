package dev.tabex.shadedlc.render.brand;

import dev.tabex.shadedlc.render.font.ShadeFontRenderer;
import dev.tabex.shadedlc.render.font.ShadeFontRenderer.FontFamily;
import dev.tabex.shadedlc.render.pipeline.GlassRenderEngine;
import dev.tabex.shadedlc.theme.ShadePalette;

public final class ShadeBrandRenderer {
    private ShadeBrandRenderer() {}

    /**
     * Renders the ShadeDLC eclipse icon at (x, y) with side length `size`.
     * @param separation 0.0 = both circles centered; 1.0 = full diagonal eclipse offset
     * @param alpha overall opacity [0..1]
     */
    public static void drawIcon(GlassRenderEngine gfx, float x, float y, float size, float separation, float alpha) {
        if (alpha <= 0.001f) return;

        float cornerRadius = size * 0.22f;
        int bg = ShadePalette.scaleAlpha(ShadePalette.ICON_BG, alpha);
        int border = ShadePalette.scaleAlpha(ShadePalette.STROKE_DEFAULT, alpha);
        gfx.drawRoundedRect(x, y, size, size, cornerRadius, bg, border, 1.0f);

        float cx = x + size * 0.5f;
        float cy = y + size * 0.5f;
        float circleRadius = size * 0.22f;
        float diagShift = size * 0.135f * separation;

        // 1. Top-left purple circle + soft bloom glow
        float pX = cx - diagShift;
        float pY = cy - diagShift;
        gfx.drawGlow(pX, pY, circleRadius * 2.1f, ShadePalette.scaleAlpha(ShadePalette.ACCENT_GLOW, alpha), 0.75f);
        gfx.drawCircle(pX, pY, circleRadius, ShadePalette.scaleAlpha(ShadePalette.ACCENT_START, alpha), 0, 0f);

        // 2. Bottom-right dark eclipse circle with crisp 1.2px white stroke
        float dX = cx + diagShift;
        float dY = cy + diagShift;
        float strokePx = size <= 16f ? 1.0f : 1.25f;
        gfx.drawCircle(
                dX, dY, circleRadius,
                ShadePalette.scaleAlpha(ShadePalette.ECLIPSE_FILL, alpha),
                ShadePalette.scaleAlpha(ShadePalette.ECLIPSE_STROKE, alpha),
                strokePx
        );
    }

    /**
     * Draws the [DLC] capsule badge in JetBrains Mono Medium.
     */
    public static float drawDlcBadge(
            GlassRenderEngine gfx,
            ShadeFontRenderer fonts,
            float x, float y,
            float height,
            float fontSize,
            float scale,
            float alpha
    ) {
        if (alpha <= 0.001f) return 0f;
        String label = "DLC";
        float textW = fonts.getStringWidth(FontFamily.JETBRAINS_MONO_MEDIUM, label, fontSize);
        float padX = 5.5f;
        float badgeW = textW + padX * 2f;

        float scaledW = badgeW * scale;
        float scaledH = height * scale;
        float drawX = x + (badgeW - scaledW) * 0.5f;
        float drawY = y + (height - scaledH) * 0.5f;

        gfx.drawRoundedRect(
                drawX, drawY, scaledW, scaledH, 4.0f * scale,
                ShadePalette.scaleAlpha(ShadePalette.BADGE_BG, alpha),
                ShadePalette.scaleAlpha(ShadePalette.STROKE_SUBTLE, alpha),
                1.0f
        );

        float textY = drawY + (scaledH - fonts.getLineHeight(FontFamily.JETBRAINS_MONO_MEDIUM, fontSize * scale)) * 0.5f;
        fonts.drawString(
                FontFamily.JETBRAINS_MONO_MEDIUM,
                label,
                drawX + padX * scale,
                textY,
                fontSize * scale,
                ShadePalette.scaleAlpha(ShadePalette.TEXT_SECONDARY, alpha)
        );
        return badgeW;
    }
}