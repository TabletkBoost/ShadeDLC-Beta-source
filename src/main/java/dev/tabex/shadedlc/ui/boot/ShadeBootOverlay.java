package dev.tabex.shadedlc.ui.boot;

import dev.tabex.shadedlc.render.font.ShadeFontRenderer;
import dev.tabex.shadedlc.render.font.ShadeFontRenderer.FontFamily;
import dev.tabex.shadedlc.render.math.EasingMath;
import dev.tabex.shadedlc.render.pipeline.GlassRenderEngine;
import dev.tabex.shadedlc.theme.ShadePalette;
import dev.tabex.shadedlc.render.intro.ShadeIntroRenderer;
import java.util.Locale;
import java.util.function.Supplier;

public final class ShadeBootOverlay {
    private static final float BAR_HEIGHT = 2.5f;
    private static final float BAR_MARGIN_X = 28.0f;
    private static final float BAR_BOTTOM_MARGIN = 22.0f;
    private static final float STATUS_FONT_SIZE = 10.5f;
    private static final float FADE_OUT_DURATION_SEC = 0.42f;

    private final ShadeIntroRenderer introRenderer = new ShadeIntroRenderer();
    private final Supplier<Float> targetProgressSupplier;
    private final Supplier<String> statusSupplier;
    private final Runnable onComplete;

    private float displayedProgress = 0.0f;
    private float bottomBarReveal = 0.0f;
    private float ambientTimeSec = 0.0f;
    private float fadeOutElapsed = 0.0f;
    private boolean completionTriggered = false;
    private boolean done = false;

    public ShadeBootOverlay(
            Supplier<Float> targetProgressSupplier,
            Supplier<String> statusSupplier,
            Runnable onComplete
    ) {
        this.targetProgressSupplier = targetProgressSupplier;
        this.statusSupplier = statusSupplier;
        this.onComplete = onComplete;
    }

    public void restart() {
        introRenderer.restart();
        displayedProgress = 0.0f;
        bottomBarReveal = 0.0f;
        ambientTimeSec = 0.0f;
        fadeOutElapsed = 0.0f;
        completionTriggered = false;
        done = false;
    }

    public boolean isDone() {
        return done;
    }

