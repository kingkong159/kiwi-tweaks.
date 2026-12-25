package de.kiwi.gui;

import de.kiwi.modules.Modules;
import de.kiwi.modules.Setting;
import de.kiwi.util.Anim;
import de.kiwi.util.Colors;
import de.kiwi.util.Draw;
import de.kiwi.util.Mc;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

/**
 * Kleines Bedien-Werkzeug für alle Kiwi-Fenster: Klickflächen, Knöpfe, Schalter, Regler.
 * Klicks werden am Ende des Zeichnens verarbeitet (so funktionieren sie zuverlässig in 26.x).
 */
public final class Ui {
    public interface Drag { void to(float mx, float my); }
    private record Hot(float x, float y, float w, float h, Runnable action, Runnable right) {
        boolean in(float mx, float my) { return mx >= x && my >= y && mx < x + w && my < y + h; }
    }

    // Farben
    public static final int BG = 0xFF14171B, BG2 = 0xFF0F1114, PANEL = 0xFF1B1F24, PANEL_HI = 0xFF232830, LINE = 0xFF2C323A,
            TEXT = 0xFFEDEFF2, MUTED = 0xFF8C96A3, DIM = 0xFF5B636E, RED = 0xFFFF5C5C, YELLOW = 0xFFFFC94D;

    public GuiGraphicsExtractor g;
    public float mx = -1, my = -1;           // Maus in lokalen Koordinaten
    public final Anim anim = new Anim();
    private final List<Hot> hots = new ArrayList<>();
    public Drag drag;
    public boolean pendingLeft, pendingRight, eventDown;
    private long lastClick;
    public String tooltip;
    /** Bereich, in dem Klicks erlaubt sind (z. B. sichtbarer Teil einer Liste). Null = überall. */
    public float[] clipArea;

    public int accent() { return Modules.GENERAL.accent(); }

    public void begin(GuiGraphicsExtractor g, float mx, float my) {
        this.g = g; this.mx = mx; this.my = my;
        hots.clear(); tooltip = null; clipArea = null;
        anim.enabled = Modules.GENERAL.animations.value;
        anim.frame();
    }

