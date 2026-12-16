package dev.tabex.shadedlc.ui.intro;

import dev.tabex.shadedlc.render.anim.Easing;
import dev.tabex.shadedlc.render.brand.ShadeBrandRenderer;
import dev.tabex.shadedlc.render.font.ShadeFontRenderer;
import dev.tabex.shadedlc.render.font.ShadeFontRenderer.FontFamily;
import dev.tabex.shadedlc.render.pipeline.GlassRenderEngine;
import dev.tabex.shadedlc.theme.ShadePalette;

public final class IntroOverlay {

    private static final float TOTAL_DURATION = 1.40f;
    private static final float HOLD_TAIL      = 0.35f; // Smooth fade-out after 1.40s
    private static final int   PARTICLE_COUNT = 22;

    private final float[] angles = new float[PARTICLE_COUNT];
    private final float[] startRadii = new float[PARTICLE_COUNT];
    private final float[] sizes = new float[PARTICLE_COUNT];

    private float elapsed = 0f;
    private boolean finished = false;

    public IntroOverlay() {
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            float t = (float) i / PARTICLE_COUNT;
            angles[i] = (float) (t * Math.PI * 2.0 + Math.sin(i * 3.17) * 0.35);
            startRadii[i] = 16f + (i % 5) * 4.5f;
            sizes[i] = 0.8f + (i % 3) * 0.2f; // 0.8 - 1.2 px
        }
    }

    public void reset() {
        elapsed = 0f;
        finished = false;
    }

    public boolean isFinished() {
        return finished;
    }

    public void render(GlassRenderEngine gfx, ShadeFontRenderer fonts, int screenW, int screenH, float deltaSeconds) {
        if (finished) return;
        elapsed += Math.max(0f, Math.min(deltaSeconds, 0.05f));

        if (elapsed >= TOTAL_DURATION + HOLD_TAIL) {
            finished = true;
            return;
        }

        // Global fade-out after 1.40s
        float globalFade = elapsed <= TOTAL_DURATION
                ? 1f
                : 1f - Easing.easeOutCubic((elapsed - TOTAL_DURATION) / HOLD_TAIL);

        // Backdrop dimming (#0D0F14)
        gfx.drawGlassPanel(
                0f, 0f, screenW, screenH, 0f, 18f * globalFade,
                ShadePalette.withAlpha(ShadePalette.PANEL_BG_HEX, 0.88f * globalFade),
                0
        );

        // Phase 1 (0.00 - 0.35s): Center icon appears (alpha 0->1, scale 0.9->1.0)
        float p1 = Easing.easeOutCubic(Easing.segmentProgress(elapsed, 0.00f, 0.35f));
        // Phase 2 (0.35 - 0.95s): Icon shifts left, eclipse circles separate, "Shade" slides out
        float p2 = Easing.easeOutCubic(Easing.segmentProgress(elapsed, 0.35f, 0.95f));
        // Phase 3 (0.85 - 1.40s): "DLC" badge reveals (alpha 0->1, scale 0.92->1.0) + converging particles
        float p3 = Easing.easeOutCubic(Easing.segmentProgress(elapsed, 0.85f, 1.40f));

        float iconSize = 40f;
        float titleFontSize = 24f;
        float badgeFontSize = 11f;
        float gapIconTitle = 11f;
        float gapTitleBadge = 7f;

        float shadeTextW = fonts.getStringWidth(FontFamily.PLUS_JAKARTA_SEMIBOLD, "Shade", titleFontSize);
        float badgeW = fonts.getStringWidth(FontFamily.JETBRAINS_MONO_MEDIUM, "DLC", badgeFontSize) + 11f;
        float fullLogoW = iconSize + gapIconTitle + shadeTextW + gapTitleBadge + badgeW;

        float centerX = screenW * 0.5f;
        float centerY = screenH * 0.5f;

        // Icon moves from centered (centerX - iconSize/2) to final left anchor
        float startIconX = centerX - iconSize * 0.5f;
        float finalIconX = centerX - fullLogoW * 0.5f;
        float currentIconX = startIconX + (finalIconX - startIconX) * p2;

        float iconScale = 0.90f + 0.10f * p1;
        float drawIconSize = iconSize * iconScale;
        float drawIconX = currentIconX + (iconSize - drawIconSize) * 0.5f;
        float drawIconY = centerY - drawIconSize * 0.5f;

        // Clip "Shade" to the right edge of the icon so it emerges cleanly from behind the icon
        float titleFinalX = finalIconX + iconSize + gapIconTitle;
        float titleSlideOffset = -18f * (1f - p2);
        float titleY = centerY - fonts.getLineHeight(FontFamily.PLUS_JAKARTA_SEMIBOLD, titleFontSize) * 0.5f;

        gfx.pushScissor(currentIconX + iconSize * 0.85f, centerY - 30f, fullLogoW + 40f, 60f);
        fonts.drawString(
                FontFamily.PLUS_JAKARTA_SEMIBOLD,
                "Shade",
                titleFinalX + titleSlideOffset,
                titleY,
                titleFontSize,
                ShadePalette.scaleAlpha(ShadePalette.TEXT_PRIMARY, p2 * globalFade)
        );
        gfx.popScissor();

        // Draw icon on top of the left edge of the emerging text
        ShadeBrandRenderer.drawIcon(gfx, drawIconX, drawIconY, drawIconSize, p2, p1 * globalFade);

        // Phase 3: DLC badge + converging #A5B4FC particles
        float badgeX = titleFinalX + shadeTextW + gapTitleBadge;
        float badgeH = 19f;
        float badgeY = centerY - badgeH * 0.5f;
        float badgeScale = 0.92f + 0.08f * p3;

        ShadeBrandRenderer.drawDlcBadge(
                gfx, fonts, badgeX, badgeY, badgeH, badgeFontSize, badgeScale, p3 * globalFade
        );

        if (p3 > 0f && p3 < 1f) {
            float badgeCenterX = badgeX + badgeW * 0.5f;
            float badgeCenterY = centerY;
            float particleAlpha = (float) Math.sin(p3 * Math.PI) * 0.85f * globalFade;

            for (int i = 0; i < PARTICLE_COUNT; i++) {
                float r = startRadii[i] * (1f - p3);
                float theta = angles[i] + p3 * 0.9f;
                float px = badgeCenterX + (float) Math.cos(theta) * r;
                float py = badgeCenterY + (float) Math.sin(theta) * r;
                gfx.drawCircle(
                        px, py, sizes[i],
                        ShadePalette.scaleAlpha(ShadePalette.PARTICLE_TINT, particleAlpha),
                        0, 0f
                );
            }
        }
    }
}