package de.kiwi.gui;

import de.kiwi.KiwiTweaks;
import de.kiwi.config.Config;
import de.kiwi.inventory.Kit;
import de.kiwi.modules.*;
import de.kiwi.modules.Module;
import de.kiwi.util.Anim;
import de.kiwi.util.Colors;
import de.kiwi.util.Draw;
import de.kiwi.util.Keys;
import de.kiwi.util.Mc;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Das Kiwi-Tweaks-Hauptmenü. */
public final class KiwiScreen extends Screen {
    private enum Focus { NONE, SEARCH, KIT_NAME }

    // bleibt beim Schließen erhalten
    private static Category category = Category.COSMETICS;
    private static final Set<String> expanded = new HashSet<>();
    private static boolean editRight = true;
    private static String editItem = null;
    private static int kitSel = 0;

    private final Ui ui = new Ui();
    private final long openedAt = System.currentTimeMillis();
    private String search = "";
    private Focus focus = Focus.NONE;
    private float scroll, scrollTarget, contentHeight, listH;
    private int curMx, curMy;
    private Module rebinding;
    private boolean rebindOpenKey;
    private ColorPicker colorPicker;
    private ItemPicker itemPicker;
    private float ox, oy, S;
    private int W, H;

    public KiwiScreen() { super(Component.literal("Kiwi Tweaks")); }

    @Override public boolean isPauseScreen() { return Modules.GENERAL.pause.value; }

    @Override
    protected void init() {
        super.init();
        // Unsichtbarer Knopf über allem: leitet jeden Klick weiter (zuverlässig in 26.x)
        addWidget(Button.builder(Component.empty(), b -> ui.pendingLeft = true).bounds(0, 0, width, height).build());
    }

    @Override
    public void removed() { Config.save(); super.removed(); }

    private boolean overlay() { return (colorPicker != null && colorPicker.open) || (itemPicker != null && itemPicker.open); }

    // =====================================================================
    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        super.extractRenderState(g, mx, my, pt);
        if (mx >= 0 && my >= 0 && mx < width && my < height) { curMx = mx; curMy = my; }

        float openP = Modules.GENERAL.animations.value ? Anim.easeOut((System.currentTimeMillis() - openedAt) / 220f) : 1f;
        S = Modules.GENERAL.scale.value * (0.94f + 0.06f * openP);
        W = (int) Math.min(620, width / S - 12);
        H = (int) Math.min(370, height / S - 12);
        ox = (width - W * S) / 2f; oy = (height - H * S) / 2f + (1 - openP) * 10;

        // Hintergrund abdunkeln
        Draw.alpha = openP;
        Draw.rect(g, 0, 0, width, height, Colors.withAlpha(0x000000, (int) (255 * Modules.GENERAL.dim.value)));

        Draw.push(g);
        Draw.translate(g, ox, oy);
        Draw.scale(g, S);
        ui.begin(g, (curMx - ox) / S, (curMy - oy) / S);
        Draw.alpha = openP * Modules.GENERAL.opacity.value;

        boolean ov = overlay();
        Draw.glow(g, 0, 0, W, H, 8, ui.accent(), 6);
        Draw.round(g, 0, 0, W, H, 8, Ui.BG, Ui.BG2);
        Draw.roundBorder(g, 0, 0, W, H, 8, Ui.LINE);
        Draw.alpha = openP;

        drawHeader(g);
        drawSidebar(g);
        if (!ov || Draw.layerSupported()) drawContent(g);

        if (ov) {
            Draw.layer(g);
            if (colorPicker != null && colorPicker.open) colorPicker.draw(ui, W, H);
            else if (itemPicker != null && itemPicker.open) itemPicker.draw(ui, W, H);
        }
        if (ui.tooltip != null) { Draw.layer(g); ui.drawTooltip(W, H); }

