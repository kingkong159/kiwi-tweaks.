package de.kiwi.modules;

import de.kiwi.util.Colors;
import de.kiwi.util.Draw;
import de.kiwi.util.Mc;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.lang.reflect.Field;

/**
 * Totem Pop: Ersetzt die große Totem-Animation durch eine eigene, einstellbare Animation
 * (Größe, Position, Dauer, Farbe, Stil). Erkannt wird das Auslösen über die normale
 * Minecraft-Totem-Anzeige – es werden keine zusätzlichen Daten vom Server gelesen.
 */
public final class TotemModule extends Module {
    public final Setting.Mode style = add(new Setting.Mode("style", "Stil", "Wie der Totem-Pop aussieht", 1,
            "Vanilla", "Kiwi", "Kompakt", "Nur Text", "Aus"));
    public final Setting.Mode animation = add(new Setting.Mode("animation", "Animation", "Bewegung des Totems", 0,
            "Zoom", "Drehen", "Hüpfen", "Einblenden", "Wackeln"))
            .showIf(() -> !style.is("Vanilla") && !style.is("Aus") && !style.is("Nur Text"));
    public final Setting.Slider size = add(new Setting.Slider("size", "Größe", "Größe des Totems", 1f, 0.3f, 3f, 0.05f, "×"))
            .showIf(() -> !style.is("Vanilla") && !style.is("Aus"));
    public final Setting.Slider posX = add(new Setting.Slider("x", "Position X", "Waagerecht (0 = links, 100 = rechts)", 50, 0, 100, 1, "%"))
            .showIf(() -> !style.is("Vanilla") && !style.is("Aus"));
    public final Setting.Slider posY = add(new Setting.Slider("y", "Position Y", "Senkrecht (0 = oben, 100 = unten)", 40, 0, 100, 1, "%"))
            .showIf(() -> !style.is("Vanilla") && !style.is("Aus"));
    public final Setting.Slider duration = add(new Setting.Slider("duration", "Dauer", "Wie lange die Anzeige bleibt", 1.6f, 0.4f, 5f, 0.1f, " s"))
            .showIf(() -> !style.is("Vanilla") && !style.is("Aus"));
    public final Setting.Color color = add(new Setting.Color("color", "Farbe", "Farbe von Ring und Text", 0xFF7ED957, false))
            .showIf(() -> !style.is("Vanilla") && !style.is("Aus"));
    public final Setting.Bool showText = add(new Setting.Bool("text", "Text anzeigen", "„Totem!“ und Zähler anzeigen", true))
            .showIf(() -> !style.is("Vanilla") && !style.is("Aus"));
    public final Setting.Bool ring = add(new Setting.Bool("ring", "Leuchtring", "Ring, der sich ausbreitet", true))
            .showIf(() -> style.is("Kiwi") || style.is("Kompakt"));
    public final Setting.Action preview = add(new Setting.Action("preview", "Vorschau", "Animation jetzt abspielen", this::trigger));

    /** Start der aktuellen Animation (ms), 0 = keine. */
    public long popStart;
    public int pops;
    private ItemStack popItem = new ItemStack(Items.TOTEM_OF_UNDYING);
    private Field ticksField, itemField;
    private boolean fieldsTried;
    private int lastTicks;
    private int lastTotems = -1;
    private float lastHealth = -1;

    public TotemModule() { super("totem", "Totem Pop", "Eigene Totem-Animation mit Größe, Position, Farbe und Stil.", Category.TOTEM, true); }

    @Override public boolean hasCustomPanel() { return true; }

    @Override public void onKeyPressed() { trigger(); }
    @Override public String keyHint() { return "Spielt die Totem-Animation als Vorschau ab"; }

    public void trigger() { popStart = System.currentTimeMillis(); }

    private void findFields() {
        fieldsTried = true;
        Object gr = Mc.mc().gameRenderer;
        ticksField = Mc.field(gr.getClass(), "itemActivationTicks");
        itemField = Mc.field(gr.getClass(), "itemActivationItem");
    }

