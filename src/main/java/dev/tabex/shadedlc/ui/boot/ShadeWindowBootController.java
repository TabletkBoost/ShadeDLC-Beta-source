package dev.tabex.shadedlc.ui.boot;

import dev.tabex.shadedlc.render.font.ShadeFontRenderer;
import dev.tabex.shadedlc.render.pipeline.GlassRenderEngine;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

public final class ShadeWindowBootController {
    private final AtomicBoolean gameAssetsReady = new AtomicBoolean(false);
    private final AtomicReference<Float> externalProgress = new AtomicReference<>(0.0f);
    private final AtomicReference<String> statusText = new AtomicReference<>("preparing viewport");

    private ShadeBootOverlay overlay;
    private long lastFrameNanos = 0L;
    private boolean handoffDone = false;

    public void onWindowShown(GlassRenderEngine gfx, ShadeFontRenderer fontShade, ShadeFontRenderer fontMono, Runnable onHandoff) {
        this.lastFrameNanos = System.nanoTime();
        this.handoffDone = false;
        this.overlay = new ShadeBootOverlay(
                this::computeTargetProgress,
                statusText::get,
                () -> {
                    if (!handoffDone) {
                        handoffDone = true;
                        if (onHandoff != null) {
                            onHandoff.run();
                        }
                    }
                }
        );
        this.overlay.restart();
    }

    public void reportLoadingState(float progress01, String stage, boolean assetsFinished) {
        externalProgress.set(Math.max(0.0f, Math.min(1.0f, progress01)));
        if (stage != null && !stage.isBlank()) {
            statusText.set(stage);
        }
        if (assetsFinished) {
            gameAssetsReady.set(true);
            externalProgress.set(1.0f);
            statusText.set("ready");
        }
    }

    public boolean isBlockingWindow() {
        return overlay != null && !overlay.isDone();
    }

    public void renderFrame(
            GlassRenderEngine gfx,
            ShadeFontRenderer fontShade,
            ShadeFontRenderer fontMono,
            float logicalW,
            float logicalH,
            int fbW,
            int fbH
    ) {
        if (overlay == null || overlay.isDone()) return;
        long now = System.nanoTime();
        float dt = (now - lastFrameNanos) / 1_000_000_000.0f;
        lastFrameNanos = now;
        overlay.render(gfx, fontShade, fontMono, logicalW, logicalH, fbW, fbH, dt);
    }

    private float computeTargetProgress() {
        if (gameAssetsReady.get()) {
            return 1.0f;
        }
        return externalProgress.get();
    }
}