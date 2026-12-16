package dev.tabex.shadedlc.render.world;

import dev.tabex.shadedlc.render.pipeline.GlassRenderEngine;
import dev.tabex.shadedlc.render.pipeline.GlassRenderEngine.PassType;
import dev.tabex.shadedlc.theme.ShadePalette;

public final class ShadeWorldVisuals3D {

    public enum EspStyle {
        SHADER_RING,
        PNG_BILLBOARD
    }

    private final GlassRenderEngine.ShaderCommandBackend backend;
    private final float[] viewMatrix = new float[16];
    private final float[] projMatrix = new float[16];
    private final float[] viewProjMatrix = new float[16];

    public ShadeWorldVisuals3D(GlassRenderEngine.ShaderCommandBackend backend) {
        this.backend = backend;
    }

    public float[] computeViewProj(
            double camX, double camY, double camZ,
            float yawDeg, float pitchDeg,
            float fovDeg, float aspect, float nearPlane, float farPlane
    ) {
        computePerspective(fovDeg, Math.max(0.01f, aspect), nearPlane, farPlane, projMatrix);
        computeCameraView(yawDeg, pitchDeg, viewMatrix);
        multiplyMat4(projMatrix, viewMatrix, viewProjMatrix);
        return viewProjMatrix;
    }

    public void renderCosmetics(
            double playerX, double playerY, double playerZ,
            double camX, double camY, double camZ,
            int count, double radius, float timeSec, int accentArgb
    ) {
        double relX = playerX - camX;
        double relY = (playerY + 1.15) - camY;
        double relZ = playerZ - camZ;

        int n = Math.max(1, count);
        for (int i = 0; i < n; i++) {
            double angle = timeSec * 1.85 + (Math.PI * 2.0 * i) / n;
            double bob = Math.sin(timeSec * 3.1 + i * 1.1) * 0.14;
            float gx = (float) (relX + Math.cos(angle) * radius);
            float gy = (float) (relY + bob);
            float gz = (float) (relZ + Math.sin(angle) * radius);

            int col = ShadePalette.lerpColor(
                    ShadePalette.ACCENT_START,
                    ShadePalette.ACCENT_END,
                    0.5f + 0.5f * (float) Math.sin(timeSec * 2.4 + i)
            );
            int mixed = ShadePalette.lerpColor(col, accentArgb, 0.35f);
            backend.execute2DCommand(
                    PassType.BLOOM_GLOW,
                    gx - 0.14f, gy - 0.14f, 0.28f, 0.28f,
                    0.14f, 0.0f,
                    ShadePalette.scaleAlpha(mixed, 0.72f),
                    0, 0,
                    (float) gz
            );
        }
    }

    public void renderAmbience(
            double camX, double camY, double camZ,
            int density, double radius, float timeSec, int tintArgb
    ) {
        int total = Math.max(1, density);
        for (int i = 0; i < total; i++) {
            double h1 = frac(Math.sin(i * 12.9898) * 43758.5453);
            double h2 = frac(Math.sin(i * 78.233) * 24634.6345);
            double h3 = frac(Math.sin(i * 37.719) * 19283.4712);

            double theta = h1 * Math.PI * 2.0 + timeSec * 0.14;
            double phi = Math.acos(2.0 * h2 - 1.0);
            double dist = radius * Math.cbrt(h3);

            float mx = (float) (dist * Math.sin(phi) * Math.cos(theta));
            float my = (float) (dist * Math.cos(phi) * 0.6 + Math.sin(timeSec * 1.1 + i) * 0.22);
            float mz = (float) (dist * Math.sin(phi) * Math.sin(theta));

            float pulse = 0.55f + 0.45f * (float) Math.sin(timeSec * 2.0 + i * 0.7);
            float r = 0.045f;
            backend.execute2DCommand(
                    PassType.SDF_CIRCLE,
                    mx - r, my - r, r * 2f, r * 2f,
                    r, 0.0f,
                    ShadePalette.scaleAlpha(tintArgb, 0.55f * pulse),
                    0, 0,
                    mz
            );
        }
    }

