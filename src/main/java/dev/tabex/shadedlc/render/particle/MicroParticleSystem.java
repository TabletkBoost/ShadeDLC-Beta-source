package dev.tabex.shadedlc.render.particle;

import dev.tabex.shadedlc.render.math.EasingMath;
import dev.tabex.shadedlc.render.pipeline.GlassRenderEngine;
import dev.tabex.shadedlc.theme.ShadePalette;

public final class MicroParticleSystem {
    public static final int PARTICLE_COUNT = 16;

    private final float[] startOffsetX = new float[PARTICLE_COUNT];
    private final float[] startOffsetY = new float[PARTICLE_COUNT];
    private final float[] swirlSpeed = new float[PARTICLE_COUNT];
    private final float[] radiusPx = new float[PARTICLE_COUNT];
    private final float[] delayFactor = new float[PARTICLE_COUNT];
    private final float[] baseAlpha = new float[PARTICLE_COUNT];

    private boolean active;
    private float localTime;

    public MicroParticleSystem() {
        reseed(0x5EED140L);
    }

    public void reseed(long seed) {
        long state = seed;
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            state = nextRandom(state);
            float u1 = toUnitFloat(state);
            state = nextRandom(state);
            float u2 = toUnitFloat(state);
            state = nextRandom(state);
            float u3 = toUnitFloat(state);
            state = nextRandom(state);
            float u4 = toUnitFloat(state);

            double angle = (i / (double) PARTICLE_COUNT) * Math.PI * 2.0 + (u1 - 0.5) * 0.45;
            float distX = EasingMath.lerp(15.0f, 34.0f, u2);
            float distY = EasingMath.lerp(9.0f, 20.0f, u3);

            startOffsetX[i] = (float) Math.cos(angle) * distX;
            startOffsetY[i] = (float) Math.sin(angle) * distY;
            swirlSpeed[i] = (u4 - 0.5f) * 1.4f;
            radiusPx[i] = EasingMath.lerp(0.8f, 1.2f, u1);
            delayFactor[i] = u2 * 0.16f;
            baseAlpha[i] = EasingMath.lerp(0.55f, 0.92f, u3);
        }
    }

    public void reset() {
        active = false;
        localTime = 0.0f;
    }

    public void trigger() {
        if (!active) {
            active = true;
            localTime = 0.0f;
            reseed(System.nanoTime());
        }
    }

    public void update(float deltaTimeSec) {
        if (!active) return;
        localTime += Math.max(0.0f, deltaTimeSec);
    }

    public void render(
            GlassRenderEngine gfx,
            float badgeCenterX,
            float badgeCenterY,
            float phase3Progress,
            float badgeAlpha,
            float masterAlpha
    ) {
        if (!active || phase3Progress <= 0.0f || phase3Progress >= 1.0f || masterAlpha <= 0.001f) {
            return;
        }

        float dissolveByBadge = 1.0f - EasingMath.clamp01((badgeAlpha - 0.12f) / 0.88f);
        float spawnRamp = EasingMath.easeOutCubic(EasingMath.clamp01(phase3Progress / 0.18f));

        for (int i = 0; i < PARTICLE_COUNT; i++) {
            float localT = EasingMath.clamp01((phase3Progress - delayFactor[i]) / Math.max(0.0001f, 1.0f - delayFactor[i]));
            float pull = EasingMath.easeOutCubic(localT);
            float remain = 1.0f - pull;

            float rot = swirlSpeed[i] * localTime * remain;
            float cosR = (float) Math.cos(rot);
            float sinR = (float) Math.sin(rot);

            float ox = startOffsetX[i] * cosR - startOffsetY[i] * sinR;
            float oy = startOffsetX[i] * sinR + startOffsetY[i] * cosR;

            float px = badgeCenterX + ox * remain;
            float py = badgeCenterY + oy * remain;

            float pAlpha = baseAlpha[i] * spawnRamp * dissolveByBadge * (1.0f - localT * 0.35f) * masterAlpha;
            if (pAlpha <= 0.005f) continue;

            float r = radiusPx[i];
            gfx.drawGlow(px, py, r * 2.4f, ShadePalette.scaleAlpha(ShadePalette.PARTICLE_TINT, pAlpha * 0.45f), 0.7f);
            gfx.drawCircle(px, py, r, ShadePalette.scaleAlpha(ShadePalette.PARTICLE_TINT, pAlpha), 0, 0.0f);
        }
    }

    private static long nextRandom(long x) {
        x ^= (x << 13);
        x ^= (x >>> 7);
        x ^= (x << 17);
        return x;
    }

    private static float toUnitFloat(long x) {
        return ((x >>> 40) & 0xFFFFFF) / (float) 0x1000000;
    }
}