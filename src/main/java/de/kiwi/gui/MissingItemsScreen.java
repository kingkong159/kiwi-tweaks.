package de.kiwi.gui;

import de.kiwi.inventory.Kit;
import de.kiwi.inventory.KitCompare;
import de.kiwi.modules.KitModule;
import de.kiwi.modules.Modules;
import de.kiwi.util.Colors;
import de.kiwi.util.Draw;
import de.kiwi.util.Mc;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.item.ItemStack;

/** „Missing Items“: vergleicht das aktive Kit mit deinem Inventar. */
public final class MissingItemsScreen extends BaseScreen {
    private int filter = 0; // 0 alle, 1 fehlt, 2 falscher Platz, 3 vorhanden

    public MissingItemsScreen(Screen parent) { super("Missing Items", parent); }

    @Override protected int[] size() { return new int[]{320, 260}; }

    @Override
    public void onClose() {
        if (parent == null && Mc.mc().player != null) Mc.setScreen(new InventoryScreen(Mc.mc().player));
        else Mc.setScreen(parent);
    }

    @Override
    protected void body(GuiGraphicsExtractor g) {
        KitModule km = Modules.KITS;
        if (Mc.mc().player == null) { Draw.center(g, "Nur in einer Welt verfügbar", W / 2, H / 2, Ui.MUTED); return; }
        int x = 10, y = 32;

        // Kit wählen
        Kit kit = km.activeKit();
        ui.icon(x, y, "‹", "Vorheriges Kit", () -> km.active = (km.active + KitModule.COUNT - 1) % KitModule.COUNT);
        Draw.item(g, Mc.stack(kit.iconId()), x + 16, y - 1);
        Draw.text(g, Draw.ellipsis(kit.name, 130), x + 36, y + 3, ui.accent());
        ui.icon(x + 170, y, "›", "Nächstes Kit", () -> km.active = (km.active + 1) % KitModule.COUNT);
        ui.button(W - 96, y, 86, 15, "Einräumen", 1, () -> km.load(km.active));
        ui.tip(W - 96, y, 86, 15, "Räumt dein Inventar nach dem Kit ein (fehlende Items bleiben fehlend)");
        y += 22;

        if (kit.isEmpty()) {
            Draw.center(g, "Dieses Kit ist leer.", W / 2, y + 30, Ui.MUTED);
            ui.button(W / 2 - 70, y + 46, 140, 16, "Aktuelles Inventar speichern", 1, () -> km.saveCurrent(km.active));
            return;
        }

        KitCompare c = new KitCompare(kit, Mc.mc().player.getInventory());
        // Zusammenfassung
        int tw = (W - 20 - 8) / 3;
        box(g, x, y, tw, "Fehlt", c.missing, Ui.RED, 1);
        box(g, x + tw + 4, y, tw, "Falscher Platz", c.wrongPlace, Ui.YELLOW, 2);
        box(g, x + 2 * (tw + 4), y, tw, "Vorhanden", c.ok, ui.accent(), 3);
        y += 34;

        // Liste
        int listTop = y, listBottom = H - 10;
        float maxScroll = 0;
        int count = 0;
        for (KitCompare.Entry e : c.entries) if (match(e)) count++;
        maxScroll = Math.max(0, count * 20 - (listBottom - listTop));
        scrollTarget = Math.max(0, Math.min(maxScroll, scrollTarget));
        scroll = ui.anim.to("mscroll", scrollTarget, 16f);
        Draw.clip(g, x, listTop, W - 10, listBottom);
        ui.clipArea = new float[]{x, listTop, W - 10, listBottom};
        int yy = listTop - Math.round(scroll);
        if (count == 0) Draw.center(g, filter == 0 ? "Alles da ✔" : "Nichts in dieser Ansicht", W / 2, listTop + 20, Ui.DIM);
        for (KitCompare.Entry e : c.entries) {
            if (!match(e)) continue;
            if (yy + 20 >= listTop && yy <= listBottom) {
                int col = switch (e.state()) { case OK -> ui.accent(); case WRONG_PLACE -> Ui.YELLOW; default -> Ui.RED; };
                boolean hv = ui.over(x, yy, W - 20, 19);
                Draw.round(g, x, yy, W - 10, yy + 19, 4, hv ? Ui.PANEL_HI : Ui.PANEL);
                Draw.rect(g, x, yy + 3, x + 2, yy + 16, col);
                ItemStack st = Mc.stack(e.id());
                Draw.item(g, st, x + 5, yy + 1);
                Draw.textFlat(g, Draw.ellipsis(Mc.name(e.id()), 130), x + 26, yy + 6, Ui.TEXT);
                String st2 = switch (e.state()) {
                    case MISSING -> "fehlt (" + e.want() + "×)";
                    case TOO_FEW -> e.have() + "/" + e.want() + " – " + (e.want() - e.have()) + " fehlen";
                    case WRONG_PLACE -> "anderer Platz";
                    default -> e.have() + "/" + e.want() + " ✔";
                };
                Draw.textFlat(g, st2, W - 16 - Draw.width(st2), yy + 6, col);
                StringBuilder where = new StringBuilder();
                for (int s : e.slots()) { if (where.length() > 0) where.append(", "); where.append(Kit.slotName(s)); }
                ui.tip(x, yy, W - 20, 19, "Gehört in: " + where);
            }
            yy += 20;
        }
        Draw.unclip(g);
        ui.clipArea = null;
    }

    private boolean match(KitCompare.Entry e) {
        switch (filter) {
            case 1: return e.state() == KitCompare.State.MISSING || e.state() == KitCompare.State.TOO_FEW;
            case 2: return e.state() == KitCompare.State.WRONG_PLACE;
            case 3: return e.state() == KitCompare.State.OK;
            default: return true;
        }
    }

    private void box(GuiGraphicsExtractor g, int x, int y, int w, String label, int n, int col, int f) {
        boolean sel = filter == f, hv = ui.over(x, y, w, 28);
        Draw.round(g, x, y, x + w, y + 28, 5, sel ? Colors.withAlpha(col, 60) : hv ? Ui.PANEL_HI : Ui.PANEL);
        Draw.roundBorder(g, x, y, x + w, y + 28, 5, sel ? col : Ui.LINE);
        Draw.scaled(g, String.valueOf(n), x + 8, y + 5, col, 1.6f);
        Draw.textFlat(g, label, x + 8, y + 19, Ui.MUTED);
        ui.hot(x, y, w, 28, () -> { filter = filter == f ? 0 : f; scrollTarget = 0; });
        ui.tip(x, y, w, 28, "Klicken zum Filtern");
    }
}
