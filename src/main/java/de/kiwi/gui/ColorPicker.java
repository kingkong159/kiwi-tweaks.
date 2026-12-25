package de.kiwi.gui;

import de.kiwi.modules.Setting;
import de.kiwi.util.Colors;
import de.kiwi.util.Draw;

/** Farbauswahl-Fenster: Sättigung/Helligkeit-Feld, Farbton-Leiste, Deckkraft, Regenbogen, Vorlagen. */
public final class ColorPicker {
    private static final int[] PRESETS = {0xFF7ED957, 0xFF4CAF50, 0xFF00E5FF, 0xFF2979FF, 0xFF7C4DFF, 0xFFE040FB, 0xFFFF4081,
            0xFFFF1744, 0xFFFF9100, 0xFFFFEA00, 0xFFFFFFFF, 0xFF9E9E9E, 0xFF212121};

    /** Bearbeitet entweder eine Einstellung … */
    public final Setting.Color setting;
    /** … oder eine einfache Farbe (z. B. für ein Highlight-Item). */
    private final int[] raw;
    private final Runnable onChange;
    private float h, s, v, a; private boolean rainbow;
    public boolean open = true;

    public ColorPicker(Setting.Color c) {
        setting = c; raw = null; onChange = null;
    }

    public ColorPicker(int[] rawColor, Runnable onChange) {
        setting = null; raw = rawColor; this.onChange = onChange;
        float[] hsv = Colors.toHsv(rawColor[0]); h = hsv[0]; s = hsv[1]; v = hsv[2]; a = 1f;
    }

    private void pull() { if (setting != null) { h = setting.h; s = setting.s; v = setting.v; a = setting.a; rainbow = setting.rainbow; } }
    private void push() {
        if (setting != null) { setting.h = h; setting.s = s; setting.v = v; setting.a = a; setting.rainbow = rainbow; }
        else { raw[0] = Colors.hsv(h, s, v); if (onChange != null) onChange.run(); }
        de.kiwi.config.Config.markDirty();
    }

    private int current() { return setting != null ? setting.get() : raw[0]; }

    public void draw(Ui ui, int W, int H) {
        pull();
        var g = ui.g;
        int pw = 190, ph = setting != null && setting.hasAlpha ? 186 : 170;
        int x = (W - pw) / 2, y = (H - ph) / 2;
        // abdunkeln + Klicks außerhalb schließen
        Draw.rect(g, 0, 0, W, H, 0x88000000);
        ui.hot(0, 0, W, H, () -> open = false, () -> open = false);
        ui.blocker(x, y, pw, ph);
        Draw.glow(g, x, y, x + pw, y + ph, 6, ui.accent(), 5);
        Draw.round(g, x, y, x + pw, y + ph, 6, Ui.PANEL, Ui.BG2);
        Draw.roundBorder(g, x, y, x + pw, y + ph, 6, Ui.LINE);
        Draw.text(g, setting != null ? setting.name : "Farbe", x + 8, y + 7, Ui.TEXT);
        ui.icon(x + pw - 18, y + 4, "✕", "Schließen", () -> open = false);

        // Sättigung/Helligkeit
        int sx = x + 8, sy = y + 22, sw = 140, sh = 90, cell = 5;
        for (int i = 0; i < sw; i += cell) for (int j = 0; j < sh; j += cell)
            Draw.rect(g, sx + i, sy + j, sx + i + cell, sy + j + cell, Colors.hsv(h, (i + cell / 2f) / sw, 1f - (j + cell / 2f) / sh));
        Draw.border(g, sx - 1, sy - 1, sx + sw + 1, sy + sh + 1, 1, 0xFF000000);
        int kx = sx + Math.round(s * sw), ky = sy + Math.round((1 - v) * sh);
        Draw.border(g, kx - 3, ky - 3, kx + 4, ky + 4, 1, 0xFFFFFFFF);
        ui.hot(sx, sy, sw, sh, () -> {
            ui.drag = (mx, my) -> { s = clamp((mx - sx) / sw); v = 1f - clamp((my - sy) / sh); rainbow = false; push(); };
            ui.drag.to(ui.mx, ui.my);
        });

        // Farbton
        int hx = sx + sw + 8, hw = 12;
        for (int j = 0; j < sh; j += 2) Draw.rect(g, hx, sy + j, hx + hw, sy + j + 2, Colors.hsv(j / (float) sh, 1, 1));
        Draw.border(g, hx - 1, sy - 1, hx + hw + 1, sy + sh + 1, 1, 0xFF000000);
        int hy = sy + Math.round(h * sh);
        Draw.rect(g, hx - 2, hy - 1, hx + hw + 2, hy + 1, 0xFFFFFFFF);
        ui.hot(hx - 2, sy, hw + 4, sh, () -> {
            ui.drag = (mx, my) -> { h = clamp((my - sy) / sh); rainbow = false; push(); };
            ui.drag.to(ui.mx, ui.my);
        });

        int yy = sy + sh + 8;
        if (setting != null && setting.hasAlpha) {
            Draw.textFlat(g, "Deckkraft", sx, yy, Ui.MUTED);
            ui.sliderRaw(sx + 52, yy + 1, 110, a, 0, 1, "cpa", val -> { a = val; push(); });
            Draw.textFlat(g, Math.round(a * 100) + "%", sx + 168, yy, Ui.MUTED);
            yy += 16;
        }

        // Vorlagen
        for (int i = 0; i < PRESETS.length; i++) {
            final int c = PRESETS[i];
            int px = sx + i * 13;
            ui.swatch(px, yy, 10, 10, c, () -> { float[] hsv = Colors.toHsv(c); h = hsv[0]; s = hsv[1]; v = hsv[2]; rainbow = false; push(); });
        }
        yy += 16;

        // Vorschau + Hex + Regenbogen
        ui.swatch(sx, yy, 26, 14, current(), null);
        Draw.textFlat(g, Colors.hex(current()), sx + 32, yy + 3, Ui.TEXT);
        if (setting != null) {
            Draw.textFlat(g, "Regenbogen", sx + 90, yy + 3, Ui.MUTED);
            ui.toggle(sx + 150, yy + 1, rainbow, "cprb", () -> { rainbow = !rainbow; push(); });
        }
    }

    private static float clamp(float f) { return Math.max(0, Math.min(1, f)); }
}
