package dev.tabex.shadedlc.render.intro;

import dev.tabex.shadedlc.render.font.ShadeFontRenderer;
import dev.tabex.shadedlc.render.font.ShadeFontRenderer.FontFamily;
import dev.tabex.shadedlc.render.math.EasingMath;
import dev.tabex.shadedlc.render.particle.MicroParticleSystem;
import dev.tabex.shadedlc.render.pipeline.GlassRenderEngine;
import dev.tabex.shadedlc.theme.ShadePalette;
import org.lwjgl.opengl.GL11;

public final class ShadeIntroRenderer {
    public static final float TOTAL_DURATION_SEC = 1.40f;

    private static final float BASE_ICON_SIZE = 56.0f;
    private static final float GAP_ICON_TO_SHADE = 16.0f;
    private static final float GAP_SHADE_TO_DLC = 10.0f;
    private static final float SHADE_FONT_SIZE = 28.0f;
    private static final float DLC_FONT_SIZE = 11.5f;
    private static final float DLC_PAD_X = 7.0f;
    private static final float DLC_HEIGHT = 20.0f;

    private final MicroParticleSystem particles = new MicroParticleSystem();
    private float elapsed = 0.0f;
    private boolean playing = true;

    public void restart() {
        elapsed = 0.0f;
        playing = true;
        particles.reset();
    }

    public boolean isFinished() {
        return elapsed >= TOTAL_DURATION_SEC;
    }

    public float elapsedSeconds() {
        return elapsed;
    }

    public void update(float deltaTimeSec) {
        if (!playing) return;
        float dt = Math.max(0.0f, Math.min(deltaTimeSec, 0.1f));
        elapsed = Math.min(TOTAL_DURATION_SEC, elapsed + dt);
        if (elapsed >= 0.85f) {
            particles.trigger();
            particles.update(dt);
        }
    }

    public void render(
            GlassRenderEngine gfx,
            ShadeFontRenderer fontShade,
            ShadeFontRenderer fontMono,
            float logicalW,
            float logicalH,
            int fbW,
            int fbH,
            float masterAlpha
    ) {
        if (masterAlpha <= 0.001f || gfx == null || fontShade == null || fontMono == null) return;

        float shadeW = fontShade.getStringWidth(FontFamily.PLUS_JAKARTA_SEMIBOLD, "Shade", SHADE_FONT_SIZE);
        float dlcTextW = fontMono.getStringWidth(FontFamily.JETBRAINS_MONO_MEDIUM, "DLC", DLC_FONT_SIZE);
        float badgeW = dlcTextW + DLC_PAD_X * 2.0f;
        float textBlockW = GAP_ICON_TO_SHADE + shadeW + GAP_SHADE_TO_DLC + badgeW;

        // Phase 1 (0.00 - 0.35s): centered icon appearance (alpha 0->1, scale 0.90->1.00)
        float p1 = EasingMath.easeOutCubic(EasingMath.phaseProgress(elapsed, 0.00f, 0.35f));
        float iconAlpha = p1 * masterAlpha;
        float iconScale = EasingMath.lerp(0.90f, 1.00f, p1);

        // Phase 2 (0.35 - 0.95s): shift icon left, separate eclipse circles, slide out "Shade"
        float p2 = EasingMath.easeOutCubic(EasingMath.phaseProgress(elapsed, 0.35f, 0.95f));
        float iconCenterX = logicalW * 0.5f - (textBlockW * 0.5f) * p2;
        float iconCenterY = logicalH * 0.5f;
        float scaledIconSize = BASE_ICON_SIZE * iconScale;
        float iconRightX = iconCenterX + scaledIconSize * 0.5f;

        // Phase 3 (0.85 - 1.40s): reveal DLC badge + converging particles
        float p3Raw = EasingMath.phaseProgress(elapsed, 0.85f, 1.40f);
        float p3 = EasingMath.easeOutCubic(p3Raw);
        float badgeAlpha = p3 * masterAlpha;
        float badgeScale = EasingMath.lerp(0.92f, 1.00f, p3);

        // 1. "Shade" text clipped along the right edge of the icon
        if (p2 > 0.001f) {
            float shadeStartX = iconRightX - shadeW;
            float shadeEndX = iconRightX + GAP_ICON_TO_SHADE;
            float shadeX = EasingMath.lerp(shadeStartX, shadeEndX, p2);
            float shadeY = iconCenterY - fontShade.getLineHeight(FontFamily.PLUS_JAKARTA_SEMIBOLD, SHADE_FONT_SIZE) * 0.5f;

            float dpiX = fbW / Math.max(logicalW, 1.0f);
            int scissorX = Math.max(0, (int) Math.floor(iconRightX * dpiX));
            int scissorW = Math.max(0, fbW - scissorX);

            int textColor = ShadePalette.scaleAlpha(ShadePalette.TEXT_PRIMARY, p2 * masterAlpha);
            if (scissorW > 0 && fbH > 0) {
                drawWithScissor(scissorX, 0, scissorW, fbH, () -> fontShade.drawString(
                        FontFamily.PLUS_JAKARTA_SEMIBOLD,
                        "Shade",
                        shadeX,
                        shadeY,
                        SHADE_FONT_SIZE,
                        textColor
                ));
            } else {
                fontShade.drawString(
                        FontFamily.PLUS_JAKARTA_SEMIBOLD,
                        "Shade",
                        shadeX,
                        shadeY,
                        SHADE_FONT_SIZE,
                        textColor
                );
            }
        }

        // 2. Eclipse icon with diagonal circle separation
        drawShadeIcon(
                gfx,
                iconCenterX - scaledIconSize * 0.5f,
                iconCenterY - scaledIconSize * 0.5f,
                scaledIconSize,
                p2,
                1.35f,
                iconAlpha
        );

        // 3. DLC capsule badge at final anchor + converging #A5B4FC micro-particles
        if (p3Raw > 0.001f) {
            float finalIconRightX = logicalW * 0.5f - textBlockW * 0.5f + BASE_ICON_SIZE * 0.5f;
            float badgeCenterX = finalIconRightX + GAP_ICON_TO_SHADE + shadeW + GAP_SHADE_TO_DLC + badgeW * 0.5f;
            float badgeCenterY = iconCenterY;

            float bw = badgeW * badgeScale;
            float bh = DLC_HEIGHT * badgeScale;
            float bx = badgeCenterX - bw * 0.5f;
            float by = badgeCenterY - bh * 0.5f;

            gfx.drawRoundedRect(
                    bx, by, bw, bh, 4.0f * badgeScale,
                    ShadePalette.scaleAlpha(ShadePalette.CARD_BG, badgeAlpha),
                    ShadePalette.scaleAlpha(ShadePalette.STROKE_SUBTLE, badgeAlpha),
                    1.0f
            );

            float scaledFontSize = DLC_FONT_SIZE * badgeScale;
            float textW = fontMono.getStringWidth(FontFamily.JETBRAINS_MONO_MEDIUM, "DLC", scaledFontSize);
            float textY = badgeCenterY - fontMono.getLineHeight(FontFamily.JETBRAINS_MONO_MEDIUM, scaledFontSize) * 0.5f;

            fontMono.drawString(
                    FontFamily.JETBRAINS_MONO_MEDIUM,
                    "DLC",
                    badgeCenterX - textW * 0.5f,
                    textY,
                    scaledFontSize,
                    ShadePalette.scaleAlpha(ShadePalette.TEXT_SECONDARY, badgeAlpha)
            );

            particles.render(gfx, badgeCenterX, badgeCenterY, p3Raw, p3, masterAlpha);
        }
    }

