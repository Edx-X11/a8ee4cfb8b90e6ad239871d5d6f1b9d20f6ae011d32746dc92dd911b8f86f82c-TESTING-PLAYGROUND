package xyz.etworks.marshintine;

public final class SmoothScrollMath {
    public float current = 0f;
    public float target = 0f;
    public float maxScroll = 0f;
    public static boolean enabled = true;

    public void addScroll(float delta) {
        target = Math.max(0f, Math.min(maxScroll, target + delta));
        if (!enabled) current = target;
    }

    public void clamp() {
        target = Math.max(0f, Math.min(maxScroll, target));
        current = Math.max(0f, Math.min(maxScroll, current));
    }

    public void update(float dt) {
        clamp();
        if (!enabled) { current = target; return; }
        float diff = target - current;
        if (Math.abs(diff) < 0.05f) current = target;
        else current += diff * Math.min(1.0f, dt * 16.0f);
    }
}