package de.kiwi.util;

/** Farb-Hilfen (ARGB-Ints). */
public final class Colors {
    private Colors() {}

    public static final int KIWI = 0xFF7ED957, KIWI_DARK = 0xFF4CAF50, KIWI_LIGHT = 0xFFC8F2A6, SEED = 0xFF1E1A14, SKIN = 0xFF8A5A34;

    public static int hsv(float h, float s, float v) {
        h = h - (float) Math.floor(h);
        float hh = h * 6f; int i = (int) hh; float f = hh - i;
        float p = v * (1 - s), q = v * (1 - s * f), t = v * (1 - s * (1 - f));
        float r, g, b;
        switch (i % 6) { case 0: r = v; g = t; b = p; break; case 1: r = q; g = v; b = p; break; case 2: r = p; g = v; b = t; break;
            case 3: r = p; g = q; b = v; break; case 4: r = t; g = p; b = v; break; default: r = v; g = p; b = q; }
        return 0xFF000000 | ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
    }

    public static float[] toHsv(int argb) {
        float r = ((argb >> 16) & 255) / 255f, g = ((argb >> 8) & 255) / 255f, b = (argb & 255) / 255f;
        float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b)), d = max - min;
        float h = 0;
        if (d > 0) {
            if (max == r) h = ((g - b) / d) % 6; else if (max == g) h = (b - r) / d + 2; else h = (r - g) / d + 4;
            h /= 6; if (h < 0) h += 1;
        }
        return new float[]{h, max == 0 ? 0 : d / max, max};
    }

    public static int withAlpha(int c, int a) { return (Math.max(0, Math.min(255, a)) << 24) | (c & 0xFFFFFF); }
    public static int mulAlpha(int c, float f) { return withAlpha(c, Math.round(((c >>> 24) & 255) * Math.max(0, Math.min(1, f)))); }
    public static int lerp(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));
        int aa = a >>> 24, ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int ba = b >>> 24, br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        return ((int) (aa + (ba - aa) * t) << 24) | ((int) (ar + (br - ar) * t) << 16) | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }
    public static int lighten(int c, float t) { return lerp(c, (c & 0xFF000000) | 0xFFFFFF, t); }
    public static int darken(int c, float t) { return lerp(c, c & 0xFF000000, t); }
    public static String hex(int c) { return String.format("#%06X", c & 0xFFFFFF); }
}
