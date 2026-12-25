package de.kiwi.gui;

import de.kiwi.util.Colors;
import de.kiwi.util.Draw;
import de.kiwi.util.Mc;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Item-Auswahl aus der kompletten Item-Liste von Minecraft (alle Items), mit Suche und Kategorien. */
public final class ItemPicker {
    public static final String[] CATS = {"Alle", "Kampf", "Rüstung", "Werkzeuge", "Essen", "Tränke", "Blöcke", "Sonstiges"};
    private static List<String> ALL_IDS;

    private final String title;
    private final Consumer<String> onPick;
    private final Predicate<String> isSelected;
    public final boolean multi;
    public boolean open = true;
    public String search = "";
    private int cat = 0;
    private float scroll, scrollTarget;
    private List<String> filtered = new ArrayList<>();
    private String lastFilter = null;

    public ItemPicker(String title, boolean multi, Predicate<String> isSelected, Consumer<String> onPick) {
        this.title = title; this.multi = multi; this.isSelected = isSelected; this.onPick = onPick;
    }

    public static List<String> allIds() {
        if (ALL_IDS == null) {
            ALL_IDS = new ArrayList<>();
            for (Item it : BuiltInRegistries.ITEM) if (it != Items.AIR) ALL_IDS.add(Mc.id(it));
        }
        return ALL_IDS;
    }

