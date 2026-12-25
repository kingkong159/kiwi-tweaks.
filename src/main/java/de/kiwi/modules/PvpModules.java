package de.kiwi.modules;

import de.kiwi.util.Colors;
import de.kiwi.util.Draw;
import de.kiwi.util.Mc;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayDeque;

/**
 * PvP-Anzeigen. Alle zeigen nur Infos, die Minecraft dir sowieso gibt (eigene Rüstung, eigenes Inventar,
 * eigene Klicks, eigene Gesundheit) – übersichtlicher dargestellt. Keine Vorteile gegenüber anderen Spielern.
 */
public final class PvpModules {
    private PvpModules() {}

    static void durabilityBar(GuiGraphicsExtractor g, ItemStack s, int x, int y) {
        if (!s.isDamageableItem() || s.getMaxDamage() <= 0) return;
        float f = 1f - s.getDamageValue() / (float) s.getMaxDamage();
        Draw.rect(g, x + 2, y + 13, x + 15, y + 15, 0xFF000000);
        Draw.rect(g, x + 2, y + 13, x + 2 + Math.round(13 * f), y + 14, Colors.hsv(f / 3f, 1f, 1f));
    }

    /** Rüstungs-Anzeige mit Haltbarkeit. */
    public static final class ArmorHud extends HudModule {
        public final Setting.Mode layout = add(new Setting.Mode("layout", "Anordnung", "Untereinander oder nebeneinander", 0, "Senkrecht", "Waagerecht"));
        public final Setting.Mode text = add(new Setting.Mode("text_mode", "Haltbarkeit", "Wie die Haltbarkeit angezeigt wird", 1, "Aus", "Prozent", "Zahl"));
        public final Setting.Bool hands = add(new Setting.Bool("hands", "Hände anzeigen", "Auch Haupt- und Nebenhand", true));
        private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};

        public ArmorHud() { super("armor_hud", "Armor HUD", "Deine Rüstung mit Haltbarkeit am Bildschirmrand.", Category.PVP, false, 98, 60); }

        private int count() { return hands.value ? 6 : 4; }
        private int cellW() { return text.is("Aus") ? 18 : 52; }

        @Override protected int[] size() { return layout.is("Senkrecht") ? new int[]{cellW(), count() * 18} : new int[]{count() * cellW(), 18}; }

