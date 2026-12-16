package dev.tabex.shadedlc.render.pipeline;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Self-contained SDF + Kawase Blur + Bloom 2D/3D render engine for ShadeDLC.
 * Submits packed vertex/instance descriptors directly to the custom Vulkan/shader backend.
 */
public final class GlassRenderEngine {

    public enum PassType {
        BLUR_REGION,
        SDF_ROUNDED_RECT,
        SDF_GRADIENT_RECT,
        SDF_CIRCLE,
        BLOOM_GLOW,
        SCISSOR_PUSH,
        SCISSOR_POP
    }

    public interface ShaderCommandBackend {
        void execute2DCommand(
                PassType pass,
                float x, float y, float w, float h,
                float radius,
                float strokeWidth,
                int colorPrimary,
                int colorSecondary,
                int strokeColor,
                float extraParam
        );
    }

    private final ShaderCommandBackend backend;
    private final ByteBuffer scratch = ByteBuffer.allocateDirect(64).order(ByteOrder.nativeOrder());

    public GlassRenderEngine(ShaderCommandBackend backend) {
        this.backend = backend;
    }

    public void drawGlassPanel(float x, float y, float w, float h, float radius, float blurStrength, int fillArgb, int strokeArgb) {
        if (blurStrength > 0f) {
            backend.execute2DCommand(PassType.BLUR_REGION, x, y, w, h, radius, 0f, fillArgb, 0, 0, blurStrength);
        }
        backend.execute2DCommand(PassType.SDF_ROUNDED_RECT, x, y, w, h, radius, 1.0f, fillArgb, fillArgb, strokeArgb, 0f);
    }

    public void drawRoundedRect(float x, float y, float w, float h, float radius, int fillArgb, int strokeArgb, float strokeWidth) {
        backend.execute2DCommand(PassType.SDF_ROUNDED_RECT, x, y, w, h, radius, strokeWidth, fillArgb, fillArgb, strokeArgb, 0f);
    }

    public void drawGradientRect(float x, float y, float w, float h, float radius, int leftColor, int rightColor) {
        backend.execute2DCommand(PassType.SDF_GRADIENT_RECT, x, y, w, h, radius, 0f, leftColor, rightColor, 0, 0f);
    }

    public void drawGlow(float centerX, float centerY, float radius, int glowArgb, float softness) {
        float d = radius * 2f;
        backend.execute2DCommand(PassType.BLOOM_GLOW, centerX - radius, centerY - radius, d, d, radius, 0f, glowArgb, 0, 0, softness);
    }

    public void drawCircle(float centerX, float centerY, float radius, int fillArgb, int strokeArgb, float strokeWidth) {
        float d = radius * 2f;
        backend.execute2DCommand(PassType.SDF_CIRCLE, centerX - radius, centerY - radius, d, d, radius, strokeWidth, fillArgb, fillArgb, strokeArgb, 0f);
    }

    public void pushScissor(float x, float y, float w, float h) {
        backend.execute2DCommand(PassType.SCISSOR_PUSH, x, y, w, h, 0f, 0f, 0, 0, 0, 0f);
    }

    public void popScissor() {
        backend.execute2DCommand(PassType.SCISSOR_POP, 0f, 0f, 0f, 0f, 0f, 0f, 0, 0, 0, 0f);
    }
}