    public static String category(String id) {
        String p = id.substring(id.indexOf(':') + 1);
        if (p.endsWith("_sword") || p.endsWith("_spear") || p.equals("bow") || p.equals("crossbow") || p.equals("trident") || p.equals("mace")
                || p.contains("arrow") || p.equals("end_crystal") || p.equals("totem_of_undying") || p.equals("wind_charge") || p.equals("respawn_anchor")) return "Kampf";
        if (p.endsWith("_helmet") || p.endsWith("_chestplate") || p.endsWith("_leggings") || p.endsWith("_boots") || p.equals("elytra")
                || p.equals("shield") || p.endsWith("_horse_armor") || p.equals("turtle_helmet")) return "Rüstung";
        if (p.endsWith("_pickaxe") || p.endsWith("_axe") || p.endsWith("_shovel") || p.endsWith("_hoe") || p.equals("shears")
                || p.equals("fishing_rod") || p.equals("flint_and_steel") || p.equals("brush") || p.equals("spyglass") || p.equals("compass")
                || p.equals("clock") || p.equals("lead") || p.endsWith("bucket")) return "Werkzeuge";
        if (p.contains("potion") || p.equals("experience_bottle") || p.equals("tipped_arrow") || p.equals("ominous_bottle")) return "Tränke";
        if (p.equals("apple") || p.contains("golden_apple") || p.contains("golden_carrot") || p.startsWith("cooked_") || p.endsWith("_stew")
                || p.endsWith("_soup") || p.equals("bread") || p.equals("carrot") || p.equals("potato") || p.equals("baked_potato")
                || p.equals("cookie") || p.equals("melon_slice") || p.equals("pumpkin_pie") || p.equals("sweet_berries") || p.equals("glow_berries")
                || p.equals("beef") || p.equals("porkchop") || p.equals("chicken") || p.equals("mutton") || p.equals("rabbit") || p.equals("cod")
                || p.equals("salmon") || p.equals("honey_bottle") || p.equals("dried_kelp") || p.equals("chorus_fruit") || p.equals("beetroot")
                || p.equals("cake") || p.equals("tropical_fish") || p.equals("pufferfish") || p.equals("rotten_flesh") || p.equals("spider_eye")) return "Essen";
        try { if (BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(id)) instanceof BlockItem) return "Blöcke"; } catch (Throwable ignored) { }
        return "Sonstiges";
    }

    private void refilter() {
        String key = search + "|" + cat;
        if (key.equals(lastFilter)) return;
        lastFilter = key;
        filtered = new ArrayList<>();
        String q = search.toLowerCase(Locale.ROOT).trim();
        for (String id : allIds()) {
            if (cat != 0 && !category(id).equals(CATS[cat])) continue;
            if (!q.isEmpty() && !id.contains(q) && !Mc.name(id).toLowerCase(Locale.ROOT).contains(q)) continue;
            filtered.add(id);
        }
        scrollTarget = 0;
    }

    public void scroll(double amount) { scrollTarget -= (float) amount * 22; }

    public void draw(Ui ui, int W, int H) {
        refilter();
        var g = ui.g;
        int pw = Math.min(330, W - 20), ph = Math.min(250, H - 20);
        int x = (W - pw) / 2, y = (H - ph) / 2;
        Draw.rect(g, 0, 0, W, H, 0x88000000);
        ui.hot(0, 0, W, H, () -> open = false, () -> open = false);
        ui.blocker(x, y, pw, ph);
        Draw.glow(g, x, y, x + pw, y + ph, 6, ui.accent(), 5);
        Draw.round(g, x, y, x + pw, y + ph, 6, Ui.PANEL, Ui.BG2);
        Draw.roundBorder(g, x, y, x + pw, y + ph, 6, Ui.LINE);
        Draw.text(g, title, x + 8, y + 7, Ui.TEXT);
        Draw.textFlat(g, filtered.size() + " Items", x + 8 + Draw.width(title) + 8, y + 7, Ui.DIM);
        ui.button(x + pw - 52, y + 4, 44, 14, multi ? "Fertig" : "Abbr.", multi ? 1 : 0, () -> open = false);

        ui.textField(x + 8, y + 22, pw - 16, 16, search, "Suchen… (einfach tippen)", true, null);

        // Kategorien
        int cx = x + 8, cy = y + 42;
        for (int i = 0; i < CATS.length; i++) {
            int w = Draw.width(CATS[i]) + 10;
            if (cx + w > x + pw - 8) { cx = x + 8; cy += 15; }
            final int idx = i;
            boolean on = cat == i, hv = ui.over(cx, cy, w, 13);
            Draw.round(g, cx, cy, cx + w, cy + 13, 4, on ? ui.accent() : hv ? Ui.PANEL_HI : 0xFF20252B);
            Draw.textFlat(g, CATS[i], cx + 5, cy + 3, on ? 0xFF0E140C : Ui.MUTED);
            ui.hot(cx, cy, w, 13, () -> cat = idx);
            cx += w + 3;
        }

        int gx = x + 8, gy = cy + 18, gw = pw - 16, gh = y + ph - 8 - gy;
        int cols = Math.max(1, gw / 20), rows = (filtered.size() + cols - 1) / cols;
        float maxScroll = Math.max(0, rows * 20 - gh);
        scrollTarget = Math.max(0, Math.min(maxScroll, scrollTarget));
        scroll = ui.anim.to("pickscroll", scrollTarget, 18f);
        Draw.round(g, gx - 2, gy - 2, gx + gw + 2, gy + gh + 2, 4, 0xFF0E1013);
        Draw.clip(g, gx, gy, gx + gw, gy + gh);
        ui.clipArea = new float[]{gx, gy, gx + gw, gy + gh};
        int first = Math.max(0, (int) (scroll / 20) * cols), last = Math.min(filtered.size(), first + (gh / 20 + 2) * cols);
        String hoverId = null;
        for (int i = first; i < last; i++) {
            String id = filtered.get(i);
            int ix = gx + (i % cols) * 20, iy = gy + (i / cols) * 20 - Math.round(scroll);
            boolean sel = isSelected != null && isSelected.test(id), hv = ui.over(ix, iy, 19, 19);
            if (sel) { Draw.rect(g, ix, iy, ix + 19, iy + 19, Colors.withAlpha(ui.accent(), 90)); Draw.border(g, ix, iy, ix + 19, iy + 19, 1, ui.accent()); }
            else if (hv) Draw.rect(g, ix, iy, ix + 19, iy + 19, 0x40FFFFFF);
            ItemStack st = Mc.stack(id);
            Draw.item(g, st, ix + 1, iy + 1);
            if (hv) hoverId = id;
            ui.hot(ix, iy, 19, 19, () -> { onPick.accept(id); if (!multi) open = false; });
        }
        Draw.unclip(g);
        ui.clipArea = null;
        if (maxScroll > 0) {
            int bh = Math.max(16, (int) (gh * gh / (float) (rows * 20)));
            int by = gy + (int) ((gh - bh) * (scroll / maxScroll));
            Draw.round(g, gx + gw - 3, by, gx + gw, by + bh, 1, Colors.withAlpha(ui.accent(), 160));
        }
        if (filtered.isEmpty()) Draw.center(g, "Nichts gefunden", gx + gw / 2, gy + gh / 2 - 4, Ui.DIM);
        if (hoverId != null) ui.tooltip = Mc.name(hoverId) + "  (" + hoverId + ")";
    }
}
