package dev.tabex.shadedlc.render.anim;

public final class AnimatedValue {
    private float current;
    private float target;
    private final float speed;

    public AnimatedValue(float initial, float speed) {
        this.current = initial;
        this.target = initial;
        this.speed = speed;
    }

    public void setTarget(float target) {
        this.target = target;
    }

    public void snap(float value) {
        this.current = value;
        this.target = value;
    }

    public float update(float deltaSeconds) {
        float dt = Math.max(0f, Math.min(deltaSeconds, 0.1f));
        float factor = 1f - (float) Math.exp(-speed * dt);
        current += (target - current) * factor;
        if (Math.abs(target - current) < 0.0005f) {
            current = target;
        }
        return current;
    }

    public float get() { return current; }
    public float target() { return target; }
}