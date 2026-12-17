package dev.tabex.shadedlc.render.pipeline;

/**
 * Deferred GUI command façade for ShadeDLC's render pipeline.
 *
 * <p>The backend implements procedural SDF shapes, captured-scene glass sampling,
 * and scissor state. Region-local blur and bloom are still reserved effects.</p>
 */
public final class GlassRenderEngine {

    public enum PassType {
        BLUR_REGION,
        SDF_GLASS_RECT,
        SDF_ROUNDED_RECT,
        SDF_GRADIENT_RECT,
        SDF_CIRCLE,
        BLOOM_GLOW,
        SCISSOR_PUSH,
        SCISSOR_POP,
        TEXT
    }

    public interface ShaderCommandBackend {
        default void executeTextCommand(String text, float x, float y, float sizePx, int argb) {}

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
    public GlassRenderEngine(ShaderCommandBackend backend) {
        this.backend = backend;
    }

    /**
     * Submits a translucent glass surface. Positive blur strength selects the
     * captured Minecraft backdrop sampler; blur radius itself is controlled by
     * the game's native menu-background blur setting.
     */
    public void drawGlassPanel(float x, float y, float w, float h, float radius, float blurStrength, int fillArgb, int strokeArgb) {
        if (blurStrength > 0f) {
            backend.execute2DCommand(PassType.SDF_GLASS_RECT, x, y, w, h, radius, 0f,
                    fillArgb, fillArgb, 0, blurStrength);
        } else {
            backend.execute2DCommand(PassType.SDF_ROUNDED_RECT, x, y, w, h, radius, 0f,
                    fillArgb, fillArgb, 0, 0f);
        }
        if ((strokeArgb >>> 24) != 0) {
            backend.execute2DCommand(PassType.SDF_ROUNDED_RECT, x, y, w, h, radius, 1.0f,
                    fillArgb, fillArgb, strokeArgb, 0f);
            int highlightAlpha = Math.min(58, Math.max(0, (strokeArgb >>> 24) / 2));
            if (highlightAlpha > 0 && w > radius * 2f + 8f) {
                int highlight = (highlightAlpha << 24) | 0x00FFFFFF;
                backend.execute2DCommand(PassType.SDF_ROUNDED_RECT,
                        x + radius, y + 1.5f, w - radius * 2f, 1f,
                        0.5f, 0f, highlight, highlight, 0, 0f);
            }
        }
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