package de.kiwi.modules;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.kiwi.util.Mc;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Item Model: Position, Drehung und Größe der Items in der Hand – getrennt für rechte und linke Hand,
 * auf Wunsch auch für einzelne Items. Ändert nur das Aussehen, nichts an den Items selbst.
 */
public final class ItemModelModule extends Module {
    /** Eine Hand-Einstellung. */
    public static final class Pose {
        public float x, y, z, rx, ry, rz, scale = 1f;
        public JsonObject save() {
            JsonObject o = new JsonObject();
            o.addProperty("x", x); o.addProperty("y", y); o.addProperty("z", z);
            o.addProperty("rx", rx); o.addProperty("ry", ry); o.addProperty("rz", rz); o.addProperty("scale", scale);
            return o;
        }
        public void load(JsonElement e) {
            if (e == null || !e.isJsonObject()) return;
            JsonObject o = e.getAsJsonObject();
            x = f(o, "x", 0); y = f(o, "y", 0); z = f(o, "z", 0); rx = f(o, "rx", 0); ry = f(o, "ry", 0); rz = f(o, "rz", 0); scale = f(o, "scale", 1);
        }
        private static float f(JsonObject o, String k, float d) { return o.has(k) ? o.get(k).getAsFloat() : d; }
        public Pose copy() { Pose p = new Pose(); p.x = x; p.y = y; p.z = z; p.rx = rx; p.ry = ry; p.rz = rz; p.scale = scale; return p; }
        public void reset() { x = y = z = rx = ry = rz = 0; scale = 1; }
        public boolean isDefault() { return x == 0 && y == 0 && z == 0 && rx == 0 && ry == 0 && rz == 0 && scale == 1; }
    }

    public final Pose right = new Pose(), left = new Pose();
    /** Eigene Einstellungen pro Item (Item-ID → [rechts, links]). */
    public final Map<String, Pose[]> perItem = new LinkedHashMap<>();
    public final Setting.Bool usePerItem = add(new Setting.Bool("per_item", "Eigene Werte pro Item", "Wenn ein Item eigene Werte hat, werden diese benutzt", true));

    public ItemModelModule() { super("item_model", "Item Model", "Größe, Position und Drehung der Items in deiner Hand.", Category.ITEM, false); }

    @Override public boolean hasCustomPanel() { return true; }

    /** Welche Werte gelten gerade für diese Hand? */
    public Pose poseFor(boolean rightHand, ItemStack stack) {
        if (usePerItem.value && stack != null && !stack.isEmpty()) {
            Pose[] p = perItem.get(Mc.id(stack));
            if (p != null) return rightHand ? p[0] : p[1];
        }
        return rightHand ? right : left;
    }

    public Pose[] itemPoses(String id, boolean create) {
        Pose[] p = perItem.get(id);
        if (p == null && create) { p = new Pose[]{right.copy(), left.copy()}; perItem.put(id, p); }
        return p;
    }

    @Override
    protected void saveExtra(JsonObject o) {
        o.add("right", right.save()); o.add("left", left.save());
        JsonObject items = new JsonObject();
        for (Map.Entry<String, Pose[]> e : perItem.entrySet()) {
            JsonObject p = new JsonObject(); p.add("right", e.getValue()[0].save()); p.add("left", e.getValue()[1].save());
            items.add(e.getKey(), p);
        }
        o.add("items", items);
    }

    @Override
    protected void loadExtra(JsonObject o) {
        right.load(o.get("right")); left.load(o.get("left"));
        perItem.clear();
        if (o.has("items")) for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("items").entrySet()) {
            JsonObject p = e.getValue().getAsJsonObject();
            Pose r = new Pose(), l = new Pose(); r.load(p.get("right")); l.load(p.get("left"));
            perItem.put(e.getKey(), new Pose[]{r, l});
        }
    }

    @Override
    public void resetSettings() {
        super.resetSettings();
        right.reset(); left.reset(); perItem.clear();
    }
}
