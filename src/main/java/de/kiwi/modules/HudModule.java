package de.kiwi.modules;

import de.kiwi.util.Colors;
import de.kiwi.util.Draw;
import de.kiwi.util.Mc;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Gemeinsame Basis für kleine HUD-Anzeigen mit Position, Größe und Hintergrund. */
public abstract class HudModule extends Module {
    public final Setting.Slider x, y, scale;
    public final Setting.Bool background;
    public final Setting.Color textColor;

    protected HudModule(String id, String name, String desc, Category c, boolean on, float dx, float dy) {
        super(id, name, desc, c, on);
        x = add(new Setting.Slider("x", "Position X", "Waagerecht in Prozent", dx, 0, 100, 0.5f, "%"));
        y = add(new Setting.Slider("y", "Position Y", "Senkrecht in Prozent", dy, 0, 100, 0.5f, "%"));
        scale = add(new Setting.Slider("scale", "Größe", "Größe der Anzeige", 1f, 0.5f, 2.5f, 0.05f, "×"));
        background = add(new Setting.Bool("background", "Hintergrund", "Dunkler, abgerundeter Hintergrund", true));
        textColor = add(new Setting.Color("text_color", "Textfarbe", "Farbe der Schrift", 0xFFFFFFFF, false));
    }

    /** Größe des Inhalts in unskalierten Pixeln. */
    protected abstract int[] size();
    /** Inhalt bei (0,0) zeichnen. */
    protected abstract void content(GuiGraphicsExtractor g);

    @Override
    public void renderHud(GuiGraphicsExtractor g) {
        if (Mc.mc().player == null) return;
        int[] s = size();
        if (s == null) return;
        float sc = scale.value;
        int w = g.guiWidth(), h = g.guiHeight();
        float px = (w - s[0] * sc) * x.value / 100f, py = (h - s[1] * sc) * y.value / 100f;
        Draw.push(g);
        Draw.translate(g, px, py);
        Draw.scale(g, sc);
        if (background.value) {
            Draw.round(g, -3, -3, s[0] + 3, s[1] + 3, 4, 0xB0141A14, 0xB00E120E);
            Draw.roundBorder(g, -3, -3, s[0] + 3, s[1] + 3, 4, Colors.withAlpha(Modules.GENERAL.accent(), 120));
        }
        content(g);
        Draw.pop(g);
    }
}
