package de.kiwi.modules;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.kiwi.util.Colors;
import de.kiwi.util.Mc;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Enchanting Glint: färbt den Verzauberungs-Schimmer neu (Farbe, Verlauf, Regenbogen, Stil),
 * stellt Tempo/Stärke ein und kann den Schimmer pro Item an- oder ausschalten.
 * Technik: Die Glint-Textur wird durch eine selbst erzeugte Textur ersetzt (nur auf deinem PC).
 */
public final class GlintModule extends Module {
    public final Setting.Mode colorMode = add(new Setting.Mode("color_mode", "Farbmodus", "Einfarbig, Verlauf oder Regenbogen", 0,
            "Einfarbig", "Verlauf", "Regenbogen"));
    public final Setting.Color color = add(new Setting.Color("color", "Farbe", "Hauptfarbe des Schimmers", 0xFF7ED957, false));
    public final Setting.Color color2 = add(new Setting.Color("color2", "Zweite Farbe", "Zweite Farbe für den Verlauf", 0xFF4FC3F7, false))
            .showIf(() -> colorMode.is("Verlauf"));
    public final Setting.Mode style = add(new Setting.Mode("style", "Stil", "Muster des Schimmers", 0,
            "Klassisch", "Streifen", "Funkeln", "Wellen", "Voll"));
    public final Setting.Bool animated = add(new Setting.Bool("animated", "Farben animieren", "Verlauf/Regenbogen läuft durch", true))
            .showIf(() -> !colorMode.is("Einfarbig"));
    public final Setting.Slider speed = add(new Setting.Slider("speed", "Tempo", "Wie schnell der Schimmer wandert", 0.5f, 0f, 1f, 0.05f, ""));
    public final Setting.Slider intensity = add(new Setting.Slider("intensity", "Intensität", "Wie hell der Schimmer ist", 0.75f, 0f, 1f, 0.05f, ""));
    public final Setting.Slider opacity = add(new Setting.Slider("opacity", "Deckkraft", "Durchsichtigkeit des Musters", 1f, 0.1f, 1f, 0.05f, ""));

    /** Item-ID → true (Schimmer immer an) / false (Schimmer immer aus). */
    public final Map<String, Boolean> perItem = new LinkedHashMap<>();

    private static final Identifier ITEM_TEX = Identifier.withDefaultNamespace("textures/misc/enchanted_glint_item.png");
    private static final Identifier ARMOR_TEX = Identifier.withDefaultNamespace("textures/misc/enchanted_glint_armor.png");
    private static final int SIZE = 64;

    private Object image;          // NativeImage
    private Object texture;        // DynamicTexture
    private Method setPixel; private boolean abgr;
    private boolean registered, failed;
    private int tickCounter;
    private String lastKey = "";
    public String status = "";

    public GlintModule() { super("glint", "Enchanting Glint", "Farbe, Stil, Tempo und Stärke des Verzauberungs-Schimmers.", Category.GLINT, false); }

    @Override public boolean hasCustomPanel() { return true; }

    /** Vom Mixin gefragt: null = normal, sonst erzwungener Wert. */
    public Boolean override(String itemId) { return enabled ? perItem.get(itemId) : null; }

    @Override
    public void tick() {
        if (Mc.mc().level == null && !(Mc.screen() instanceof de.kiwi.gui.KiwiScreen)) return;
        Mc.setOption("glintSpeed", (double) speed.value);
        Mc.setOption("glintStrength", (double) intensity.value);
        tickCounter++;
        boolean anim = !colorMode.is("Einfarbig") && animated.value || color.rainbow || color2.rainbow;
        String key = colorMode.get() + style.get() + color.get() + "/" + color2.get() + opacity.value;
        if (!registered || (anim && tickCounter % 2 == 0) || !key.equals(lastKey)) {
            lastKey = key;
            update();
        }
    }

    @Override
    public void onDisable() {
        // Original-Texturen zurück: Texturen neu laden lassen
        if (registered) {
            try {
                Mc.mc().getTextureManager().release(ITEM_TEX);
                Mc.mc().getTextureManager().release(ARMOR_TEX);
            } catch (Throwable ignored) { }
            registered = false; texture = null; image = null;
        }
        Mc.setOption("glintSpeed", 0.5d);
        Mc.setOption("glintStrength", 0.75d);
    }

    // ------------------------------------------------------------------ Textur
    public int colorAt(float u, float time) {
        switch (colorMode.get()) {
            case "Regenbogen": return Colors.hsv(u + time, 0.85f, 1f);
            case "Verlauf": {
                float p = animated.value ? (float) (0.5 + 0.5 * Math.sin((u + time) * Math.PI * 2)) : u;
                return Colors.lerp(color.opaque(), color2.opaque(), p);
            }
            default: return color.opaque();
        }
    }