        @Override
        protected void content(GuiGraphicsExtractor g) {
            Player p = Mc.mc().player;
            for (int i = 0; i < count(); i++) {
                ItemStack s = p.getItemBySlot(SLOTS[i]);
                int cx = layout.is("Senkrecht") ? 0 : i * cellW(), cy = layout.is("Senkrecht") ? i * 18 : 0;
                if (s.isEmpty()) { Draw.rect(g, cx + 2, cy + 2, cx + 16, cy + 16, 0x30FFFFFF); continue; }
                Draw.item(g, s, cx + 1, cy + 1);
                durabilityBar(g, s, cx, cy + 1);
                if (!text.is("Aus")) {
                    String t;
                    if (s.isDamageableItem() && s.getMaxDamage() > 0) {
                        int left = s.getMaxDamage() - s.getDamageValue();
                        t = text.is("Prozent") ? Math.round(100f * left / s.getMaxDamage()) + "%" : String.valueOf(left);
                    } else t = s.getCount() > 1 ? "×" + s.getCount() : "";
                    Draw.text(g, t, cx + 20, cy + 5, textColor.get());
                }
            }
        }
    }

    /** Totem-Zähler: wie viele Totems du noch hast (+ gepoppte Totems seit dem letzten Tod). */
    public static final class TotemCounter extends HudModule {
        public final Setting.Bool showPops = add(new Setting.Bool("pops", "Pops zählen", "Gepoppte Totems seit dem letzten Tod anzeigen", true));
        public final Setting.Bool warn = add(new Setting.Bool("warn", "Warnfarbe", "Rot, wenn kein Totem in der Nebenhand ist", true));

        public TotemCounter() { super("totem_counter", "Totem-Zähler", "Zeigt, wie viele Totems du noch im Inventar hast.", Category.PVP, false, 52, 78); }

        private int totems() {
            Inventory inv = Mc.mc().player.getInventory();
            int n = 0;
            for (int i = 0; i < inv.getContainerSize(); i++) { ItemStack s = inv.getItem(i); if (s.is(Items.TOTEM_OF_UNDYING)) n += s.getCount(); }
            return n;
        }

        private String label() {
            String s = String.valueOf(totems());
            if (showPops.value && Modules.TOTEM.pops > 0) s += "  (-" + Modules.TOTEM.pops + ")";
            return s;
        }

        @Override protected int[] size() { return new int[]{20 + Draw.width(label()), 16}; }

        @Override
        protected void content(GuiGraphicsExtractor g) {
            Draw.item(g, new ItemStack(Items.TOTEM_OF_UNDYING), 0, 0);
            boolean off = Mc.mc().player.getOffhandItem().is(Items.TOTEM_OF_UNDYING);
            int c = warn.value && !off ? 0xFFFF5555 : textColor.get();
            Draw.text(g, label(), 19, 4, c);
        }
    }

    /** Klicks pro Sekunde (links/rechts). */
    public static final class Cps extends HudModule {
        public final Setting.Bool right = add(new Setting.Bool("right", "Rechtsklicks", "Auch Rechtsklicks anzeigen", true));
        private final ArrayDeque<Long> l = new ArrayDeque<>(), r = new ArrayDeque<>();
        private boolean lDown, rDown;

        public Cps() { super("cps", "CPS-Anzeige", "Zeigt deine Klicks pro Sekunde.", Category.PVP, false, 2, 2); }

        @Override
        public void tick() {
            boolean a = Mc.mc().options.keyAttack.isDown(), u = Mc.mc().options.keyUse.isDown();
            long now = System.currentTimeMillis();
            if (a && !lDown) l.add(now);
            if (u && !rDown) r.add(now);
            lDown = a; rDown = u;
            while (!l.isEmpty() && now - l.peekFirst() > 1000) l.pollFirst();
            while (!r.isEmpty() && now - r.peekFirst() > 1000) r.pollFirst();
        }

        private String label() { return right.value ? l.size() + " | " + r.size() + " CPS" : l.size() + " CPS"; }
        @Override protected int[] size() { return new int[]{Draw.width(label()), 9}; }
        @Override protected void content(GuiGraphicsExtractor g) { Draw.text(g, label(), 0, 0, textColor.get()); }
    }

    /** Warnung bei wenig Leben: roter, pulsierender Rand. */
    public static final class LowHealth extends Module {
        public final Setting.Slider threshold = add(new Setting.Slider("threshold", "Ab Herzen", "Ab wie vielen Herzen gewarnt wird", 4, 1, 10, 0.5f, " ♥"));
        public final Setting.Color color = add(new Setting.Color("color", "Farbe", "Farbe des Randes", 0xFFFF3030, false));
        public final Setting.Slider strength = add(new Setting.Slider("strength", "Stärke", "Wie stark der Rand leuchtet", 0.6f, 0.1f, 1f, 0.05f, ""));

        public LowHealth() { super("low_health", "Wenig-Leben-Warnung", "Roter, pulsierender Bildschirmrand bei wenig Leben.", Category.PVP, false); }

        @Override
        public void renderHud(GuiGraphicsExtractor g) {
            Player p = Mc.mc().player;
            if (p == null || p.isCreative() || p.isSpectator()) return;
            float hp = p.getHealth() / 2f;
            if (hp > threshold.value || hp <= 0) return;
            float pulse = 0.6f + 0.4f * (float) Math.sin(System.currentTimeMillis() / 180.0);
            int a = (int) (170 * strength.value * pulse * (1.2f - hp / threshold.value * 0.6f));
            int w = g.guiWidth(), h = g.guiHeight(), c = color.opaque(), t = Math.max(12, h / 9);
            int on = Colors.withAlpha(c, a), off = Colors.withAlpha(c, 0);
            Draw.vgrad(g, 0, 0, w, t, on, off);
            Draw.vgrad(g, 0, h - t, w, h, off, on);
            Draw.hgrad(g, 0, t, t, h - t, on, off);
            Draw.hgrad(g, w - t, t, w, h - t, off, on);
        }
    }
}
