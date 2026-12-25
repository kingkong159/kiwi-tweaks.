package de.kiwi.modules;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.kiwi.util.Colors;
import de.kiwi.util.Draw;
import de.kiwi.util.Mc;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Inventory Highlight: ausgewählte Items in allen Inventaren farbig hervorheben. */
public final class HighlightModule extends Module {
    public static final String[] GROUPS = {"PvP", "Essen", "Blöcke", "Wertvoll", "Sonstiges"};

    public static final class Entry {
        public String id; public int color; public String group;
        public Entry(String id, int color, String group) { this.id = id; this.color = color; this.group = group; }
    }

    public final List<Entry> entries = new ArrayList<>();
    public final Setting.Mode style = add(new Setting.Mode("style", "Stil", "Aussehen der Markierung", 0, "Rahmen", "Füllung", "Ecken", "Leuchten", "Punkt"));
    public final Setting.Slider thickness = add(new Setting.Slider("thickness", "Rahmendicke", "Dicke des Rahmens", 1, 1, 4, 1, " px"))
            .showIf(() -> style.is("Rahmen") || style.is("Ecken") || style.is("Leuchten"));
    public final Setting.Slider opacity = add(new Setting.Slider("opacity", "Deckkraft", "Wie kräftig die Farbe ist", 0.8f, 0.1f, 1f, 0.05f, ""));
    public final Setting.Bool pulse = add(new Setting.Bool("pulse", "Pulsieren", "Markierung pulsiert leicht", false));
    public final Setting.Color defaultColor = add(new Setting.Color("default_color", "Standardfarbe", "Farbe für neu hinzugefügte Items", 0xFF7ED957, false));

    /** Welche Gruppen gerade angezeigt werden. */
    public final Map<String, Boolean> groupOn = new HashMap<>();
    private Map<String, Entry> lookup;

    public HighlightModule() {
        super("highlight", "Inventory Highlight", "Wichtige Items in jedem Inventar farbig markieren.", Category.HIGHLIGHT, true);
        for (String g : GROUPS) groupOn.put(g, true);
    }

    @Override public boolean hasCustomPanel() { return true; }

    public Entry find(String id) { for (Entry e : entries) if (e.id.equals(id)) return e; return null; }
    public void add(String id, String group) {
        if (find(id) != null) return;
        entries.add(new Entry(id, defaultColor.opaque(), group));
        lookup = null;
    }
    public void remove(Entry e) { entries.remove(e); lookup = null; }
    public void changed() { lookup = null; }

    private Map<String, Entry> lookup() {
        if (lookup == null) {
            lookup = new HashMap<>();
            for (Entry e : entries) if (groupOn.getOrDefault(e.group, true)) lookup.put(e.id, e);
        }
        return lookup;
    }

    /** Nach dem Zeichnen eines Inventars aufgerufen. */
    public void renderScreen(AbstractContainerScreen<?> screen, GuiGraphicsExtractor g) {
        if (!enabled || entries.isEmpty()) return;
        Map<String, Entry> map = lookup();
        if (map.isEmpty()) return;
        int left = Mc.intField(screen, "leftPos", (screen.width - 176) / 2);
        int top = Mc.intField(screen, "topPos", (screen.height - 166) / 2);
        float a = opacity.value * (pulse.value ? 0.65f + 0.35f * (float) Math.sin(System.currentTimeMillis() / 250.0) : 1f);
        float old = Draw.alpha;
        Draw.alpha = 1f;
        for (Slot s : screen.getMenu().slots) {
            ItemStack st = s.getItem();
            if (st.isEmpty()) continue;
            Entry e = map.get(Mc.id(st));
            if (e == null) continue;
            drawMark(g, left + s.x, top + s.y, e.color, a);
        }
        Draw.alpha = old;
    }

    /** Zeichnet die Markierung für ein 16×16-Feld (auch für die Vorschau). */
    public void drawMark(GuiGraphicsExtractor g, int x, int y, int color, float a) {
        int t = Math.round(thickness.value);
        int c = Colors.withAlpha(color, (int) (255 * a));
        switch (style.get()) {
            case "Füllung": Draw.rect(g, x, y, x + 16, y + 16, Colors.withAlpha(color, (int) (110 * a))); break;
            case "Ecken": {
                int l = 5;
                Draw.rect(g, x - 1, y - 1, x - 1 + l, y - 1 + t, c); Draw.rect(g, x - 1, y - 1, x - 1 + t, y - 1 + l, c);
                Draw.rect(g, x + 17 - l, y - 1, x + 17, y - 1 + t, c); Draw.rect(g, x + 17 - t, y - 1, x + 17, y - 1 + l, c);
                Draw.rect(g, x - 1, y + 17 - t, x - 1 + l, y + 17, c); Draw.rect(g, x - 1, y + 17 - l, x - 1 + t, y + 17, c);
                Draw.rect(g, x + 17 - l, y + 17 - t, x + 17, y + 17, c); Draw.rect(g, x + 17 - t, y + 17 - l, x + 17, y + 17, c);
                break;
            }
            case "Leuchten": {
                for (int i = 0; i < 3; i++) Draw.border(g, x - 1 - i, y - 1 - i, x + 17 + i, y + 17 + i, 1, Colors.withAlpha(color, (int) ((150 - i * 45) * a)));
                Draw.rect(g, x, y, x + 16, y + 16, Colors.withAlpha(color, (int) (45 * a)));
                break;
            }
            case "Punkt": Draw.disc(g, x + 13, y + 3, 2, c); break;
            default: Draw.border(g, x - 1 + (t > 1 ? 0 : 0), y - 1, x + 17, y + 17, t, c);
        }
    }

    @Override
    protected void saveExtra(JsonObject o) {
        JsonArray a = new JsonArray();
        for (Entry e : entries) {
            JsonObject j = new JsonObject();
            j.addProperty("id", e.id); j.addProperty("color", e.color); j.addProperty("group", e.group);
            a.add(j);
        }
        o.add("items", a);
        JsonObject g = new JsonObject();
        groupOn.forEach(g::addProperty);
        o.add("groups", g);
    }

    @Override
    protected void loadExtra(JsonObject o) {
        entries.clear();
        if (o.has("items")) for (var el : o.getAsJsonArray("items")) {
            JsonObject j = el.getAsJsonObject();
            entries.add(new Entry(j.get("id").getAsString(), j.has("color") ? j.get("color").getAsInt() : 0xFF7ED957, j.has("group") ? j.get("group").getAsString() : "Sonstiges"));
        }
        if (o.has("groups")) for (var e : o.getAsJsonObject("groups").entrySet()) groupOn.put(e.getKey(), e.getValue().getAsBoolean());
        lookup = null;
    }

    @Override
    public void resetSettings() { super.resetSettings(); entries.clear(); for (String g : GROUPS) groupOn.put(g, true); lookup = null; }
}