    private static void drawWithScissor(int x, int y, int w, int h, Runnable drawCall) {
        boolean wasEnabled = false;
        int[] prevBox = new int[4];
        try {
            wasEnabled = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
            if (wasEnabled) {
                GL11.glGetIntegerv(GL11.GL_SCISSOR_BOX, prevBox);
            }
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
            GL11.glScissor(x, y, w, h);
            drawCall.run();
        } catch (Throwable ignored) {
            drawCall.run();
        } finally {
            try {
                if (wasEnabled) {
                    GL11.glScissor(prevBox[0], prevBox[1], prevBox[2], prevBox[3]);
                } else {
                    GL11.glDisable(GL11.GL_SCISSOR_TEST);
                }
            } catch (Throwable ignored) {
            }
        }
    }

    public static void drawShadeIcon(
            GlassRenderEngine gfx,
            float x,
            float y,
            float size,
            float separationFactor,
            float eclipseStrokePx,
            float alpha
    ) {
        if (alpha <= 0.001f) return;

        float cornerRadius = size * 0.22f;
        gfx.drawRoundedRect(
                x, y, size, size, cornerRadius,
                ShadePalette.scaleAlpha(ShadePalette.ICON_BG, alpha),
                ShadePalette.scaleAlpha(ShadePalette.STROKE_DEFAULT, alpha),
                1.0f
        );

        float cx = x + size * 0.5f;
        float cy = y + size * 0.5f;
        float circleRadius = size * 0.22f;
        float maxDiagOffset = size * 0.115f * EasingMath.clamp01(separationFactor);

        // Rear accent circle (#6366F1 -> #8B5CF6) with soft Bloom/Glow
        float pX = cx - maxDiagOffset;
        float pY = cy - maxDiagOffset;
        int accentMid = ShadePalette.lerpColor(ShadePalette.ACCENT_START, ShadePalette.ACCENT_END, 0.45f);
        gfx.drawGlow(pX, pY, circleRadius * 1.95f, ShadePalette.scaleAlpha(ShadePalette.ACCENT_GLOW, alpha), 0.78f);
        gfx.drawCircle(pX, pY, circleRadius, ShadePalette.scaleAlpha(accentMid, alpha), 0, 0.0f);

        // Front eclipse circle (#0D0F14 alpha 0.75 + #FFFFFF stroke alpha 0.35)
        float dX = cx + maxDiagOffset;
        float dY = cy + maxDiagOffset;
        gfx.drawCircle(
                dX, dY, circleRadius,
                ShadePalette.scaleAlpha(ShadePalette.ECLIPSE_FILL, alpha),
                ShadePalette.scaleAlpha(ShadePalette.ECLIPSE_STROKE, alpha),
                eclipseStrokePx
        );
    }
}