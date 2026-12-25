package de.kiwi.util;

import java.util.HashMap;
import java.util.Map;

/** Kleine Animations-Hilfen: weiches Annähern von Werten pro Schlüssel. */
public final class Anim {
    private final Map<String, Float> values = new HashMap<>();
    private long last = System.nanoTime();
    public float dt;
    public boolean enabled = true;

    /** Einmal pro Bild aufrufen. */
    public void frame() {
        long now = System.nanoTime();
        dt = Math.min(0.1f, (now - last) / 1e9f);
        last = now;
    }

    /** Wert läuft weich auf das Ziel zu (speed ~ 10 = schnell). */
    public float to(String key, float target, float speed) {
        if (!enabled) { values.put(key, target); return target; }
        float v = values.getOrDefault(key, target);
        v += (target - v) * Math.min(1f, speed * dt);
        if (Math.abs(target - v) < 0.001f) v = target;
        values.put(key, v);
        return v;
    }

    public void set(String key, float v) { values.put(key, v); }

    public static float easeOut(float t) { t = Math.max(0, Math.min(1, t)); return 1 - (1 - t) * (1 - t) * (1 - t); }
    public static float easeOutBack(float t) {
        t = Math.max(0, Math.min(1, t)); float c1 = 1.70158f, c3 = c1 + 1;
        return 1 + c3 * (float) Math.pow(t - 1, 3) + c1 * (float) Math.pow(t - 1, 2);
    }
}