    public boolean over(float x, float y, float w, float h) {
        if (clipArea != null && (mx < clipArea[0] || my < clipArea[1] || mx >= clipArea[2] || my >= clipArea[3])) return false;
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    public void hot(float x, float y, float w, float h, Runnable r) { hot(x, y, w, h, r, null); }
    public void hot(float x, float y, float w, float h, Runnable r, Runnable right) {
        if (clipArea != null) {
            float x1 = Math.max(x, clipArea[0]), y1 = Math.max(y, clipArea[1]), x2 = Math.min(x + w, clipArea[2]), y2 = Math.min(y + h, clipArea[3]);
            if (x2 <= x1 || y2 <= y1) return;
            hots.add(new Hot(x1, y1, x2 - x1, y2 - y1, r, right));
        } else hots.add(new Hot(x, y, w, h, r, right));
    }
    /** Fängt alle Klicks in einem Bereich ab (z. B. Hintergrund eines Dialogs). */
    public void blocker(float x, float y, float w, float h) { hots.add(new Hot(x, y, w, h, () -> { }, () -> { })); }

    /** Am Ende des Zeichnens: Ziehen und Klicks abarbeiten. Gibt true zurück, wenn ein Klick verarbeitet wurde. */
    public boolean end() {
        Boolean polled = Mc.leftDown();
        boolean down = polled != null ? polled : eventDown;
        if (drag != null) { if (down || pendingLeft) drag.to(mx, my); else { drag = null; de.kiwi.config.Config.markDirty(); } }
        boolean handled = false;
        if (pendingLeft || pendingRight) {
            boolean right = pendingRight && !pendingLeft;
            pendingLeft = pendingRight = false;
            long t = System.currentTimeMillis();
            if (t - lastClick > 60) {
                lastClick = t;
                for (int i = hots.size() - 1; i >= 0; i--) {
                    Hot h = hots.get(i);
                    if (h.in(mx, my)) {
                        Runnable r = right ? h.right() : h.action();
                        if (r != null) {
                            try { r.run(); } catch (Throwable e) { e.printStackTrace(); }
                            handled = true;
                        }
                        break;
                    }
                }
            }
        }
        if (drag != null && !down && polled != null && !handled) { drag = null; de.kiwi.config.Config.markDirty(); }
        return handled;
    }

    // ================================================================== Bausteine
    public void tip(float x, float y, float w, float h, String text) {
        if (text != null && !text.isEmpty() && Modules.GENERAL.tooltips.value && over(x, y, w, h)) tooltip = text;
    }

    public void drawTooltip(float maxX, float maxY) {
        if (tooltip == null) return;
        List<String> lines = Draw.wrap(tooltip, 170);
        int w = 0; for (String l : lines) w = Math.max(w, Draw.width(l));
        int x = (int) mx + 10, y = (int) my + 12, h = lines.size() * 10 + 6;
        if (x + w + 10 > maxX) x = (int) mx - w - 14;
        if (y + h > maxY) y = (int) my - h - 4;
        Draw.round(g, x, y, x + w + 10, y + h, 4, 0xF5101318);
        Draw.roundBorder(g, x, y, x + w + 10, y + h, 4, Colors.withAlpha(accent(), 160));
        for (int i = 0; i < lines.size(); i++) Draw.text(g, lines.get(i), x + 5, y + 4 + i * 10, TEXT);
    }

    /** Normaler Knopf. kind: 0 = grau, 1 = Akzent, 2 = rot */
    public void button(float fx, float fy, float fw, float fh, String label, int kind, Runnable action) {
        int x = (int) fx, y = (int) fy, w = (int) fw, h = (int) fh;
        boolean hv = over(x, y, w, h);
        float hvA = anim.to("btn" + x + "," + y + label, hv ? 1f : 0f, 14f);
        int base = kind == 1 ? accent() : kind == 2 ? 0xFFD64545 : PANEL_HI;
        int top = Colors.lighten(base, 0.08f + 0.12f * hvA), bot = Colors.darken(base, kind == 0 ? 0.05f : 0.18f);
        Draw.round(g, x, y, x + w, y + h, 4, top, bot);
        Draw.roundBorder(g, x, y, x + w, y + h, 4, kind == 0 ? Colors.lerp(LINE, accent(), hvA * 0.7f) : Colors.lighten(base, 0.25f));
        int tc = kind == 1 ? 0xFF0E140C : TEXT;
        Draw.textFlat(g, label, x + (w - Draw.width(label)) / 2, y + (h - 8) / 2, tc);
        if (action != null) hot(x, y, w, h, action);
    }

    /** An/Aus-Schalter (26×13). */
    public void toggle(float fx, float fy, boolean on, String key, Runnable action) {
        int x = (int) fx, y = (int) fy, w = 24, h = 12;
        float p = anim.to("tg" + key, on ? 1f : 0f, 16f);
        int bg = Colors.lerp(0xFF3A414B, accent(), p);
        Draw.round(g, x, y, x + w, y + h, 6, Colors.lighten(bg, 0.1f), Colors.darken(bg, 0.1f));
        int kx = x + 2 + Math.round(p * (w - h));
        Draw.disc(g, kx + 4, y + 6, 4, over(x, y, w, h) ? 0xFFFFFFFF : 0xFFE6E9EE);
        hot(x - 2, y - 2, w + 4, h + 4, action);
    }

    /** Schieberegler für eine Einstellung. */
    public void slider(float x, float y, float w, Setting.Slider s) {
        sliderRaw(x, y, w, s.value, s.min, s.max, "sl" + s.hashCode(), v -> s.set(v));
    }

    public interface FloatSet { void set(float v); }

    public void sliderRaw(float fx, float fy, float fw, float value, float min, float max, String key, FloatSet set) {
        int x = (int) fx, y = (int) fy, w = (int) fw;
        float p = (value - min) / (max - min);
        float pa = anim.to(key, p, 20f);
        boolean hv = over(x - 2, y - 4, w + 4, 12);
        Draw.round(g, x, y + 1, x + w, y + 5, 2, 0xFF2C323A);
        int fill = x + Math.round(pa * w);
        Draw.hgrad(g, x, y + 1, Math.max(x + 1, fill), y + 5, Colors.darken(accent(), 0.25f), accent());
        Draw.disc(g, fill, y + 3, hv ? 5 : 4, 0xFFFFFFFF);
        Draw.disc(g, fill, y + 3, 2, accent());
        hot(x - 4, y - 5, w + 8, 14, () -> {
            drag = (mx, my) -> set.set(min + Math.max(0, Math.min(1, (mx - x) / w)) * (max - min));
            drag.to(mx, my);
        });
    }

    /** Auswahl mit Pfeilen: ‹ Wert › */
    public void mode(float fx, float fy, float fw, Setting.Mode m) {
        int x = (int) fx, y = (int) fy, w = (int) fw;
        boolean hv = over(x, y, w, 14);
        Draw.round(g, x, y, x + w, y + 14, 4, hv ? PANEL_HI : 0xFF20252B);
        Draw.roundBorder(g, x, y, x + w, y + 14, 4, hv ? Colors.withAlpha(accent(), 180) : LINE);
        Draw.textFlat(g, "‹", x + 4, y + 3, hv ? accent() : MUTED);
        Draw.textFlat(g, "›", x + w - 8, y + 3, hv ? accent() : MUTED);
        String v = Draw.ellipsis(m.get(), w - 22);
        Draw.textFlat(g, v, x + (w - Draw.width(v)) / 2, y + 3, TEXT);
        hot(x, y, 14, 14, () -> { m.prev(); de.kiwi.config.Config.markDirty(); });
        hot(x + 14, y, w - 14, 14, () -> { m.next(); de.kiwi.config.Config.markDirty(); }, () -> { m.prev(); de.kiwi.config.Config.markDirty(); });
    }

    /** Farbfeld (klick öffnet die Farbauswahl). */
    public void swatch(float fx, float fy, float fw, float fh, int color, Runnable action) {
        int x = (int) fx, y = (int) fy, w = (int) fw, h = (int) fh;
        for (int i = 0; i < w; i += 4) for (int j = 0; j < h; j += 4)
            Draw.rect(g, x + i, y + j, Math.min(x + w, x + i + 4), Math.min(y + h, y + j + 4), ((i + j) / 4) % 2 == 0 ? 0xFF888888 : 0xFF555555);
        Draw.rect(g, x, y, x + w, y + h, color);
        Draw.border(g, x - 1, y - 1, x + w + 1, y + h + 1, 1, over(x, y, w, h) ? 0xFFFFFFFF : 0xFF000000);
        if (action != null) hot(x - 1, y - 1, w + 2, h + 2, action);
    }

    /** Textfeld (nur Anzeige; Eingabe kommt über das Fenster). */
    public void textField(float fx, float fy, float fw, float fh, String text, String placeholder, boolean focused, Runnable onClick) {
        int x = (int) fx, y = (int) fy, w = (int) fw, h = (int) fh;
        boolean hv = over(x, y, w, h);
        Draw.round(g, x, y, x + w, y + h, 4, 0xFF0E1013);
        Draw.roundBorder(g, x, y, x + w, y + h, 4, focused ? accent() : hv ? 0xFF4A525C : LINE);
        String shown = text.isEmpty() && !focused ? placeholder : text;
        int tc = text.isEmpty() && !focused ? DIM : TEXT;
        String vis = shown;
        while (Draw.width(vis) > w - 12 && vis.length() > 0) vis = vis.substring(1);
        Draw.textFlat(g, vis, x + 5, y + (h - 8) / 2, tc);
        if (focused && (System.currentTimeMillis() / 500) % 2 == 0)
            Draw.rect(g, x + 5 + Draw.width(text.isEmpty() ? "" : vis), y + 3, x + 6 + Draw.width(text.isEmpty() ? "" : vis), y + h - 3, accent());
        if (onClick != null) hot(x, y, w, h, onClick);
    }

    /** Kleiner Symbol-Knopf (z. B. ⟲ oder ✕). */
    public void icon(float fx, float fy, String icon, String tip, Runnable action) {
        int x = (int) fx, y = (int) fy;
        boolean hv = over(x, y, 14, 14);
        if (hv) Draw.round(g, x, y, x + 14, y + 14, 4, PANEL_HI);
        Draw.textFlat(g, icon, x + 7 - Draw.width(icon) / 2, y + 3, hv ? accent() : MUTED);
        tip(x, y, 14, 14, tip);
        if (action != null) hot(x, y, 14, 14, action);
    }

    /** Das Kiwi-Logo (Scheibe mit Kernen). */
    public static void kiwiLogo(GuiGraphicsExtractor g, int cx, int cy, int r) {
        Draw.disc(g, cx, cy, r, Colors.SKIN);
        Draw.disc(g, cx, cy, r - 1, 0xFF6DBE45);
        Draw.disc(g, cx, cy, r - 2, Colors.KIWI);
        Draw.disc(g, cx, cy, Math.max(1, r / 3), Colors.KIWI_LIGHT);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            int sx = (int) Math.round(cx + Math.cos(a) * r * 0.55), sy = (int) Math.round(cy + Math.sin(a) * r * 0.55);
            Draw.rect(g, sx, sy, sx + 1, sy + 1, Colors.SEED);
        }
    }
}
