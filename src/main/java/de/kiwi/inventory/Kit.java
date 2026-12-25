package de.kiwi.inventory;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.kiwi.util.Mc;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Ein Kit = gespeicherte Belegung des Inventars.
 * Plätze 0–8 Hotbar, 9–35 Inventar, 36 Schuhe, 37 Hose, 38 Brustplatte, 39 Helm, 40 Nebenhand.
 */
public final class Kit {
    public static final int SLOTS = 41;
    public String name;
    public String icon = "";               // Item-ID fürs Symbol ("" = automatisch)
    public final String[] items = new String[SLOTS];
    public final int[] counts = new int[SLOTS];

    public Kit(String name) { this.name = name; clear(); }

    public void clear() { for (int i = 0; i < SLOTS; i++) { items[i] = ""; counts[i] = 0; } }

    public boolean isEmpty() { for (String s : items) if (!s.isEmpty()) return false; return true; }

    public String iconId() {
        if (!icon.isEmpty()) return icon;
        for (int i = 0; i < 9; i++) if (!items[i].isEmpty()) return items[i];
        for (String s : items) if (!s.isEmpty()) return s;
        return "minecraft:chest";
    }

    public void capture(Inventory inv) {
        for (int i = 0; i < SLOTS; i++) {
            ItemStack s = i < inv.getContainerSize() ? inv.getItem(i) : ItemStack.EMPTY;
            items[i] = s.isEmpty() ? "" : Mc.id(s);
            counts[i] = s.isEmpty() ? 0 : s.getCount();
        }
    }

    public JsonObject save() {
        JsonObject o = new JsonObject();
        o.addProperty("name", name);
        o.addProperty("icon", icon);
        JsonArray a = new JsonArray();
        for (int i = 0; i < SLOTS; i++) {
            JsonObject e = new JsonObject();
            e.addProperty("id", items[i]); e.addProperty("n", counts[i]);
            a.add(e);
        }
        o.add("slots", a);
        return o;
    }

    public static Kit load(JsonObject o, String fallback) {
        Kit k = new Kit(o.has("name") ? o.get("name").getAsString() : fallback);
        if (o.has("icon")) k.icon = o.get("icon").getAsString();
        if (o.has("slots")) {
            JsonArray a = o.getAsJsonArray("slots");
            for (int i = 0; i < Math.min(SLOTS, a.size()); i++) {
                JsonObject e = a.get(i).getAsJsonObject();
                k.items[i] = e.has("id") ? e.get("id").getAsString() : "";
                k.counts[i] = e.has("n") ? e.get("n").getAsInt() : 0;
            }
        }
        return k;
    }

    /** Menü-Platz im Spieler-Inventarfenster (InventoryMenu) für einen Kit-Platz. */
    public static int menuSlot(int i) {
        if (i < 9) return 36 + i;
        if (i < 36) return i;
        switch (i) { case 36: return 8; case 37: return 7; case 38: return 6; case 39: return 5; default: return 45; }
    }

    public static String slotName(int i) {
        if (i < 9) return "Hotbar " + (i + 1);
        if (i < 36) return "Inventar " + (i - 8);
        switch (i) { case 36: return "Schuhe"; case 37: return "Hose"; case 38: return "Brust"; case 39: return "Helm"; default: return "Nebenhand"; }
    }
}
