package dev.tabex.shadedlc.render.math;

public final class EasingMath {
    private EasingMath() {}

    public static float clamp01(float value) {
        if (value <= 0.0f) return 0.0f;
        return Math.min(value, 1.0f);
    }

    public static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    public static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    public static float easeOutCubic(float t) {
        float inv = 1.0f - clamp01(t);
        return 1.0f - inv * inv * inv;
    }

    public static float phaseProgress(float elapsed, float startSec, float endSec) {
        float duration = endSec - startSec;
        if (duration <= 0.0f) return 1.0f;
        return clamp01((elapsed - startSec) / duration);
    }

    public static float[] hexToRgba(int hexRgb, float alpha) {
        float r = ((hexRgb >> 16) & 0xFF) / 255.0f;
        float g = ((hexRgb >> 8) & 0xFF) / 255.0f;
        float b = (hexRgb & 0xFF) / 255.0f;
        return new float[]{r, g, b, clamp01(alpha)};
    }
}