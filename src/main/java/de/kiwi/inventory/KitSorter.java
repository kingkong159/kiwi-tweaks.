package de.kiwi.inventory;

import de.kiwi.util.Mc;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Method;
import java.util.ArrayDeque;

/**
 * Räumt das Inventar nach einem Kit ein – mit ganz normalen Inventar-Klicks (wie wenn du selbst klickst),
 * nur ein paar Klicks pro Tick und nur, während dein Inventar offen ist.
 * Es werden keine Items erzeugt: fehlende Items bleiben fehlend.
 * Hinweis: Manche Server verbieten automatisches Sortieren – dann bitte nicht benutzen.
 */
public final class KitSorter {
    private KitSorter() {}

    private static Kit kit;
    private static final ArrayDeque<Integer> clicks = new ArrayDeque<>();   // Menü-Plätze, je ein Linksklick
    private static int clicksPerTick = 2;
    private static Method clickMethod;
    private static Object pickup;
    public static String status = "";

    public static boolean running() { return kit != null; }

    public static void start(Kit k, int speed) {
        kit = k;
        clicksPerTick = Math.max(1, speed);
        clicks.clear();
        status = "Sortiere „" + k.name + "“…";
    }

    public static void stop(String msg) { kit = null; clicks.clear(); status = msg; Mc.actionbar("§a" + msg); }

    public static void tick() {
        if (kit == null) return;
        Minecraft mc = Mc.mc();
        if (mc.player == null) { stop("Abgebrochen"); return; }
        if (!(Mc.screen() instanceof InventoryScreen) || mc.player.containerMenu != mc.player.inventoryMenu) return; // wartet, bis Inventar offen ist
        if (clicks.isEmpty()) {
            if (!mc.player.containerMenu.getCarried().isEmpty()) {
                // Etwas hängt an der Maus: in einen freien Platz legen
                int free = freeSlot(mc.player.getInventory());
                if (free < 0) { stop("Kein freier Platz – Sortieren beendet"); return; }
                clicks.add(Kit.menuSlot(free));
            } else if (!planNext(mc.player.getInventory())) {
                stop("Kit „" + kit.name + "“ eingeräumt ✔");
                return;
            }
        }
        for (int i = 0; i < clicksPerTick && !clicks.isEmpty(); i++) click(clicks.poll());
    }

    /** Sucht den nächsten falsch belegten Platz und plant einen Tausch (3 Klicks). */
    private static boolean planNext(Inventory inv) {
        for (int target = 0; target < Kit.SLOTS; target++) {
            String want = kit.items[target];
            if (want.isEmpty()) continue;
            ItemStack cur = inv.getItem(target);
            if (!cur.isEmpty() && Mc.id(cur).equals(want)) continue;
            int src = findSource(inv, want, target);
            if (src < 0) continue;              // fehlt im Inventar → überspringen
            int a = Kit.menuSlot(src), b = Kit.menuSlot(target);
            clicks.add(a); clicks.add(b);
            if (!cur.isEmpty()) clicks.add(a);  // altes Item auf den frei gewordenen Platz
            return true;
        }
        return false;
    }

    private static int findSource(Inventory inv, String id, int except) {
        // zuerst Plätze nehmen, die im Kit nicht genau dieses Item brauchen
        for (int i = 0; i < Kit.SLOTS; i++) {
            if (i == except) continue;
            ItemStack s = inv.getItem(i);
            if (s.isEmpty() || !Mc.id(s).equals(id)) continue;
            if (!kit.items[i].equals(id)) return i;
        }
        return -1;
    }

    private static int freeSlot(Inventory inv) {
        for (int i = 9; i < 36; i++) if (inv.getItem(i).isEmpty()) return i;
        for (int i = 0; i < 9; i++) if (inv.getItem(i).isEmpty()) return i;
        return -1;
    }

    /** Normaler Linksklick auf einen Platz (über die Minecraft-Methode, die das Inventar selbst benutzt). */
    private static void click(int menuSlot) {
        Minecraft mc = Mc.mc();
        try {
            if (clickMethod == null) {
                for (Method m : mc.gameMode.getClass().getMethods()) {
                    Class<?>[] p = m.getParameterTypes();
                    if (p.length == 5 && p[0] == int.class && p[1] == int.class && p[2] == int.class && p[3].isEnum()) {
                        Object pk = null;
                        for (Object c : p[3].getEnumConstants()) if (c.toString().equals("PICKUP")) pk = c;
                        if (pk != null) { clickMethod = m; pickup = pk; break; }
                    }
                }
                if (clickMethod == null) { stop("Sortieren wird in dieser Version nicht unterstützt"); return; }
            }
            clickMethod.invoke(mc.gameMode, mc.player.containerMenu.containerId, menuSlot, 0, pickup, mc.player);
        } catch (Throwable e) {
            stop("Sortieren fehlgeschlagen: " + e.getClass().getSimpleName());
        }
    }
}
