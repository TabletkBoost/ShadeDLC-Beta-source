package dev.tabex.shadedlc.render.camera;

/**
 * Frame-rate-independent critically damped camera follow springs.
 *
 * <p>Position and rotation are intentionally smoothed independently. The
 * analytic critically damped update avoids the frame-rate dependence and
 * overshoot commonly produced by a fixed-factor lerp.</p>
 *
 * <p>This class only handles temporal smoothing. Camera placement, collision
 * clipping and Minecraft camera integration belong to the caller.</p>
 */
public final class SpringCameraSmoother {

    private double x;
    private double y;
    private double z;
    private double velocityX;
    private double velocityY;
    private double velocityZ;

    private double yaw;
    private double pitch;
    private double yawVelocity;
    private double pitchVelocity;

    private boolean positionInitialized;
    private boolean rotationInitialized;

    /**
     * Snaps both spring systems to a pose and clears accumulated velocity.
     */
    public void snapTo(
            double x, double y, double z,
            double yawDegrees, double pitchDegrees
    ) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yawDegrees;
        this.pitch = pitchDegrees;

        velocityX = velocityY = velocityZ = 0.0;
        yawVelocity = pitchVelocity = 0.0;

        positionInitialized = true;
        rotationInitialized = true;
    }

    /**
     * Advances the position spring toward the desired camera position.
     *
     * @param deltaTimeSeconds elapsed frame time in seconds
     * @param angularFrequency spring angular frequency in radians per second;
     *                         larger values follow the target more quickly
     */
    public void updatePosition(
            double targetX, double targetY, double targetZ,
            double deltaTimeSeconds, double angularFrequency
    ) {
        if (!positionInitialized) {
            x = targetX;
            y = targetY;
            z = targetZ;
            positionInitialized = true;
            return;
        }

        double dt = validDelta(deltaTimeSeconds);
        double omega = validFrequency(angularFrequency);
        if (dt == 0.0) return;

        double[] nextX = step(x, velocityX, targetX, dt, omega);
        double[] nextY = step(y, velocityY, targetY, dt, omega);
        double[] nextZ = step(z, velocityZ, targetZ, dt, omega);

        x = nextX[0];
        velocityX = nextX[1];
        y = nextY[0];
        velocityY = nextY[1];
        z = nextZ[0];
        velocityZ = nextZ[1];
    }

    /**
     * Advances yaw and pitch independently. Yaw follows the shortest angular
     * path, so crossing the -180/180 degree boundary does not cause a full spin.
     */
    public void updateRotation(
            double targetYawDegrees, double targetPitchDegrees,
            double deltaTimeSeconds, double angularFrequency
    ) {
        if (!rotationInitialized) {
            yaw = targetYawDegrees;
            pitch = targetPitchDegrees;
            rotationInitialized = true;
            return;
        }

        double dt = validDelta(deltaTimeSeconds);
        double omega = validFrequency(angularFrequency);
        if (dt == 0.0) return;

        double shortestYawTarget = yaw + wrapDegrees(targetYawDegrees - yaw);
        double[] nextYaw = step(yaw, yawVelocity, shortestYawTarget, dt, omega);
        double[] nextPitch = step(pitch, pitchVelocity, targetPitchDegrees, dt, omega);

        yaw = nextYaw[0];
        yawVelocity = nextYaw[1];
        pitch = nextPitch[0];
        pitchVelocity = nextPitch[1];
    }

    public double x() { return x; }
    public double y() { return y; }
    public double z() { return z; }
    public double yaw() { return yaw; }
    public double pitch() { return pitch; }

    public void reset() {
        positionInitialized = false;
        rotationInitialized = false;
        velocityX = velocityY = velocityZ = 0.0;
        yawVelocity = pitchVelocity = 0.0;
    }

    private static double[] step(
            double current, double velocity, double target,
            double dt, double omega
    ) {
        // Exact solution of x'' + 2*w*x' + w^2*(x-target) = 0.
        double displacement = current - target;
        double coupling = velocity + omega * displacement;
        double decay = Math.exp(-omega * dt);

        double nextDisplacement = (displacement + coupling * dt) * decay;
        double nextVelocity = (velocity - omega * coupling * dt) * decay;
        return new double[]{target + nextDisplacement, nextVelocity};
    }

    private static double validDelta(double deltaTimeSeconds) {
        if (!Double.isFinite(deltaTimeSeconds) || deltaTimeSeconds <= 0.0) {
            return 0.0;
        }
        return Math.min(deltaTimeSeconds, 0.25);
    }

    private static double validFrequency(double angularFrequency) {
        if (!Double.isFinite(angularFrequency)) return 8.0;
        return Math.max(0.001, Math.min(angularFrequency, 100.0));
    }

    private static double wrapDegrees(double degrees) {
        double wrapped = degrees % 360.0;
        if (wrapped >= 180.0) wrapped -= 360.0;
        if (wrapped < -180.0) wrapped += 360.0;
        return wrapped;
    }
}