    /** Helligkeit des Musters an (x,y) in 0..1. */
    public float pattern(int x, int y) {
        float fx = x / (float) SIZE, fy = y / (float) SIZE;
        switch (style.get()) {
            case "Streifen": { float d = (fx + fy) * 4f; d -= Math.floor(d); return d < 0.35f ? 1f : 0.08f; }
            case "Funkeln": {
                int hsh = (x * 73856093) ^ (y * 19349663); hsh = (hsh ^ (hsh >>> 13)) * 1274126177;
                return ((hsh >>> 24) & 255) > 238 ? 1f : 0.12f + 0.1f * (float) Math.sin(fx * 12);
            }
            case "Wellen": return (float) (0.5 + 0.5 * Math.sin((fx * 3 + Math.sin(fy * Math.PI * 2) * 0.4) * Math.PI * 2));
            case "Voll": return 0.85f;
            default: { // weiche diagonale Streifen wie das Original
                float d = (fx * 1.0f + fy * 0.5f) * 3f;
                float v = (float) (0.5 + 0.5 * Math.sin(d * Math.PI * 2));
                return v * v * 0.9f + 0.1f;
            }
        }
    }

    private void update() {
        if (failed) return;
        try {
            if (image == null) create();
            float time = animated.value ? (System.currentTimeMillis() % 6000L) / 6000f : 0f;
            for (int y = 0; y < SIZE; y++) for (int x = 0; x < SIZE; x++) {
                float b = pattern(x, y) * opacity.value;
                int c = colorAt(x / (float) SIZE, time);
                int r = (int) (((c >> 16) & 255) * b), gg = (int) (((c >> 8) & 255) * b), bl = (int) ((c & 255) * b);
                int argb = 0xFF000000 | (r << 16) | (gg << 8) | bl;
                int val = abgr ? (0xFF000000 | (bl << 16) | (gg << 8) | r) : argb;
                setPixel.invoke(image, x, y, val);
            }
            texture.getClass().getMethod("upload").invoke(texture);
            if (!registered) {
                Mc.mc().getTextureManager().register(ITEM_TEX, (AbstractTexture) texture);
                Mc.mc().getTextureManager().register(ARMOR_TEX, (AbstractTexture) texture);
                registered = true;
            }
            status = "";
        } catch (Throwable e) {
            failed = true;
            status = "Glint-Farbe wird von dieser Minecraft-Version nicht unterstützt (" + e.getClass().getSimpleName() + "). Tempo und Stärke funktionieren trotzdem.";
        }
    }

    private void create() throws Exception {
        Class<?> ni = Class.forName("com.mojang.blaze3d.platform.NativeImage");
        image = ni.getConstructor(int.class, int.class, boolean.class).newInstance(SIZE, SIZE, false);
        try { setPixel = ni.getMethod("setPixel", int.class, int.class, int.class); abgr = false; }
        catch (NoSuchMethodException e) { setPixel = ni.getMethod("setPixelRGBA", int.class, int.class, int.class); abgr = true; }
        Class<?> dt = Class.forName("net.minecraft.client.renderer.texture.DynamicTexture");
        Object tex = null;
        for (Constructor<?> c : dt.getConstructors()) {
            Class<?>[] p = c.getParameterTypes();
            if (p.length == 2 && p[1] == ni && java.util.function.Supplier.class.isAssignableFrom(p[0])) {
                tex = c.newInstance((java.util.function.Supplier<String>) () -> "kiwi_glint", image); break;
            }
            if (p.length == 2 && p[1] == ni && p[0] == String.class) { tex = c.newInstance("kiwi_glint", image); break; }
            if (p.length == 1 && p[0] == ni) { tex = c.newInstance(image); }
        }
        if (tex == null) throw new IllegalStateException("DynamicTexture");
        texture = tex;
    }

    // ------------------------------------------------------------------ Speichern
    @Override
    protected void saveExtra(JsonObject o) {
        JsonObject m = new JsonObject();
        perItem.forEach(m::addProperty);
        o.add("items", m);
    }

    @Override
    protected void loadExtra(JsonObject o) {
        perItem.clear();
        if (o.has("items")) for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("items").entrySet()) perItem.put(e.getKey(), e.getValue().getAsBoolean());
    }

    @Override
    public void resetSettings() { super.resetSettings(); perItem.clear(); lastKey = ""; }
}