    public void renderTargetEsp(
            EspStyle style,
            double targetX, double targetFeetY, double targetHeight, double targetZ,
            double camX, double camY, double camZ,
            float timeSec, int colorArgb
    ) {
        double tx = targetX - camX;
        double tz = targetZ - camZ;

        if (style == EspStyle.SHADER_RING) {
            float wave = 0.5f + 0.5f * (float) Math.sin(timeSec * 3.8);
            float ringY = (float) ((targetFeetY - camY) + wave * targetHeight);
            float radius = 0.58f + 0.08f * (float) Math.cos(timeSec * 3.8);

            backend.execute2DCommand(
                    PassType.SDF_CIRCLE,
                    (float) tx - radius,
                    (float) tz - radius,
                    radius * 2f,
                    radius * 2f,
                    radius,
                    0.045f,
                    ShadePalette.scaleAlpha(colorArgb, 0.16f),
                    ShadePalette.ACCENT_END,
                    ShadePalette.scaleAlpha(colorArgb, 0.90f),
                    ringY
            );
        } else {
            // PNG / textured billboard centered on target body
            float cy = (float) ((targetFeetY + targetHeight * 0.5) - camY);
            float size = 0.72f + 0.06f * (float) Math.sin(timeSec * 4.5);
            backend.execute2DCommand(
                    PassType.BLOOM_GLOW,
                    (float) tx - size * 0.5f,
                    cy - size * 0.5f,
                    size,
                    size,
                    size * 0.5f,
                    0.0f,
                    ShadePalette.scaleAlpha(colorArgb, 0.85f),
                    ShadePalette.ACCENT_START,
                    ShadePalette.scaleAlpha(ShadePalette.TEXT_PRIMARY, 0.35f),
                    (float) tz
            );
        }
    }

    private static void computePerspective(float fovDeg, float aspect, float near, float far, float[] out) {
        float f = (float) (1.0 / Math.tan(Math.toRadians(fovDeg) * 0.5));
        float nf = 1.0f / (near - far);
        out[0] = f / aspect; out[1] = 0f; out[2] = 0f; out[3] = 0f;
        out[4] = 0f;       out[5] = f;  out[6] = 0f; out[7] = 0f;
        out[8] = 0f;       out[9] = 0f; out[10] = (far + near) * nf; out[11] = -1f;
        out[12] = 0f;      out[13] = 0f; out[14] = (2f * far * near) * nf; out[15] = 0f;
    }

    private static void computeCameraView(float yawDeg, float pitchDeg, float[] out) {
        double yaw = Math.toRadians(yawDeg);
        double pitch = Math.toRadians(pitchDeg);

        float cosP = (float) Math.cos(pitch);
        float sinP = (float) Math.sin(pitch);
        float cosY = (float) Math.cos(yaw);
        float sinY = (float) Math.sin(yaw);

        // Forward vector
        float fx = -sinY * cosP;
        float fy = -sinP;
        float fz = cosY * cosP;

        // Right = normalize(forward x worldUp(0,1,0))
        float rx = fz;
        float ry = 0f;
        float rz = -fx;
        float rLen = (float) Math.sqrt(rx * rx + rz * rz);
        if (rLen > 1e-6f) { rx /= rLen; rz /= rLen; } else { rx = 1f; rz = 0f; }

        // Up = right x forward
        float ux = ry * fz - rz * fy;
        float uy = rz * fx - rx * fz;
        float uz = rx * fy - ry * fx;

        out[0] = rx; out[1] = ux; out[2] = -fx; out[3] = 0f;
        out[4] = ry; out[5] = uy; out[6] = -fy; out[7] = 0f;
        out[8] = rz; out[9] = uz; out[10] = -fz; out[11] = 0f;
        out[12] = 0f; out[13] = 0f; out[14] = 0f; out[15] = 1f;
    }

    private static void multiplyMat4(float[] a, float[] b, float[] out) {
        for (int col = 0; col < 4; col++) {
            int c4 = col * 4;
            float b0 = b[c4], b1 = b[c4 + 1], b2 = b[c4 + 2], b3 = b[c4 + 3];
            out[c4]     = a[0] * b0 + a[4] * b1 + a[8]  * b2 + a[12] * b3;
            out[c4 + 1] = a[1] * b0 + a[5] * b1 + a[9]  * b2 + a[13] * b3;
            out[c4 + 2] = a[2] * b0 + a[6] * b1 + a[10] * b2 + a[14] * b3;
            out[c4 + 3] = a[3] * b0 + a[7] * b1 + a[11] * b2 + a[15] * b3;
        }
    }

    private static double frac(double v) {
        return v - Math.floor(v);
    }
}