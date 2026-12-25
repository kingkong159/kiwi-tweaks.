package de.kiwi.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.kiwi.modules.Module;
import de.kiwi.modules.Modules;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Speichert alle Einstellungen in .minecraft/config/kiwi_tweaks/config.json (Tasten speichert Minecraft selbst in options.txt). */
public final class Config {
    private Config() {}

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static long dirtySince;

    public static Path dir() { return FabricLoader.getInstance().getConfigDir().resolve("kiwi_tweaks"); }
    private static Path file() { return dir().resolve("config.json"); }

    public static void load() {
        try {
            Path f = file();
            if (!Files.exists(f)) return;
            JsonObject root = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject mods = root.has("modules") ? root.getAsJsonObject("modules") : new JsonObject();
            for (Module m : Modules.ALL) {
                try { if (mods.has(m.id)) m.load(mods.getAsJsonObject(m.id)); }
                catch (Throwable e) { System.err.println("[Kiwi Tweaks] Einstellungen für " + m.id + " konnten nicht geladen werden: " + e); }
            }
        } catch (Throwable e) {
            System.err.println("[Kiwi Tweaks] config.json konnte nicht gelesen werden: " + e);
        }
    }

    public static void save() {
        dirtySince = 0;
        try {
            Files.createDirectories(dir());
            JsonObject root = new JsonObject();
            root.addProperty("version", 1);
            JsonObject mods = new JsonObject();
            for (Module m : Modules.ALL) mods.add(m.id, m.save());
            root.add("modules", mods);
            Path tmp = dir().resolve("config.json.tmp");
            Files.writeString(tmp, GSON.toJson(root), StandardCharsets.UTF_8);
            Files.move(tmp, file(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (Throwable e) {
            System.err.println("[Kiwi Tweaks] config.json konnte nicht gespeichert werden: " + e);
        }
    }

    /** Später speichern (z. B. während ein Regler gezogen wird). */
    public static void markDirty() { if (dirtySince == 0) dirtySince = System.currentTimeMillis(); }

    public static void tick() { if (dirtySince != 0 && System.currentTimeMillis() - dirtySince > 1500) save(); }
}
