package de.kiwi.modules;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

/** Grundbaustein für jede Funktion der Mod. */
public abstract class Module {
    public final String id, name, desc;
    public final Category category;
    public boolean enabled;
    private final boolean defEnabled;
    public final List<Setting> settings = new ArrayList<>();
    public KeyMapping key;           // Taste zum An-/Ausschalten (über das Kiwi-Menü änderbar)

    protected Module(String id, String name, String desc, Category category, boolean enabled) {
        this.id = id; this.name = name; this.desc = desc; this.category = category; this.enabled = enabled; this.defEnabled = enabled;
    }

    protected <T extends Setting> T add(T s) { settings.add(s); return s; }

    public void toggle() { setEnabled(!enabled); }
    public void setEnabled(boolean on) {
        if (on == enabled) return;
        enabled = on;
        if (on) onEnable(); else onDisable();
    }

    // Haken, die Module bei Bedarf überschreiben
    /** Was die Modul-Taste macht (Standard: an/aus). */
    public void onKeyPressed() {
        toggle();
        de.kiwi.util.Mc.actionbar("§fKiwi: " + name + " " + (enabled ? "§aAN" : "§cAUS"));
        de.kiwi.config.Config.markDirty();
    }
    public String keyHint() { return "Schaltet „" + name + "“ an/aus"; }

    public void onEnable() { }
    public void onDisable() { }
    public void tick() { }
    public void renderHud(GuiGraphicsExtractor g) { }
    /** Ob das Modul ein eigenes, großes Einstellungs-Feld im Menü hat (statt einer einfachen Liste). */
    public boolean hasCustomPanel() { return false; }

    public JsonObject save() {
        JsonObject o = new JsonObject();
        o.addProperty("enabled", enabled);
        JsonObject s = new JsonObject();
        for (Setting st : settings) { JsonElement e = st.save(); if (e != null) s.add(st.id, e); }
        o.add("settings", s);
        saveExtra(o);
        return o;
    }

    public void load(JsonObject o) {
        if (o == null) return;
        if (o.has("enabled")) enabled = o.get("enabled").getAsBoolean();
        JsonObject s = o.has("settings") ? o.getAsJsonObject("settings") : null;
        if (s != null) for (Setting st : settings) st.load(s.get(st.id));
        loadExtra(o);
    }

    protected void saveExtra(JsonObject o) { }
    protected void loadExtra(JsonObject o) { }

    public void resetSettings() {
        for (Setting s : settings) s.reset();
        enabled = defEnabled;
    }
}
