package dev.tabex.shadedlc.render.anim;

public final class Easing {
    private Easing() {}

    public static float clamp01(float t) {
        return Math.max(0f, Math.min(1f, t));
    }

    public static float easeOutCubic(float t) {
        float x = clamp01(t);
        float inv = 1f - x;
        return 1f - inv * inv * inv;
    }

    public static float easeInOutCubic(float t) {
        float x = clamp01(t);
        return x < 0.5f ? 4f * x * x * x : 1f - (float) Math.pow(-2f * x + 2f, 3) / 2f;
    }

    public static float segmentProgress(float elapsed, float start, float end) {
        if (end <= start) return elapsed >= end ? 1f : 0f;
        return clamp01((elapsed - start) / (end - start));
    }
}