    public void render(
            GlassRenderEngine gfx,
            ShadeFontRenderer fontShade,
            ShadeFontRenderer fontMono,
            float logicalW,
            float logicalH,
            int fbW,
            int fbH,
            float rawDeltaTimeSec
    ) {
        if (done) return;

        float dt = Math.max(0.0f, Math.min(rawDeltaTimeSec, 0.1f));
        ambientTimeSec += dt;
        introRenderer.update(dt);

        // Smooth bottom bar slide-in & fade-in driven by deltaTime
        float revealRate = 1.0f - (float) Math.exp(-6.5f * dt);
        bottomBarReveal = EasingMath.lerp(bottomBarReveal, 1.0f, revealRate);

        // Smooth progress interpolation via lerp(dt)
        float rawTarget = targetProgressSupplier != null ? EasingMath.clamp01(targetProgressSupplier.get()) : 1.0f;
        float progressLerpFactor = 1.0f - (float) Math.exp(-7.0f * dt);
        displayedProgress = EasingMath.lerp(displayedProgress, rawTarget, progressLerpFactor);
        if (rawTarget >= 0.999f && 1.0f - displayedProgress < 0.002f) {
            displayedProgress = 1.0f;
        }

        // Start fade-out once loading reaches 100% and intro animation finishes
        boolean readyToFade = displayedProgress >= 0.999f && introRenderer.isFinished();
        float overlayAlpha = 1.0f;
        if (readyToFade) {
            fadeOutElapsed += dt;
            float fadeT = EasingMath.easeOutCubic(EasingMath.phaseProgress(fadeOutElapsed, 0.0f, FADE_OUT_DURATION_SEC));
            overlayAlpha = 1.0f - fadeT;
            if (fadeT >= 1.0f && !completionTriggered) {
                completionTriggered = true;
                done = true;
                if (onComplete != null) {
                    onComplete.run();
                }
                return;
            }
        }

        // 1. Base background (#0D0F14) + soft drifting glow/sweep (#6366F1 -> #8B5CF6)
        gfx.drawRoundedRect(
                0.0f, 0.0f, logicalW, logicalH, 0.0f,
                ShadePalette.scaleAlpha(ShadePalette.withAlpha(ShadePalette.PANEL_BG_HEX, 1.0f), overlayAlpha),
                0, 0.0f
        );

        float sweepX = logicalW * (0.5f + 0.24f * (float) Math.cos(ambientTimeSec * 0.65f));
        float sweepY = logicalH * (0.48f + 0.14f * (float) Math.sin(ambientTimeSec * 0.50f));
        float glowRadius = Math.max(logicalW, logicalH) * 0.42f;
        int sweepColor = ShadePalette.lerpColor(
                ShadePalette.ACCENT_START,
                ShadePalette.ACCENT_END,
                0.5f + 0.5f * (float) Math.sin(ambientTimeSec * 0.8f)
        );
        gfx.drawGlow(
                sweepX, sweepY, glowRadius,
                ShadePalette.scaleAlpha(ShadePalette.withAlpha(sweepColor, 0.14f), overlayAlpha),
                0.92f
        );

        // 2. Animated ShadeDLC logo + micro-particles
        introRenderer.render(gfx, fontShade, fontMono, logicalW, logicalH, fbW, fbH, overlayAlpha);

        // 3. Clean thin bottom progress line + JetBrains Mono status & percentage (no extra box/border)
        float barAlpha = EasingMath.easeOutCubic(bottomBarReveal) * overlayAlpha;
        if (barAlpha > 0.001f) {
            float slideOffsetY = EasingMath.lerp(18.0f, 0.0f, EasingMath.easeOutCubic(bottomBarReveal));
            float barX = BAR_MARGIN_X;
            float barW = Math.max(40.0f, logicalW - BAR_MARGIN_X * 2.0f);
            float barY = logicalH - BAR_BOTTOM_MARGIN + slideOffsetY;

            // Subtle track line
            gfx.drawRoundedRect(
                    barX, barY, barW, BAR_HEIGHT, BAR_HEIGHT * 0.5f,
                    ShadePalette.scaleAlpha(ShadePalette.STROKE_SUBTLE, barAlpha),
                    0, 0.0f
            );

            // Gradient progress fill (#6366F1 -> #8B5CF6)
            float fillW = barW * EasingMath.clamp01(displayedProgress);
            if (fillW > 0.5f) {
                gfx.drawGradientRect(
                        barX, barY, fillW, BAR_HEIGHT, BAR_HEIGHT * 0.5f,
                        ShadePalette.scaleAlpha(ShadePalette.ACCENT_START, barAlpha),
                        ShadePalette.scaleAlpha(ShadePalette.ACCENT_END, barAlpha)
                );
            }

            // Status text & percentage in JetBrains Mono
            String status = statusSupplier != null ? statusSupplier.get() : "initializing";
            int pct = Math.round(EasingMath.clamp01(displayedProgress) * 100.0f);
            String pctText = String.format(Locale.ROOT, "%d%%", pct);

            float labelY = barY - 14.0f;
            fontMono.drawString(
                    FontFamily.JETBRAINS_MONO_MEDIUM,
                    status,
                    barX,
                    labelY,
                    STATUS_FONT_SIZE,
                    ShadePalette.scaleAlpha(ShadePalette.TEXT_SECONDARY, barAlpha)
            );

            float pctW = fontMono.getStringWidth(FontFamily.JETBRAINS_MONO_MEDIUM, pctText, STATUS_FONT_SIZE);
            fontMono.drawString(
                    FontFamily.JETBRAINS_MONO_MEDIUM,
                    pctText,
                    barX + barW - pctW,
                    labelY,
                    STATUS_FONT_SIZE,
                    ShadePalette.scaleAlpha(ShadePalette.TEXT_PRIMARY, barAlpha)
            );
        }
    }
}