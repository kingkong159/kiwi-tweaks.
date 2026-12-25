package de.kiwi.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Zeichen-Befehle für das Kiwi-Design. Alle Minecraft-Zeichenaufrufe laufen hier durch. */
public final class Draw {
    private Draw() {}

    /** Globale Deckkraft (Einblenden, Transparenz-Einstellung). */
    public static float alpha = 1f;

    public static Font font() { return Minecraft.getInstance().font; }
    public static int width(String s) { return font().width(s); }

    private static int fa(int c) { return alpha >= 0.999f ? c : Colors.mulAlpha(c, alpha); }

    public static void rect(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int c) {
        int cc = fa(c); if ((cc >>> 24) == 0 || x2 <= x1 || y2 <= y1) return; g.fill(x1, y1, x2, y2, cc);
    }
    public static void vgrad(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int top, int bottom) {
        if (x2 <= x1 || y2 <= y1) return; g.fillGradient(x1, y1, x2, y2, fa(top), fa(bottom));
    }
    public static void hgrad(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int left, int right) {
        int w = Math.max(1, x2 - x1), step = w > 160 ? 3 : 2;
        for (int x = x1; x < x2; x += step) rect(g, x, y1, Math.min(x2, x + step), y2, Colors.lerp(left, right, (x - x1) / (float) w));
    }

    public static void text(GuiGraphicsExtractor g, String s, int x, int y, int c) { if (alpha > 0.05f) g.text(font(), s, x, y, fa(c), true); }
    public static void textFlat(GuiGraphicsExtractor g, String s, int x, int y, int c) { if (alpha > 0.05f) g.text(font(), s, x, y, fa(c), false); }
    public static void center(GuiGraphicsExtractor g, String s, int cx, int y, int c) { text(g, s, cx - width(s) / 2, y, c); }
    public static void scaled(GuiGraphicsExtractor g, String s, float x, float y, int c, float scale) {
        g.pose().pushMatrix(); g.pose().translate(x, y); g.pose().scale(scale, scale);
        text(g, s, 0, 0, c);
        g.pose().popMatrix();
    }

    public static void item(GuiGraphicsExtractor g, ItemStack st, int x, int y) { if (alpha > 0.5f && !st.isEmpty()) g.item(st, x, y); }
    public static void itemScaled(GuiGraphicsExtractor g, ItemStack st, float x, float y, float scale) {
        if (alpha <= 0.5f || st.isEmpty()) return;
        g.pose().pushMatrix(); g.pose().translate(x, y); g.pose().scale(scale, scale);
        g.item(st, 0, 0);
        g.pose().popMatrix();
    }
    /** Item mit Anzahl-Zahl in der Ecke. */
    public static void itemCount(GuiGraphicsExtractor g, ItemStack st, int x, int y) {
        item(g, st, x, y);
        if (st.getCount() > 1) {
            String n = String.valueOf(st.getCount());
            g.pose().pushMatrix(); g.pose().translate(0, 0);
            text(g, n, x + 17 - width(n), y + 9, 0xFFFFFFFF);
            g.pose().popMatrix();
        }
    }

    // ------------------------------------------------------------------ Ebenen
    private static java.lang.reflect.Method stratum;
    private static boolean stratumTried;
    /** Ob „nächste Ebene“ unterstützt wird (dann liegen spätere Zeichnungen sicher über Text und Items). */
    public static boolean layerSupported() {
        if (!stratumTried) {
            stratumTried = true;
            for (java.lang.reflect.Method m : GuiGraphicsExtractor.class.getMethods())
                if (m.getName().equals("nextStratum") && m.getParameterCount() == 0) stratum = m;
        }
        return stratum != null;
    }
    /** Alles, was danach gezeichnet wird, liegt über dem bisher Gezeichneten. */
    public static void layer(GuiGraphicsExtractor g) {
        if (!layerSupported()) return;
        try { stratum.invoke(g); } catch (Throwable t) { stratum = null; }
    }

    public static void clip(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2) { g.enableScissor(x1, y1, x2, y2); }
    public static void unclip(GuiGraphicsExtractor g) { g.disableScissor(); }
    public static void push(GuiGraphicsExtractor g) { g.pose().pushMatrix(); }
    public static void pop(GuiGraphicsExtractor g) { g.pose().popMatrix(); }
    public static void translate(GuiGraphicsExtractor g, float x, float y) { g.pose().translate(x, y); }
    public static void scale(GuiGraphicsExtractor g, float s) { g.pose().scale(s, s); }
    public static void rotate(GuiGraphicsExtractor g, float rad) { g.pose().rotate(rad); }