        ui.end();
        if (colorPicker != null && !colorPicker.open) colorPicker = null;
        if (itemPicker != null && !itemPicker.open) { itemPicker = null; Config.markDirty(); }
        Draw.pop(g);
        Draw.alpha = 1f;
    }

    // ===================================================================== Kopfzeile
    private void drawHeader(GuiGraphicsExtractor g) {
        Draw.round(g, 1, 1, W - 1, 32, 8, 0xFF1A1E23, 0xFF15181C);
        Draw.rect(g, 1, 32, W - 1, 33, Ui.LINE);
        Ui.kiwiLogo(g, 17, 16, 9);
        Draw.scaled(g, "Kiwi", 32, 8, ui.accent(), 1.5f);
        Draw.scaled(g, "Tweaks", 32 + Draw.width("Kiwi") * 1.5f + 4, 8, Ui.TEXT, 1.5f);
        Draw.textFlat(g, "v" + KiwiTweaks.VERSION, 32, 22, Ui.DIM);

        int sw = Math.min(170, W / 3), sx = W - sw - 30;
        ui.textField(sx, 9, sw, 16, search, "⌕ Suchen…", focus == Focus.SEARCH, () -> focus = Focus.SEARCH);
        if (!search.isEmpty()) ui.icon(sx + sw - 15, 10, "✕", "Suche löschen", () -> { search = ""; scrollTarget = 0; });
        ui.icon(W - 22, 10, "✕", "Schließen (Esc)", this::onClose);
    }

    // ===================================================================== Seitenleiste
    private void drawSidebar(GuiGraphicsExtractor g) {
        int x = 6, y = 40, w = 112, h = 22;
        Category[] cats = Category.values();
        int selIdx = category.ordinal();
        float ay = ui.anim.to("catSel", y + selIdx * (h + 2), 14f);
        if (search.isEmpty()) {
            Draw.round(g, x, (int) ay, x + w, (int) ay + h, 5, Colors.withAlpha(ui.accent(), 60), Colors.withAlpha(ui.accent(), 30));
            Draw.rect(g, x, (int) ay + 4, x + 2, (int) ay + h - 4, ui.accent());
        }
        for (int i = 0; i < cats.length; i++) {
            Category c = cats[i];
            int cy = y + i * (h + 2);
            boolean hv = ui.over(x, cy, w, h), sel = c == category && search.isEmpty();
            if (hv && !sel) Draw.round(g, x, cy, x + w, cy + h, 5, 0x18FFFFFF);
            Draw.textFlat(g, c.icon, x + 8, cy + 7, sel ? ui.accent() : hv ? Ui.TEXT : Ui.MUTED);
            Draw.textFlat(g, Draw.ellipsis(c.label, w - 26), x + 22, cy + 7, sel ? Ui.TEXT : hv ? Ui.TEXT : Ui.MUTED);
            int on = 0; for (Module m : Modules.of(c)) if (m.enabled && c != Category.GENERAL) on++;
            if (on > 0) Draw.disc(g, x + w - 8, cy + 11, 2, ui.accent());
            ui.hot(x, cy, w, h, () -> { category = c; search = ""; focus = Focus.NONE; scrollTarget = 0; scroll = 0; });
        }
        Draw.textFlat(g, "Menü: " + Keys.name(KiwiTweaks.OPEN_KEY), x + 4, H - 14, Ui.DIM);
    }

    // ===================================================================== Inhalt
    private List<Module> visibleModules() {
        if (search.isEmpty()) return Modules.of(category);
        String q = search.toLowerCase(Locale.ROOT).trim();
        List<Module> l = new ArrayList<>();
        for (Module m : Modules.ALL) {
            boolean hit = m.name.toLowerCase(Locale.ROOT).contains(q) || m.desc.toLowerCase(Locale.ROOT).contains(q)
                    || m.category.label.toLowerCase(Locale.ROOT).contains(q);
            for (Setting s : m.settings) if (s.name.toLowerCase(Locale.ROOT).contains(q)) hit = true;
            if (hit) l.add(m);
        }
        return l;
    }

    private boolean isExpanded(Module m) {
        if (!search.isEmpty()) {
            String q = search.toLowerCase(Locale.ROOT).trim();
            for (Setting s : m.settings) if (s.name.toLowerCase(Locale.ROOT).contains(q)) return true;
        }
        return expanded.contains(m.id);
    }

    private void drawContent(GuiGraphicsExtractor g) {
        int x = 124, y = 40, w = W - x - 8, h = H - y - 8;
        listH = h;
        float maxScroll = Math.max(0, contentHeight - h + 4);
        scrollTarget = Math.max(0, Math.min(maxScroll, scrollTarget));
        scroll = ui.anim.to("scroll", scrollTarget, 16f);

        // Titel der Kategorie
        Draw.clip(g, x, y, x + w, y + h);
        ui.clipArea = new float[]{x, y, x + w, y + h};
        float cy = y - scroll;
        if (search.isEmpty()) {
            Draw.text(g, category.icon + "  " + category.label, x + 2, (int) cy + 2, Ui.TEXT);
            cy += 16;
        } else {
            Draw.text(g, "Suche: „" + search + "“", x + 2, (int) cy + 2, Ui.TEXT);
            cy += 16;
        }
        List<Module> mods = visibleModules();
        if (mods.isEmpty()) {
            Draw.center(g, "Keine Treffer", x + w / 2, (int) cy + 30, Ui.DIM);
            cy += 60;
        }
        for (Module m : mods) {
            float ch = drawModule(g, m, x, cy, w, y, y + h);
            cy += ch + 6;
        }
        contentHeight = cy + scroll - y;
        Draw.unclip(g);
        ui.clipArea = null;

        if (maxScroll > 0) {
            int bh = Math.max(20, (int) (h * h / contentHeight));
            int by = y + (int) ((h - bh) * (scroll / maxScroll));
            Draw.round(g, x + w + 2, by, x + w + 5, by + bh, 1, Colors.withAlpha(ui.accent(), 140));
        }
    }

    /** Zeichnet eine Modul-Karte und gibt ihre Höhe zurück. */
    private float drawModule(GuiGraphicsExtractor g, Module m, int x, float fy, int w, int clipTop, int clipBottom) {
        boolean exp = isExpanded(m);
        int bodyH = exp ? bodyHeight(m, w) : 0;
        float hAnim = ui.anim.to("h_" + m.id, bodyH, 18f);
        int h = 30 + Math.round(hAnim);
        int y = Math.round(fy);
        if (y > clipBottom || y + h < clipTop) return h;      // nicht sichtbar

        boolean hv = ui.over(x, y, w, 30);
        float onA = ui.anim.to("on_" + m.id, m.enabled ? 1f : 0f, 12f);
        Draw.round(g, x, y, x + w, y + h, 6, hv ? Ui.PANEL_HI : Ui.PANEL, Colors.darken(Ui.PANEL, 0.15f));
        Draw.roundBorder(g, x, y, x + w, y + h, 6, Colors.lerp(Ui.LINE, Colors.withAlpha(ui.accent(), 200), onA * 0.6f));
        if (onA > 0.01f) Draw.rect(g, x + 1, y + 6, x + 3, y + 24, Colors.withAlpha(ui.accent(), (int) (255 * onA)));

        // Kopf
        ui.hot(x, y, w, 30, () -> { if (!expanded.remove(m.id)) expanded.add(m.id); });
        Draw.text(g, m.name, x + 10, y + 6, Ui.TEXT);
        if (!search.isEmpty()) Draw.textFlat(g, m.category.label, x + 14 + Draw.width(m.name), y + 6, Ui.DIM);
        int right = x + w - 6;
        ui.icon(right - 14, y + 8, exp ? "▾" : "▸", exp ? "Zuklappen" : "Einstellungen", () -> { if (!expanded.remove(m.id)) expanded.add(m.id); });
        right -= 18;
        ui.icon(right - 14, y + 8, "⟲", "Modul auf Standard zurücksetzen", () -> { m.resetSettings(); if (m.key != null) Keys.reset(m.key); Config.markDirty(); });
        right -= 18;
        if (m.key != null) {
            boolean rb = rebinding == m;
            String kn = rb ? "> … <" : Keys.name(m.key);
            int kw = 54;
            ui.button(right - kw, y + 8, kw, 14, kn, rb ? 1 : 0, () -> { rebinding = m; rebindOpenKey = false; focus = Focus.NONE; });
            ui.tip(right - kw, y + 8, kw, 14, "Taste: " + m.keyHint() + ". Klicken, dann neue Taste drücken (Esc = keine Taste).");
            List<String> conf = Keys.conflicts(m.key);
            if (!conf.isEmpty()) {
                Draw.textFlat(g, "⚠", right - kw - 10, y + 11, Ui.YELLOW);
                ui.tip(right - kw - 12, y + 8, 12, 14, "Tasten-Konflikt mit: " + String.join(", ", conf));
            }
            right -= kw + 16;
        }
        if (m != Modules.GENERAL) {
            ui.toggle(right - 24, y + 9, m.enabled, m.id, () -> { m.toggle(); Config.markDirty(); });
            right -= 30;
        }
        String d = Draw.ellipsis(m.desc, right - x - 14);
        Draw.textFlat(g, d, x + 10, y + 17, Ui.MUTED);

        // Körper
        if (hAnim > 1) {
            int by = y + 30;
            Draw.rect(g, x + 8, by, x + w - 8, by + 1, Ui.LINE);
            float[] oldClip = ui.clipArea;
            float bottom = Math.min(y + h, clipBottom);
            ui.clipArea = new float[]{x, Math.max(by, clipTop), x + w, bottom};
            Draw.clip(g, x, Math.max(by, clipTop), x + w, (int) bottom);
            int yy = by + 4;
            for (Setting s : m.settings) {
                if (!s.visible.getAsBoolean()) continue;
                yy += settingRow(g, m, s, x + 10, yy, w - 20);
            }
            customPanel(g, m, x + 10, yy, w - 20);
            Draw.unclip(g);
            ui.clipArea = oldClip;
        }
        return h;
    }

    private int bodyHeight(Module m, int w) {
        int h = 8;
        for (Setting s : m.settings) if (s.visible.getAsBoolean()) h += rowHeight(s);
        return h + panelHeight(m, w - 20);
    }

    private static int rowHeight(Setting s) { return s instanceof Setting.Action ? 22 : 20; }

    private int settingRow(GuiGraphicsExtractor g, Module m, Setting s, int x, int y, int w) {
        int cx = x + (int) (w * 0.42f), cw = w - (cx - x) - 48;
        boolean hv = ui.over(x, y, w, rowHeight(s));
        if (hv) Draw.round(g, x - 4, y, x + w + 4, y + rowHeight(s) - 1, 4, 0x10FFFFFF);
        Draw.textFlat(g, Draw.ellipsis(s.name, cx - x - 8), x, y + 6, hv ? Ui.TEXT : 0xFFC3CAD3);
        ui.tip(x, y, cx - x - 4, rowHeight(s), s.desc);
        if (s instanceof Setting.Bool b) {
            ui.toggle(x + w - 26, y + 4, b.value, m.id + s.id, () -> { b.value = !b.value; Config.markDirty(); });
        } else if (s instanceof Setting.Slider sl) {
            ui.slider(cx, y + 6, cw, sl);
            String t = sl.text();
            Draw.textFlat(g, t, x + w - Draw.width(t), y + 6, Ui.MUTED);
        } else if (s instanceof Setting.Mode md) {
            ui.mode(cx, y + 3, w - (cx - x), md);
        } else if (s instanceof Setting.Color c) {
            String hex = c.rainbow ? "Regenbogen" : Colors.hex(c.get());
            Draw.textFlat(g, hex, x + w - 34 - Draw.width(hex), y + 6, Ui.MUTED);
            ui.swatch(x + w - 28, y + 4, 28, 11, c.get(), () -> colorPicker = new ColorPicker(c));
        } else if (s instanceof Setting.Action a) {
            boolean danger = a.id.startsWith("reset");
            ui.button(cx, y + 3, w - (cx - x), 15, a.name, danger ? 2 : 1, () -> { a.action.run(); Config.markDirty(); });
        }
        return rowHeight(s);
    }

    // ===================================================================== Eigene Felder
    private int panelHeight(Module m, int w) {
        if (m == Modules.GENERAL) return 26;
        if (m == Modules.ITEM_MODEL) return 196;
        if (m == Modules.TOTEM) return 96;
        if (m == Modules.GLINT) return 92 + (Modules.GLINT.status.isEmpty() ? 0 : 22) + chipRows(Modules.GLINT.perItem.size(), w) * 20;
        if (m == Modules.INVSEE) return 70;
        if (m == Modules.KITS) return 222;
        if (m == Modules.HIGHLIGHT) return 64 + Math.max(1, Modules.HIGHLIGHT.entries.size()) * 20;
        return 0;
    }

    private static int chipRows(int n, int w) { int per = Math.max(1, w / 112); return (n + per - 1) / per; }

    private void customPanel(GuiGraphicsExtractor g, Module m, int x, int y, int w) {
        if (m == Modules.GENERAL) panelGeneral(g, x, y, w);
        else if (m == Modules.ITEM_MODEL) panelItemModel(g, x, y, w);
        else if (m == Modules.TOTEM) panelTotem(g, x, y, w);
        else if (m == Modules.GLINT) panelGlint(g, x, y, w);
        else if (m == Modules.INVSEE) panelInvSee(g, x, y, w);
        else if (m == Modules.KITS) panelKits(g, x, y, w);
        else if (m == Modules.HIGHLIGHT) panelHighlight(g, x, y, w);
    }

    private void sectionBox(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        Draw.round(g, x - 4, y, x + w + 4, y + h, 5, 0xFF16191D);
        Draw.roundBorder(g, x - 4, y, x + w + 4, y + h, 5, Ui.LINE);
    }

    // ---------------------------------------------------------------- General
    private void panelGeneral(GuiGraphicsExtractor g, int x, int y, int w) {
        int cx = x + (int) (w * 0.42f);
        Draw.textFlat(g, "Taste: Menü öffnen", x, y + 6, 0xFFC3CAD3);
        boolean rb = rebindOpenKey;
        ui.button(cx, y + 2, 70, 15, rb ? "> … <" : Keys.name(KiwiTweaks.OPEN_KEY), rb ? 1 : 0, () -> { rebindOpenKey = true; rebinding = null; });
        ui.icon(cx + 74, y + 2, "⟲", "Standard (Rechte Umschalttaste)", () -> Keys.reset(KiwiTweaks.OPEN_KEY));
        List<String> conf = Keys.conflicts(KiwiTweaks.OPEN_KEY);
        if (!conf.isEmpty()) Draw.textFlat(g, "⚠ Konflikt: " + Draw.ellipsis(String.join(", ", conf), w - (cx - x) - 110), cx + 94, y + 6, Ui.YELLOW);
    }

    // ---------------------------------------------------------------- Item Model
    private void panelItemModel(GuiGraphicsExtractor g, int x, int y, int w) {
        ItemModelModule im = Modules.ITEM_MODEL;
        sectionBox(g, x, y, w, 190);
        int yy = y + 6;
        ui.button(x, yy, 72, 14, "Rechte Hand", editRight ? 1 : 0, () -> editRight = true);
        ui.button(x + 76, yy, 72, 14, "Linke Hand", editRight ? 0 : 1, () -> editRight = false);
        // Item-Auswahl
        String label = editItem == null ? "Alle Items" : Draw.ellipsis(Mc.name(editItem), 80);
        ui.button(x + 156, yy, 100, 14, "▦ " + label, 0, () -> itemPicker = new ItemPicker("Item für eigene Werte wählen", false,
                id -> im.perItem.containsKey(id), id -> { editItem = id; im.itemPoses(id, true); }));
        if (editItem != null) ui.icon(x + 258, yy, "✕", "Eigene Werte für dieses Item löschen", () -> { im.perItem.remove(editItem); editItem = null; Config.markDirty(); });
        ui.tip(x + 156, yy, 100, 14, "Eigene Werte nur für ein bestimmtes Item. „Alle Items“ = Standard für jede Hand.");
        yy += 20;

        ItemModelModule.Pose p = editItem == null ? (editRight ? im.right : im.left) : im.itemPoses(editItem, true)[editRight ? 0 : 1];
        int lw = (int) (w * 0.58f);
        String[] names = {"Position X", "Position Y", "Position Z", "Drehung X", "Drehung Y", "Drehung Z", "Größe"};
        for (int i = 0; i < 7; i++) {
            final int idx = i;
            float val = switch (i) { case 0 -> p.x; case 1 -> p.y; case 2 -> p.z; case 3 -> p.rx; case 4 -> p.ry; case 5 -> p.rz; default -> p.scale; };
            float min = i < 3 ? -1.5f : i < 6 ? -180 : 0.1f, max = i < 3 ? 1.5f : i < 6 ? 180 : 3f;
            Draw.textFlat(g, names[i], x, yy + 3, 0xFFC3CAD3);
            ui.sliderRaw(x + 62, yy + 3, lw - 104, val, min, max, "im" + i, v -> {
                float r = idx < 3 ? Math.round(v * 100) / 100f : idx < 6 ? Math.round(v) : Math.round(v * 100) / 100f;
                switch (idx) { case 0 -> p.x = r; case 1 -> p.y = r; case 2 -> p.z = r; case 3 -> p.rx = r; case 4 -> p.ry = r; case 5 -> p.rz = r; default -> p.scale = r; }
            });
            String t = i < 3 ? String.format("%.2f", val) : i < 6 ? Math.round(val) + "°" : String.format("%.2f×", val);
            Draw.textFlat(g, t, x + lw - Draw.width(t) - 4, yy + 3, Ui.MUTED);
            yy += 17;
        }
        ui.button(x, yy + 4, 90, 14, "⟲ Diese Hand", 0, () -> { p.reset(); Config.markDirty(); });
        ui.button(x + 94, yy + 4, 110, 14, "Auf andere Hand", 0, () -> {
            ItemModelModule.Pose o = editItem == null ? (editRight ? im.left : im.right) : im.itemPoses(editItem, true)[editRight ? 1 : 0];
            o.x = p.x; o.y = p.y; o.z = p.z; o.rx = p.rx; o.ry = p.ry; o.rz = p.rz; o.scale = p.scale; Config.markDirty();
        });

        // Vorschau
        int px = x + lw + 6, py = y + 26, pw = w - lw - 6, ph = 158;
        Draw.round(g, px, py, px + pw, py + ph, 5, 0xFF0D0F12, 0xFF121519);
        Draw.textFlat(g, "Vorschau", px + 6, py + 5, Ui.DIM);
        ItemStack st = editItem != null ? Mc.stack(editItem) : (Mc.mc().player != null && !(editRight ? Mc.mc().player.getMainHandItem() : Mc.mc().player.getOffhandItem()).isEmpty()
                ? (editRight ? Mc.mc().player.getMainHandItem() : Mc.mc().player.getOffhandItem()) : Mc.stack("minecraft:diamond_sword"));
        float cx = px + pw / 2f + p.x * pw * 0.25f * (editRight ? 1 : -1), cyy = py + ph / 2f - p.y * ph * 0.25f;
        float sc = 3.2f * p.scale * (1f - p.z * 0.25f);
        Draw.push(g);
        Draw.translate(g, cx, cyy);
        Draw.rotate(g, (float) Math.toRadians(p.rz * (editRight ? 1 : -1)));
        Draw.scale(g, sc);
        Draw.item(g, st, -8, -8);
        Draw.pop(g);
        Draw.textFlat(g, editRight ? "rechts" : "links", px + pw - 6 - Draw.width(editRight ? "rechts" : "links"), py + 5, Ui.DIM);
        Draw.textFlat(g, Draw.ellipsis("Live in deiner Hand sichtbar", pw - 10), px + 5, py + ph - 12, Ui.DIM);
    }

    // ---------------------------------------------------------------- Totem
    private void panelTotem(GuiGraphicsExtractor g, int x, int y, int w) {
        TotemModule t = Modules.TOTEM;
        sectionBox(g, x, y, w, 90);
        int bx = x, by = y + 4, bw = w - 110, bh = 82;
        Draw.round(g, bx, by, bx + bw, by + bh, 5, 0xFF0D0F12, 0xFF121519);
        if (t.style.is("Vanilla") || t.style.is("Aus")) {
            Draw.center(g, t.style.is("Vanilla") ? "Normale Minecraft-Animation" : "Keine Anzeige", bx + bw / 2, by + bh / 2 - 4, Ui.DIM);
        } else if (!t.draw(g, bx, by, bw, bh)) {
            Draw.itemScaled(g, new ItemStack(net.minecraft.world.item.Items.TOTEM_OF_UNDYING), bx + bw * t.posX.value / 100f - 12, by + bh * t.posY.value / 100f - 12, 1.5f);
            Draw.center(g, "▶ Vorschau drücken", bx + bw / 2, by + bh - 12, Ui.DIM);
        }
        ui.button(x + w - 100, y + 8, 100, 16, "▶ Vorschau", 1, t::trigger);
        Draw.textFlat(g, "Pops seit Tod: " + t.pops, x + w - 100, y + 32, Ui.MUTED);
        ui.button(x + w - 100, y + 46, 100, 14, "Zähler auf 0", 0, () -> t.pops = 0);
    }

    // ---------------------------------------------------------------- Glint
    private void panelGlint(GuiGraphicsExtractor g, int x, int y, int w) {
        GlintModule gm = Modules.GLINT;
        int h = panelHeight(gm, w) - 6;
        sectionBox(g, x, y, w, h);
        int yy = y + 6;
        // Farbvorschau (eigene Simulation, läuft auch ohne Welt)
        int stripW = w - 120;
        float time = (System.currentTimeMillis() % 6000L) / 6000f;
        float shift = (System.currentTimeMillis() % 100000L) / 1000f * (0.2f + gm.speed.value * 2f);
        for (int i = 0; i < stripW; i += 2) for (int j = 0; j < 24; j += 2) {
            int px = (int) ((i + shift * 20) % 64), py = j * 64 / 24;
            float b = gm.pattern((px + 64) % 64, py) * gm.opacity.value * (0.4f + gm.intensity.value * 0.8f);
            int c = gm.colorAt((i / (float) stripW + shift * 0.05f) % 1f, gm.animated.value ? time : 0);
            Draw.rect(g, x + i, yy + j, x + i + 2, yy + j + 2, Colors.lerp(0xFF1A1D22, c, Math.min(1, b)));
        }
        Draw.border(g, x - 1, yy - 1, x + stripW + 1, yy + 25, 1, Ui.LINE);
        // echte Items mit Schimmer
        String[] ids = {"minecraft:netherite_sword", "minecraft:diamond_chestplate", "minecraft:bow", "minecraft:enchanted_book"};
        for (int i = 0; i < ids.length; i++) {
            ItemStack st = Mc.stack(ids[i]).copy();
            try { st.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true); } catch (Throwable ignored) { }
            Draw.item(g, st, x + stripW + 8 + i * 26, yy + 4);
        }
        yy += 32;
        if (!gm.status.isEmpty()) {
            for (String l : Draw.wrap(gm.status, w)) { Draw.textFlat(g, l, x, yy, Ui.YELLOW); yy += 10; }
            yy += 2;
        }
        Draw.textFlat(g, "Schimmer pro Item", x, yy + 4, Ui.TEXT);
        ui.button(x + w - 100, yy, 100, 15, "+ Items wählen", 1, () -> itemPicker = new ItemPicker("Items für Schimmer an/aus", true,
                gm.perItem::containsKey, id -> { if (gm.perItem.containsKey(id)) gm.perItem.remove(id); else gm.perItem.put(id, false); }));
        yy += 20;
        Draw.textFlat(g, "Klick = an/aus wechseln, ✕ = entfernen. Grün = immer Schimmer, Rot = nie.", x, yy, Ui.DIM);
        yy += 14;
        int per = Math.max(1, w / 112), i = 0;
        for (String id : new ArrayList<>(gm.perItem.keySet())) {
            int cx = x + (i % per) * 112, cy = yy + (i / per) * 20;
            boolean on = gm.perItem.get(id);
            boolean hv = ui.over(cx, cy, 108, 18);
            Draw.round(g, cx, cy, cx + 108, cy + 18, 4, hv ? Ui.PANEL_HI : 0xFF20252B);
            Draw.roundBorder(g, cx, cy, cx + 108, cy + 18, 4, on ? Colors.withAlpha(ui.accent(), 200) : 0xC0D64545);
            Draw.item(g, Mc.stack(id), cx + 1, cy + 1);
            Draw.textFlat(g, Draw.ellipsis(Mc.name(id), 60), cx + 20, cy + 5, Ui.TEXT);
            Draw.textFlat(g, on ? "AN" : "AUS", cx + 86 - (on ? 0 : 4), cy + 5, on ? ui.accent() : Ui.RED);
            ui.hot(cx, cy, 96, 18, () -> { gm.perItem.put(id, !gm.perItem.get(id)); Config.markDirty(); });
            ui.icon(cx + 95, cy + 2, "✕", null, () -> { gm.perItem.remove(id); Config.markDirty(); });
            i++;
        }
        if (gm.perItem.isEmpty()) Draw.textFlat(g, "Noch keine Items – alle Items verhalten sich normal.", x, yy, Ui.DIM);
    }

    // ---------------------------------------------------------------- InvSee
    private void panelInvSee(GuiGraphicsExtractor g, int x, int y, int w) {
        InvSeeModule iv = Modules.INVSEE;
        sectionBox(g, x, y, w, 64);
        int yy = y + 6;
        String[] lines = {
                "So geht's: Spieler anschauen → Taste drücken (markiert) → nochmal drücken (öffnet).",
                "Server senden nur Rüstung + Hände anderer Spieler. Mehr wird nicht angezeigt – kein Exploit.",
                "In deiner eigenen Welt (Einzelspieler/LAN-Host) siehst du das ganze Inventar."};
        for (String l : lines) { Draw.textFlat(g, Draw.ellipsis(l, w), x, yy, Ui.MUTED); yy += 11; }
        yy += 4;
        String tgt = iv.targetPlayer() != null ? "Markiert: " + iv.targetName : "Niemand markiert";
        Draw.textFlat(g, tgt, x, yy + 3, iv.targetPlayer() != null ? ui.accent() : Ui.DIM);
        if (iv.targetPlayer() != null) {
            ui.button(x + w - 170, yy, 80, 14, "Öffnen", 1, () -> Mc.setScreen(new InvSeeScreen(iv.targetPlayer())));
            ui.button(x + w - 86, yy, 86, 14, "Markierung weg", 0, iv::clear);
        }
    }

    // ---------------------------------------------------------------- Kits
    private void panelKits(GuiGraphicsExtractor g, int x, int y, int w) {
        KitModule km = Modules.KITS;
        sectionBox(g, x, y, w, 216);
        int yy = y + 6;
        // 19 Kit-Kacheln
        int tile = 22, per = Math.max(1, Math.min(10, (w + 2) / (tile + 2)));
        for (int i = 0; i < KitModule.COUNT; i++) {
            final int idx = i;
            int tx = x + (i % per) * (tile + 2), ty = yy + (i / per) * (tile + 2);
            Kit k = km.kits[i];
            boolean sel = kitSel == i, hv = ui.over(tx, ty, tile, tile), act = km.active == i;
            Draw.round(g, tx, ty, tx + tile, ty + tile, 4, sel ? Colors.withAlpha(ui.accent(), 90) : hv ? Ui.PANEL_HI : 0xFF20252B);
            Draw.roundBorder(g, tx, ty, tx + tile, ty + tile, 4, sel ? ui.accent() : act ? Colors.withAlpha(ui.accent(), 120) : Ui.LINE);
            if (!k.isEmpty()) Draw.item(g, Mc.stack(k.iconId()), tx + 3, ty + 3);
            else Draw.textFlat(g, String.valueOf(i + 1), tx + tile / 2 - Draw.width(String.valueOf(i + 1)) / 2, ty + 7, Ui.DIM);
            ui.tip(tx, ty, tile, tile, k.name + (k.isEmpty() ? " (leer)" : "") + (act ? " – aktiv" : ""));
            ui.hot(tx, ty, tile, tile, () -> { kitSel = idx; focus = Focus.NONE; });
        }
        yy += ((KitModule.COUNT + per - 1) / per) * (tile + 2) + 6;

        Kit k = km.kits[kitSel];
        // Name
        Draw.textFlat(g, "Name", x, yy + 4, Ui.MUTED);
        ui.textField(x + 34, yy, 140, 15, k.name, "Kit-Name", focus == Focus.KIT_NAME, () -> focus = Focus.KIT_NAME);
        ui.button(x + 178, yy, 80, 15, "Symbol…", 0, () -> itemPicker = new ItemPicker("Symbol für „" + k.name + "“", false,
                id -> id.equals(k.icon), id -> { k.icon = id; Config.markDirty(); }));
        if (!k.icon.isEmpty()) ui.icon(x + 260, yy, "✕", "Automatisches Symbol", () -> { k.icon = ""; Config.markDirty(); });
        yy += 20;

        // Knöpfe
        int bw = (w - 12) / 4;
        ui.button(x, yy, bw, 15, k.isEmpty() ? "Speichern" : "Überschreiben", 1, () -> km.saveCurrent(kitSel));
        ui.tip(x, yy, bw, 15, "Speichert dein aktuelles Inventar (mit Rüstung und Nebenhand) in diesem Kit");
        ui.button(x + bw + 4, yy, bw, 15, "Laden", 0, () -> km.load(kitSel));
        ui.tip(x + bw + 4, yy, bw, 15, "Räumt dein Inventar nach diesem Kit ein (mit normalen Inventar-Klicks, nur bei offenem Inventar)");
        ui.button(x + 2 * (bw + 4), yy, bw, 15, "Missing Items", 0, () -> { km.active = kitSel; Mc.setScreen(new MissingItemsScreen(this)); });
        ui.button(x + 3 * (bw + 4), yy, bw, 15, "Löschen", 2, () -> km.delete(kitSel));
        yy += 21;

        // Mini-Vorschau des Kits
        float cs = 11;
        Draw.textFlat(g, "Inhalt:", x, yy, Ui.DIM);
        yy += 11;
        for (int i = 0; i < 36; i++) {
            int row = i < 9 ? 3 : (i - 9) / 9, col = i % 9;
            float px = x + col * cs, py = yy + row * cs + (i < 9 ? 3 : 0);
            Draw.rect(g, (int) px, (int) py, (int) (px + cs - 1), (int) (py + cs - 1), 0xFF22272E);
            if (!k.items[i].isEmpty()) Draw.itemScaled(g, Mc.stack(k.items[i]), px + 0.5f, py + 0.5f, 0.625f);
        }
        float ax = x + 9 * cs + 8;
        for (int i = 0; i < 5; i++) {
            int slot = i < 4 ? 39 - i : 40;
            float py = yy + i * cs - (i == 4 ? -3 : 0);
            Draw.rect(g, (int) ax, (int) py, (int) (ax + cs - 1), (int) (py + cs - 1), 0xFF22272E);
            if (!k.items[slot].isEmpty()) Draw.itemScaled(g, Mc.stack(k.items[slot]), ax + 0.5f, py + 0.5f, 0.625f);
        }
        int infoX = (int) (ax + cs + 12);
        int filled = 0; for (String s : k.items) if (!s.isEmpty()) filled++;
        Draw.textFlat(g, filled + " belegte Plätze", infoX, yy, Ui.MUTED);
        Draw.textFlat(g, km.active == kitSel ? "★ Aktives Kit" : "", infoX, yy + 12, ui.accent());
        if (!de.kiwi.inventory.KitSorter.status.isEmpty()) Draw.textFlat(g, Draw.ellipsis(de.kiwi.inventory.KitSorter.status, x + w - infoX), infoX, yy + 24, Ui.MUTED);
        if (km.active != kitSel) ui.button(infoX, yy + 36, 90, 14, "Als aktiv setzen", 0, () -> { km.active = kitSel; Config.markDirty(); });
    }

    // ---------------------------------------------------------------- Highlight
    private void panelHighlight(GuiGraphicsExtractor g, int x, int y, int w) {
        HighlightModule hm = Modules.HIGHLIGHT;
        int h = panelHeight(hm, w) - 6;
        sectionBox(g, x, y, w, h);
        int yy = y + 6;
        // Vorschau
        Draw.rect(g, x, yy, x + 18, yy + 18, 0xFF8B8B8B);
        Draw.rect(g, x + 1, yy + 1, x + 17, yy + 17, 0xFF373737);
        Draw.item(g, Mc.stack("minecraft:diamond_sword"), x + 1, yy + 1);
        hm.drawMark(g, x + 1, yy + 1, hm.defaultColor.opaque(), hm.opacity.value);
        // Gruppen
        int cx = x + 26;
        Draw.textFlat(g, "Gruppen:", cx, yy + 5, Ui.DIM);
        cx += Draw.width("Gruppen:") + 6;
        for (String gr : HighlightModule.GROUPS) {
            int gw = Draw.width(gr) + 10;
            boolean on = hm.groupOn.getOrDefault(gr, true);
            Draw.round(g, cx, yy + 2, cx + gw, yy + 15, 4, on ? Colors.withAlpha(ui.accent(), 70) : 0xFF20252B);
            Draw.roundBorder(g, cx, yy + 2, cx + gw, yy + 15, 4, on ? ui.accent() : Ui.LINE);
            Draw.textFlat(g, gr, cx + 5, yy + 5, on ? Ui.TEXT : Ui.DIM);
            ui.hot(cx, yy + 2, gw, 13, () -> { hm.groupOn.put(gr, !on); hm.changed(); Config.markDirty(); });
            ui.tip(cx, yy + 2, gw, 13, "Gruppe ein-/ausblenden");
            cx += gw + 3;
        }
        yy += 24;
        Draw.textFlat(g, hm.entries.size() + " markierte Items", x, yy + 4, Ui.TEXT);
        ui.button(x + w - 110, yy, 110, 15, "+ Items wählen", 1, () -> itemPicker = new ItemPicker("Items zum Markieren", true,
                id -> hm.find(id) != null, id -> {
                    HighlightModule.Entry e = hm.find(id);
                    if (e != null) hm.remove(e); else hm.add(id, guessGroup(id));
                }));
        yy += 22;
        if (hm.entries.isEmpty()) { Draw.textFlat(g, "Noch keine Items – klicke auf „+ Items wählen“.", x, yy + 4, Ui.DIM); return; }
        for (HighlightModule.Entry e : new ArrayList<>(hm.entries)) {
            boolean hv = ui.over(x, yy, w, 19);
            if (hv) Draw.round(g, x - 2, yy, x + w + 2, yy + 19, 4, 0x12FFFFFF);
            Draw.item(g, Mc.stack(e.id), x, yy + 1);
            hm.drawMark(g, x, yy + 1, e.color, hm.opacity.value);
            Draw.textFlat(g, Draw.ellipsis(Mc.name(e.id), w - 200), x + 22, yy + 6, Ui.TEXT);
            int gx = x + w - 150;
            ui.button(gx, yy + 2, 70, 14, e.group, 0, () -> {
                int idx = 0; for (int i = 0; i < HighlightModule.GROUPS.length; i++) if (HighlightModule.GROUPS[i].equals(e.group)) idx = i;
                e.group = HighlightModule.GROUPS[(idx + 1) % HighlightModule.GROUPS.length]; hm.changed(); Config.markDirty();
            });
            ui.tip(gx, yy + 2, 70, 14, "Gruppe wechseln");
            int[] col = {e.color};
            ui.swatch(x + w - 70, yy + 4, 34, 10, e.color, () -> colorPicker = new ColorPicker(col, () -> { e.color = col[0]; hm.changed(); }));
            ui.icon(x + w - 16, yy + 2, "✕", "Entfernen", () -> { hm.remove(e); Config.markDirty(); });
            yy += 20;
        }
    }

    private static String guessGroup(String id) {
        switch (ItemPicker.category(id)) {
            case "Kampf": case "Rüstung": case "Tränke": return "PvP";
            case "Essen": return "Essen";
            case "Blöcke": return "Blöcke";
            default: {
                String p = id.substring(id.indexOf(':') + 1);
                if (p.contains("diamond") || p.contains("netherite") || p.contains("emerald") || p.contains("gold") || p.equals("nether_star") || p.equals("elytra")) return "Wertvoll";
                return "Sonstiges";
            }
        }
    }

    // ===================================================================== Eingabe
    @Override public boolean isMouseOver(double mx, double my) { return true; }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        ui.eventDown = true;
        if (e.button() == 1) ui.pendingRight = true; else ui.pendingLeft = true;
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        ui.eventDown = false;
        return true;
    }

    @Override
    public boolean mouseScrolled(double rawX, double rawY, double sx, double sy) {
        if (itemPicker != null && itemPicker.open) { itemPicker.scroll(sy); return true; }
        if (overlay()) return true;
        scrollTarget -= (float) sy * 28;
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        int k = e.key(), mods = e.modifiers();
        // Taste neu belegen
        if (rebinding != null || rebindOpenKey) {
            KeyMapping km = rebindOpenKey ? KiwiTweaks.OPEN_KEY : rebinding.key;
            Keys.set(km, (k == Keys.ESCAPE || k == Keys.BACKSPACE) ? Keys.UNKNOWN : k);
            rebinding = null; rebindOpenKey = false;
            return true;
        }
        // Texteingabe
        if (itemPicker != null && itemPicker.open) {
            if (k == Keys.ESCAPE) { itemPicker.open = false; return true; }
            itemPicker.search = edit(itemPicker.search, k, mods, 40);
            return true;
        }
        if (colorPicker != null && colorPicker.open) {
            if (k == Keys.ESCAPE || k == Keys.ENTER) colorPicker.open = false;
            return true;
        }
        if (focus == Focus.KIT_NAME) {
            if (k == Keys.ESCAPE || k == Keys.ENTER) { focus = Focus.NONE; Config.markDirty(); return true; }
            Kit kit = Modules.KITS.kits[kitSel];
            kit.name = edit(kit.name, k, mods, 24);
            return true;
        }
        if (k == Keys.ESCAPE) {
            if (focus == Focus.SEARCH || !search.isEmpty()) { focus = Focus.NONE; search = ""; scrollTarget = 0; return true; }
            onClose();
            return true;
        }
        if (KiwiTweaks.OPEN_KEY.matches(e) && focus != Focus.SEARCH) { onClose(); return true; }
        if (k == Keys.UP) { scrollTarget -= 30; return true; }
        if (k == Keys.DOWN) { scrollTarget += 30; return true; }
        if (k == Keys.TAB) {
            Category[] c = Category.values();
            category = c[(category.ordinal() + ((mods & 1) != 0 ? c.length - 1 : 1)) % c.length];
            search = ""; scrollTarget = 0; return true;
        }
        // Tippen geht automatisch in die Suche
        String before = search;
        search = edit(search, k, mods, 30);
        if (!search.equals(before)) { focus = Focus.SEARCH; scrollTarget = 0; return true; }
        return super.keyPressed(e);
    }

    private static String edit(String s, int k, int mods, int max) {
        if (k == Keys.BACKSPACE) return s.isEmpty() ? s : ((mods & 2) != 0 ? "" : s.substring(0, s.length() - 1));
        String c = Keys.chr(k, mods);
        if (!c.isEmpty() && s.length() < max && (mods & 2) == 0) return s + c;
        return s;
    }
}
