package dev.tabex.shadedlc.render.hand;

/**
 * Immutable snapshot of the first-person hand options.
 *
 * The ClickGUI owns the editable values; render hooks consume this snapshot
 * without depending on UI classes or mutable widget state.
 */
public record HandRenderSettings(
        boolean visible,
        boolean leftVisible,
        boolean rightVisible,
        boolean swingEnabled,
        float swingSpeed,
        float swingAmplitude,
        int materialColor,
        boolean gridVisible,
        float swingPhase
) {
    public HandRenderSettings {
        swingSpeed = clampFinite(swingSpeed, 0.72f, 0.1f, 2.0f);
        swingAmplitude = clampFinite(swingAmplitude, 0.48f, 0.0f, 1.0f);
        if (!Float.isFinite(swingPhase)) {
            swingPhase = 0.0f;
        } else {
            float turn = (float) (Math.PI * 2.0);
            swingPhase = ((swingPhase % turn) + turn) % turn;
        }
    }

    public static HandRenderSettings defaults() {
        return new HandRenderSettings(
                true, true, true, true,
                0.72f, 0.48f, 0xFF9B7BFF, true, 0.0f
        );
    }

    private static float clampFinite(float value, float fallback, float min, float max) {
        if (!Float.isFinite(value)) {
            return fallback;
        }
        return Math.max(min, Math.min(max, value));
    }
}
