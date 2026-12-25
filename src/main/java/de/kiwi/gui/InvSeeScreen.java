package de.kiwi.gui;

import de.kiwi.modules.InvSeeModule;
import de.kiwi.util.Colors;
import de.kiwi.util.Draw;
import de.kiwi.util.Mc;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

/**
 * Zeigt die Ausrüstung eines Spielers.
 * – Auf Servern: nur das, was dein Client legal sieht (Rüstung, Haupthand, Nebenhand).
 * – In deiner eigenen Welt: das volle Inventar (der Server läuft auf deinem PC).
 */
public final class InvSeeScreen extends BaseScreen {
    private final UUID uuid;
    private final String name;
    private ItemStack hovered = ItemStack.EMPTY;

    public InvSeeScreen(Player target) {
        super("InvSee – " + target.getName().getString(), null);
        this.uuid = target.getUUID();
        this.name = target.getName().getString();
    }

    @Override protected int[] size() { return new int[]{236, InvSeeModule.isOwnWorld() ? 250 : 200}; }

    private Player live() {
        if (Mc.mc().level == null) return null;
        for (Player p : Mc.mc().level.players()) if (p.getUUID().equals(uuid)) return p;
        return null;
    }

    /** Volles Inventar nur in der eigenen Welt (integrierter Server). */
    private ServerPlayer own() {
        if (!InvSeeModule.isOwnWorld()) return null;
        try {
            MinecraftServer srv = Mc.mc().getSingleplayerServer();
            return srv.getPlayerList().getPlayer(uuid);
        } catch (Throwable t) { return null; }
    }

    private void slot(GuiGraphicsExtractor g, int x, int y, ItemStack s, String emptyLabel) {
        boolean hv = ui.over(x, y, 18, 18);
        Draw.rect(g, x, y, x + 18, y + 18, hv ? 0xFF3A414B : 0xFF22272E);
        Draw.border(g, x, y, x + 18, y + 18, 1, hv ? ui.accent() : 0xFF2F353D);
        if (s.isEmpty()) {
            if (emptyLabel != null) Draw.textFlat(g, emptyLabel, x + 9 - Draw.width(emptyLabel) / 2, y + 5, 0xFF4A515B);
            return;
        }
        Draw.itemCount(g, s, x + 1, y + 1);
        if (s.isDamageableItem() && s.getMaxDamage() > 0 && s.getDamageValue() > 0) {
            float f = 1f - s.getDamageValue() / (float) s.getMaxDamage();
            Draw.rect(g, x + 3, y + 14, x + 16, y + 16, 0xFF000000);
            Draw.rect(g, x + 3, y + 14, x + 3 + Math.round(13 * f), y + 15, Colors.hsv(f / 3f, 1f, 1f));
        }
        if (hv) hovered = s;
    }

    @Override
    protected void body(GuiGraphicsExtractor g) {
        hovered = ItemStack.EMPTY;
        Player p = live();
        int x = 10, y = 34;
        if (p == null) {
            Draw.center(g, name + " ist nicht mehr in Sichtweite.", W / 2, H / 2 - 4, Ui.MUTED);
            return;
        }
        // Infos
        float hp = p.getHealth(), max = p.getMaxHealth();
        Draw.text(g, name, x, y, ui.accent());
        String hpT = String.format("♥ %.1f / %.0f", hp / 2f, max / 2f);
        Draw.textFlat(g, hpT, W - 10 - Draw.width(hpT), y, 0xFFFF6B6B);
        Draw.textFlat(g, "Rüstung: " + p.getArmorValue() + "   Entfernung: " + Math.round(p.distanceTo(Mc.mc().player)) + " m", x, y + 12, Ui.MUTED);
        y += 28;

        // Rüstung + Hände
        EquipmentSlot[] armor = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        String[] lbl = {"H", "B", "L", "S"};
        for (int i = 0; i < 4; i++) slot(g, x, y + i * 19, p.getItemBySlot(armor[i]), lbl[i]);
        Draw.textFlat(g, "Haupthand", x + 26, y + 5, Ui.DIM);
        slot(g, x + 80, y, p.getMainHandItem(), null);
        Draw.textFlat(g, "Nebenhand", x + 26, y + 24, Ui.DIM);
        slot(g, x + 80, y + 19, p.getOffhandItem(), null);

        ServerPlayer sp = own();
        int iy = y + 4 * 19 + 8;
        if (sp != null) {
            Draw.textFlat(g, "Inventar (eigene Welt)", x, iy, Ui.MUTED);
            iy += 11;
            var inv = sp.getInventory();
            for (int i = 9; i < 36; i++) slot(g, x + ((i - 9) % 9) * 19, iy + ((i - 9) / 9) * 19, inv.getItem(i).copy(), null);
            iy += 3 * 19 + 3;
            for (int i = 0; i < 9; i++) slot(g, x + i * 19, iy, inv.getItem(i).copy(), null);
        } else {
            Draw.round(g, x, iy, W - 10, iy + 40, 5, 0xFF16191D);
            Draw.textFlat(g, "Restliches Inventar: nicht verfügbar", x + 6, iy + 6, Ui.MUTED);
            for (String l : Draw.wrap("Der Server schickt nur Rüstung und Hände anderer Spieler. Mehr anzuzeigen wäre ein Exploit.", W - 32))
            { Draw.textFlat(g, l, x + 6, iy + 18, Ui.DIM); iy += 10; }
        }

        // Rechte Seite: Details zum Item unter der Maus
        int dx = x + 110, dy = y;
        Draw.round(g, dx, dy, W - 10, dy + 74, 5, 0xFF16191D);
        if (!hovered.isEmpty()) {
            Draw.textFlat(g, Draw.ellipsis(hovered.getHoverName().getString(), W - 10 - dx - 10), dx + 5, dy + 5, Ui.TEXT);
            if (hovered.isDamageableItem() && hovered.getMaxDamage() > 0) {
                int left = hovered.getMaxDamage() - hovered.getDamageValue();
                Draw.textFlat(g, "Haltbarkeit: " + left + "/" + hovered.getMaxDamage(), dx + 5, dy + 17, Ui.MUTED);
            }
            if (hovered.isEnchanted()) Draw.textFlat(g, "✧ verzaubert", dx + 5, dy + 29, 0xFFB388FF);
            if (hovered.getCount() > 1) Draw.textFlat(g, "Anzahl: " + hovered.getCount(), dx + 5, dy + 41, Ui.MUTED);
        } else Draw.textFlat(g, "Maus über ein Item halten", dx + 5, dy + 5, Ui.DIM);
    }
}
