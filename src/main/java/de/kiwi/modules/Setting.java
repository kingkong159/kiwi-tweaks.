package de.kiwi.modules;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import de.kiwi.util.Colors;

/** Eine Einstellung eines Moduls. Alle Arten stehen hier als kleine Unterklassen. */
public abstract class Setting {
    public final String id, name, desc;
    /** Nur anzeigen, wenn diese Bedingung stimmt (z. B. Farbe nur bei Stil „Farbig“). */
    public java.util.function.BooleanSupplier visible = () -> true;

    protected Setting(String id, String name, String desc) { this.id = id; this.name = name; this.desc = desc; }

    public abstract JsonElement save();
    public abstract void load(JsonElement e);
    public abstract void reset();

    @SuppressWarnings("unchecked")
    public <T extends Setting> T showIf(java.util.function.BooleanSupplier s) { this.visible = s; return (T) this; }

    // ------------------------------------------------------------------ An/Aus
    public static final class Bool extends Setting {
        public boolean value; private final boolean def;
        public Bool(String id, String name, String desc, boolean def) { super(id, name, desc); this.def = def; this.value = def; }
        public JsonElement save() { return new JsonPrimitive(value); }
        public void load(JsonElement e) { if (e != null && e.isJsonPrimitive()) value = e.getAsBoolean(); }
        public void reset() { value = def; }
    }

    // ------------------------------------------------------------------ Schieberegler
    public static final class Slider extends Setting {
        public float value; public final float min, max, step; private final float def; public final String unit;
        public Slider(String id, String name, String desc, float def, float min, float max, float step, String unit) {
            super(id, name, desc); this.def = def; this.value = def; this.min = min; this.max = max; this.step = step; this.unit = unit;
        }
        public void set(float v) {
            v = Math.max(min, Math.min(max, v));
            if (step > 0) v = Math.round(v / step) * step;
            value = v;
        }
        public String text() {
            if (step >= 1) return Math.round(value) + unit;
            if (step >= 0.1f) return String.format("%.1f", value) + unit;
            return String.format("%.2f", value) + unit;
        }
        public JsonElement save() { return new JsonPrimitive(value); }
        public void load(JsonElement e) { if (e != null && e.isJsonPrimitive()) set(e.getAsFloat()); }
        public void reset() { value = def; }
    }

    // ------------------------------------------------------------------ Auswahl
    public static final class Mode extends Setting {
        public int index; public final String[] options; private final int def;
        public Mode(String id, String name, String desc, int def, String... options) { super(id, name, desc); this.options = options; this.def = def; this.index = def; }
        public String get() { return options[index]; }
        public boolean is(String s) { return options[index].equals(s); }
        public void next() { index = (index + 1) % options.length; }
        public void prev() { index = (index - 1 + options.length) % options.length; }
        public JsonElement save() { return new JsonPrimitive(options[index]); }
        public void load(JsonElement e) {
            if (e == null || !e.isJsonPrimitive()) return;
            String s = e.getAsString();
            for (int i = 0; i < options.length; i++) if (options[i].equals(s)) index = i;
        }
        public void reset() { index = def; }
    }

    // ------------------------------------------------------------------ Farbe (HSV + Deckkraft + Regenbogen)
    public static final class Color extends Setting {
        public float h, s, v, a; public boolean rainbow; private final float dh, ds, dv, da;
        public final boolean hasAlpha;
        public Color(String id, String name, String desc, int argb, boolean hasAlpha) {
            super(id, name, desc);
            float[] hsv = Colors.toHsv(argb);
            dh = h = hsv[0]; ds = s = hsv[1]; dv = v = hsv[2]; da = a = ((argb >>> 24) & 255) / 255f;
            this.hasAlpha = hasAlpha;
        }
        /** Aktuelle Farbe (ARGB); bei Regenbogen läuft der Farbton mit der Zeit. */
        public int get() {
            float hue = rainbow ? (System.currentTimeMillis() % 4000L) / 4000f : h;
            return Colors.withAlpha(Colors.hsv(hue, s, v), Math.round(a * 255));
        }
        public int opaque() { return get() | 0xFF000000; }
        public JsonElement save() {
            JsonObject o = new JsonObject();
            o.addProperty("h", h); o.addProperty("s", s); o.addProperty("v", v); o.addProperty("a", a); o.addProperty("rainbow", rainbow);
            return o;
        }
        public void load(JsonElement e) {
            if (e == null || !e.isJsonObject()) return;
            JsonObject o = e.getAsJsonObject();
            if (o.has("h")) h = o.get("h").getAsFloat(); if (o.has("s")) s = o.get("s").getAsFloat();
            if (o.has("v")) v = o.get("v").getAsFloat(); if (o.has("a")) a = o.get("a").getAsFloat();
            if (o.has("rainbow")) rainbow = o.get("rainbow").getAsBoolean();
        }
        public void reset() { h = dh; s = ds; v = dv; a = da; rainbow = false; }
    }

    // ------------------------------------------------------------------ Knopf (führt eine Aktion aus)
    public static final class Action extends Setting {
        public final Runnable action;
        public Action(String id, String name, String desc, Runnable action) { super(id, name, desc); this.action = action; }
        public JsonElement save() { return null; }
        public void load(JsonElement e) { }
        public void reset() { }
    }
}