    @Override
    public void tick() {
        Player p = Mc.mc().player;
        if (p == null) { lastTotems = -1; return; }
        if (p.isDeadOrDying() || p.getHealth() <= 0) pops = 0;
        if (!fieldsTried) findFields();
        if (ticksField != null) {
            try {
                Object gr = Mc.mc().gameRenderer;
                int t = ticksField.getInt(gr);
                if (t > lastTicks && t > 0) onPop(itemField != null ? (ItemStack) itemField.get(gr) : null);
                if (!style.is("Vanilla") && t > 0) { ticksField.setInt(gr, 0); t = 0; }
                lastTicks = t;
            } catch (Throwable e) { ticksField = null; }
        } else {
            // Ersatz-Erkennung: Totem in der Hand verschwindet, während du fast tot warst
            int totems = count(p.getMainHandItem()) + count(p.getOffhandItem());
            if (lastTotems > totems && lastHealth >= 0 && lastHealth <= 8f) onPop(null);
            lastTotems = totems;
            lastHealth = p.getHealth();
        }
    }

    private static int count(ItemStack s) { return s.is(Items.TOTEM_OF_UNDYING) ? s.getCount() : 0; }

    private void onPop(ItemStack item) {
        pops++;
        if (item != null && !item.isEmpty()) popItem = item.copy();
        if (!style.is("Vanilla")) trigger();
    }

    @Override
    public void renderHud(GuiGraphicsExtractor g) {
        if (popStart == 0 || style.is("Vanilla") || style.is("Aus")) return;
        int w = g.guiWidth(), h = g.guiHeight();
        if (!draw(g, 0, 0, w, h)) popStart = 0;
    }

    /** Zeichnet die Animation in den Bereich (auch für die Vorschau im Menü). Gibt false zurück, wenn sie vorbei ist. */
    public boolean draw(GuiGraphicsExtractor g, int bx, int by, int bw, int bh) {
        float t = (System.currentTimeMillis() - popStart) / (duration.value * 1000f);
        if (t >= 1f || popStart == 0) return false;
        float cx = bx + bw * posX.value / 100f, cy = by + bh * posY.value / 100f;
        float fadeIn = Math.min(1f, t * 8f), fadeOut = t > 0.75f ? 1f - (t - 0.75f) / 0.25f : 1f;
        float a = fadeIn * fadeOut;
        int col = color.opaque();
        float base = 16f * 3f * size.value * (style.is("Kompakt") ? 0.55f : 1f);
        float old = Draw.alpha;
        Draw.alpha = old * a;

        if (ring.value && (style.is("Kiwi") || style.is("Kompakt"))) {
            float rp = Math.min(1f, t * 2.2f);
            Draw.ring(g, cx, cy, base * 0.4f + base * 0.9f * rp, Colors.withAlpha(col, (int) (220 * (1 - rp))));
            Draw.ring(g, cx, cy, base * 0.3f + base * 0.6f * rp, Colors.withAlpha(col, (int) (160 * (1 - rp))));
            for (int i = 0; i < 10; i++) {
                double ang = i * Math.PI / 5 + t * 2;
                float d = base * 0.4f + base * 1.1f * rp;
                int px = (int) (cx + Math.cos(ang) * d), py = (int) (cy + Math.sin(ang) * d);
                Draw.rect(g, px - 1, py - 1, px + 2, py + 2, Colors.withAlpha(Colors.lighten(col, 0.4f), (int) (255 * (1 - rp))));
            }
        }

        if (!style.is("Nur Text")) {
            float s = base / 16f, rot = 0, dx = 0, dy = 0;
            switch (animation.get()) {
                case "Zoom": s *= t < 0.15f ? 0.2f + 0.8f * (float) de.kiwi.util.Anim.easeOutBack(t / 0.15f) : 1f; break;
                case "Drehen": rot = (float) (t * Math.PI * 4 * (1 - t * 0.5)); s *= Math.min(1f, t * 6f); break;
                case "Hüpfen": dy = (float) -Math.abs(Math.sin(t * Math.PI * 3)) * base * 0.5f * (1 - t); break;
                case "Einblenden": s *= 0.85f + 0.15f * Math.min(1f, t * 3f); break;
                case "Wackeln": rot = (float) (Math.sin(t * 40) * 0.25 * (1 - t)); break;
                default: break;
            }
            Draw.push(g);
            Draw.translate(g, cx + dx, cy + dy);
            if (rot != 0) Draw.rotate(g, rot);
            Draw.scale(g, s);
            Draw.item(g, popItem, -8, -8);
            Draw.pop(g);
        }

        if (showText.value) {
            String txt = "Totem!" + (pops > 0 ? "  #" + pops : "");
            float ts = style.is("Nur Text") ? 2f * size.value : 1.2f;
            float tw = Draw.width(txt) * ts;
            float ty = style.is("Nur Text") ? cy - 4 * ts : cy + base * 0.55f + 4;
            Draw.scaled(g, txt, cx - tw / 2, ty, col, ts);
        }
        Draw.alpha = old;
        return true;
    }
}
