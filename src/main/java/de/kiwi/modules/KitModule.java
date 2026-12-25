package de.kiwi.modules;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.kiwi.inventory.Kit;
import de.kiwi.inventory.KitSorter;
import de.kiwi.util.Mc;

/** Inventory Kit Manager: 19 Kit-Speicherplätze + „Missing Items“-Knopf im Inventar. */
public final class KitModule extends Module {
    public static final int COUNT = 19;
    public final Kit[] kits = new Kit[COUNT];
    public int active = 0;

    public final Setting.Bool button = add(new Setting.Bool("button", "„Kit“-Knopf im Inventar", "Zeigt neben dem Inventar den Missing-Items-Knopf", true));
    public final Setting.Slider speed = add(new Setting.Slider("speed", "Sortier-Tempo", "Klicks pro Tick beim Einräumen (kleiner = unauffälliger)", 2, 1, 6, 1, ""));
    public final Setting.Bool autoClose = add(new Setting.Bool("hint", "Hinweise anzeigen", "Meldungen in der Aktionsleiste anzeigen", true));

    public KitModule() {
        super("kits", "Kit Manager", "19 Inventar-Kits speichern, laden und fehlende Items finden.", Category.INVENTORY, true);
        for (int i = 0; i < COUNT; i++) kits[i] = new Kit("Kit " + (i + 1));
    }

    @Override public boolean hasCustomPanel() { return true; }

    @Override public void onKeyPressed() { if (Mc.mc().player != null) Mc.setScreen(new de.kiwi.gui.MissingItemsScreen(null)); }
    @Override public String keyHint() { return "Öffnet „Missing Items“ für das aktive Kit"; }

    public Kit activeKit() { return kits[Math.max(0, Math.min(COUNT - 1, active))]; }

    public void saveCurrent(int i) {
        if (Mc.mc().player == null) { Mc.actionbar("Nur in einer Welt möglich"); return; }
        kits[i].capture(Mc.mc().player.getInventory());
        active = i;
        de.kiwi.config.Config.save();
        if (autoClose.value) Mc.actionbar("§aKit „" + kits[i].name + "“ gespeichert");
    }

    public void load(int i) {
        if (kits[i].isEmpty()) { Mc.actionbar("§cDieses Kit ist leer"); return; }
        active = i;
        KitSorter.start(kits[i], Math.round(speed.value));
        if (!(Mc.screen() instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen) && Mc.mc().player != null)
            Mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(Mc.mc().player));
    }

    public void delete(int i) {
        kits[i] = new Kit("Kit " + (i + 1));
        de.kiwi.config.Config.save();
    }

    @Override
    protected void saveExtra(JsonObject o) {
        JsonArray a = new JsonArray();
        for (Kit k : kits) a.add(k.save());
        o.add("kits", a);
        o.addProperty("active", active);
    }

    @Override
    protected void loadExtra(JsonObject o) {
        if (o.has("kits")) {
            JsonArray a = o.getAsJsonArray("kits");
            for (int i = 0; i < Math.min(COUNT, a.size()); i++) kits[i] = Kit.load(a.get(i).getAsJsonObject(), "Kit " + (i + 1));
        }
        if (o.has("active")) active = o.get("active").getAsInt();
    }

    @Override
    public void resetSettings() {
        // Kits werden absichtlich NICHT gelöscht – nur die Einstellungen
        for (Setting s : settings) s.reset();
    }
}
