package dev.tabex.shadedlc.render.camera;

/**
 * Collision-independent camera placement math.
 *
 * <p>The Minecraft adapter is responsible for querying the world with a
 * camera-sized sweep/raycast and passing the nearest obstruction distance.
 * This class applies a small clearance and computes a safe camera position
 * without depending on client or rendering classes.</p>
 */
public final class CameraCollisionMath {

    private CameraCollisionMath() {
    }

    /**
     * Clips the requested pivot-to-camera distance against a world hit.
     *
     * @param requestedDistance desired camera distance
     * @param obstructionDistance distance to the nearest world obstruction;
     *                            use positive infinity when unobstructed
     * @param clearance distance to keep between the camera and the obstruction
     */
    public static double clipDistance(
            double requestedDistance,
            double obstructionDistance,
            double clearance
    ) {
        double requested = finiteNonNegative(requestedDistance);
        double safeClearance = finiteNonNegative(clearance);

        if (Double.isNaN(obstructionDistance)) {
            return 0.0;
        }
        if (Double.isInfinite(obstructionDistance) && obstructionDistance > 0.0) {
            return requested;
        }

        double hit = finiteNonNegative(obstructionDistance);
        return Math.min(requested, Math.max(0.0, hit - safeClearance));
    }

    /**
     * Places the camera behind a pivot along the supplied forward direction.
     * The direction is normalized internally; a zero/invalid vector falls
     * back to the pivot rather than producing NaN coordinates.
     */
    public static void positionBehindPivot(
            double pivotX, double pivotY, double pivotZ,
            double forwardX, double forwardY, double forwardZ,
            double distance,
            double[] output
    ) {
        requireOutput(output);

        double lengthSquared = forwardX * forwardX
                + forwardY * forwardY
                + forwardZ * forwardZ;

        if (!Double.isFinite(lengthSquared) || lengthSquared < 1.0e-12) {
            output[0] = pivotX;
            output[1] = pivotY;
            output[2] = pivotZ;
            return;
        }

        double inverseLength = 1.0 / Math.sqrt(lengthSquared);
        double safeDistance = finiteNonNegative(distance);

        output[0] = pivotX - forwardX * inverseLength * safeDistance;
        output[1] = pivotY - forwardY * inverseLength * safeDistance;
        output[2] = pivotZ - forwardZ * inverseLength * safeDistance;
    }

    /**
     * Ensures a smoothed candidate remains inside the collision-safe sphere
     * around the camera pivot. This is a final safety clamp after spring
     * interpolation, preventing spring inertia from carrying the camera
     * through a wall when the unobstructed distance suddenly shrinks.
     */
    public static void clampToSafeDistance(
            double pivotX, double pivotY, double pivotZ,
            double candidateX, double candidateY, double candidateZ,
            double safeDistance,
            double[] output
    ) {
        requireOutput(output);

        double maxDistance = finiteNonNegative(safeDistance);
        double dx = candidateX - pivotX;
        double dy = candidateY - pivotY;
        double dz = candidateZ - pivotZ;
        double distanceSquared = dx * dx + dy * dy + dz * dz;

        if (!Double.isFinite(distanceSquared)) {
            output[0] = pivotX;
            output[1] = pivotY;
            output[2] = pivotZ;
            return;
        }

        double maxSquared = maxDistance * maxDistance;
        if (distanceSquared <= maxSquared || distanceSquared < 1.0e-12) {
            output[0] = candidateX;
            output[1] = candidateY;
            output[2] = candidateZ;
            return;
        }

        double scale = maxDistance / Math.sqrt(distanceSquared);
        output[0] = pivotX + dx * scale;
        output[1] = pivotY + dy * scale;
        output[2] = pivotZ + dz * scale;
    }

    private static double finiteNonNegative(double value) {
        return Double.isFinite(value) ? Math.max(0.0, value) : 0.0;
    }

    private static void requireOutput(double[] output) {
        if (output == null || output.length < 3) {
            throw new IllegalArgumentException("output must contain at least 3 elements");
        }
    }
}