    // ------------------------------------------------------------------ Formen
    private static int inset(int r, int i) { double d = r - i - 0.5; return (int) Math.round(r - Math.sqrt(Math.max(0, r * r - d * d))); }

    /** Abgerundetes Rechteck mit senkrechtem Verlauf. */
    public static void round(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int r, int top, int bottom) {
        int h = Math.max(1, y2 - y1);
        r = Math.min(r, Math.min((x2 - x1) / 2, h / 2));
        for (int i = 0; i < r; i++) {
            int in = inset(r, i);
            rect(g, x1 + in, y1 + i, x2 - in, y1 + i + 1, Colors.lerp(top, bottom, i / (float) h));
            rect(g, x1 + in, y2 - i - 1, x2 - in, y2 - i, Colors.lerp(top, bottom, (h - i - 1) / (float) h));
        }
        vgrad(g, x1, y1 + r, x2, y2 - r, Colors.lerp(top, bottom, r / (float) h), Colors.lerp(top, bottom, (h - r) / (float) h));
    }
    public static void round(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int r, int c) { round(g, x1, y1, x2, y2, r, c, c); }

    public static void roundBorder(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int r, int c) {
        r = Math.min(r, Math.min((x2 - x1) / 2, (y2 - y1) / 2));
        rect(g, x1 + r, y1, x2 - r, y1 + 1, c); rect(g, x1 + r, y2 - 1, x2 - r, y2, c);
        rect(g, x1, y1 + r, x1 + 1, y2 - r, c); rect(g, x2 - 1, y1 + r, x2, y2 - r, c);
        for (int i = 0; i < r; i++) {
            int in = inset(r, i), in2 = i + 1 < r ? inset(r, i + 1) : 0;
            int a = Math.max(in2, 0), b = Math.max(in, a + 1);
            rect(g, x1 + a, y1 + i, x1 + b, y1 + i + 1, c); rect(g, x2 - b, y1 + i, x2 - a, y1 + i + 1, c);
            rect(g, x1 + a, y2 - i - 1, x1 + b, y2 - i, c); rect(g, x2 - b, y2 - i - 1, x2 - a, y2 - i, c);
        }
    }

    public static void border(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int t, int c) {
        rect(g, x1, y1, x2, y1 + t, c); rect(g, x1, y2 - t, x2, y2, c);
        rect(g, x1, y1 + t, x1 + t, y2 - t, c); rect(g, x2 - t, y1 + t, x2, y2 - t, c);
    }

    /** Weicher Schein außen herum. */
    public static void glow(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int r, int col, int size) {
        for (int i = size; i >= 1; i--) {
            float f = 1f - (i - 1f) / size;
            roundBorder(g, x1 - i, y1 - i, x2 + i, y2 + i, r + i, Colors.withAlpha(col, (int) (70 * f * f) + 4));
        }
    }

    /** Kreis aus Punkten (z. B. für Klick-Wellen). */
    public static void ring(GuiGraphicsExtractor g, float cx, float cy, float rad, int col) {
        int n = Math.max(12, (int) (rad * 1.3f));
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            int x = (int) (cx + Math.cos(a) * rad), y = (int) (cy + Math.sin(a) * rad);
            rect(g, x, y, x + 1, y + 1, col);
        }
    }

    public static void disc(GuiGraphicsExtractor g, int cx, int cy, int r, int col) {
        for (int dy = -r; dy <= r; dy++) {
            int hw = (int) Math.sqrt(Math.max(0, r * r - dy * dy));
            rect(g, cx - hw, cy + dy, cx + hw + 1, cy + dy + 1, col);
        }
    }

    public static String ellipsis(String s, int maxW) {
        if (width(s) <= maxW) return s;
        while (s.length() > 1 && width(s + "…") > maxW) s = s.substring(0, s.length() - 1);
        return s + "…";
    }

    public static List<String> wrap(String text, int maxW) {
        List<String> out = new ArrayList<>();
        if (text == null) return out;
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String t = line.length() == 0 ? word : line + " " + word;
            if (width(t) > maxW && line.length() > 0) { out.add(line.toString()); line = new StringBuilder(word); } else line = new StringBuilder(t);
        }
        if (line.length() > 0) out.add(line.toString());
        return out;
    }
}
