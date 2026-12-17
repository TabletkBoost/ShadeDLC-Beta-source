package dev.tabex.shadedlc.render.hand;

/**
 * Converts hand editor values into a small render-independent pose description.
 *
 * This class deliberately has no Minecraft or OpenGL dependency. A version-
 * specific first-person renderer adapter can apply the returned transforms
 * to its PoseStack at the correct point in the hand render pass.
 */
public final class HandPoseMath {

    private static final float TWO_PI = (float) (Math.PI * 2.0);

    private HandPoseMath() {
    }

    public record Pose(
            boolean renderArm,
            float translateX,
            float translateY,
            float translateZ,
            float rotateX,
            float rotateY,
            float rotateZ
    ) {
        public static Pose hidden() {
            return new Pose(false, 0f, 0f, 0f, 0f, 0f, 0f);
        }

        public static Pose neutral() {
            return new Pose(true, 0f, 0f, 0f, 0f, 0f, 0f);
        }
    }

    /**
     * Calculates a subtle, mirrored swing pose for one side.
     *
     * @param settings current immutable settings snapshot
     * @param leftHand true for the player's left hand
     */
    public static Pose calculate(HandRenderSettings settings, boolean leftHand) {
        if (settings == null || !settings.visible()
                || (leftHand && !settings.leftVisible())
                || (!leftHand && !settings.rightVisible())) {
            return Pose.hidden();
        }

        if (!settings.swingEnabled() || settings.swingAmplitude() <= 0f) {
            return Pose.neutral();
        }

        float phase = normalizePhase(settings.swingPhase());
        float side = leftHand ? -1f : 1f;
        float wave = (float) Math.sin(phase);
        float crossWave = (float) Math.cos(phase);
        float amplitude = settings.swingAmplitude();

        // Small normalized offsets; the Minecraft adapter decides the exact
        // coordinate scale and applies these in the first-person hand space.
        float translateX = side * wave * amplitude * 0.035f;
        float translateY = -Math.abs(wave) * amplitude * 0.022f;
        float translateZ = crossWave * amplitude * 0.012f;
        float rotateX = wave * amplitude * 2.8f;
        float rotateY = side * crossWave * amplitude * 1.8f;
        float rotateZ = side * wave * amplitude * 3.2f;

        return new Pose(
                true,
                translateX,
                translateY,
                translateZ,
                rotateX,
                rotateY,
                rotateZ
        );
    }

    private static float normalizePhase(float phase) {
        if (!Float.isFinite(phase)) {
            return 0f;
        }
        return ((phase % TWO_PI) + TWO_PI) % TWO_PI;
    }
}
