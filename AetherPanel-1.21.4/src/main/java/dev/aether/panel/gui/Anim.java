package dev.aether.panel.gui;

/** Small time-based easing helper used by the Redwire-style interface. */
public final class Anim {
    private final float speed;
    private float value;
    private long last = System.nanoTime();

    public Anim(float speed, float value) {
        this.speed = speed;
        this.value = value;
    }

    public float update(float target) {
        long now = System.nanoTime();
        float dt = Math.min((now - last) / 1_000_000_000.0f, 0.1f);
        last = now;
        value += (target - value) * (1.0f - (float) Math.exp(-speed * dt));
        if (Math.abs(target - value) < 0.001f) value = target;
        return value;
    }

    public float update(boolean target) {
        return update(target ? 1.0f : 0.0f);
    }

    public void set(float value) {
        this.value = value;
    }

    public float get() {
        return value;
    }
}
