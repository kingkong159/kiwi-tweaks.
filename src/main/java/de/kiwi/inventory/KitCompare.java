package de.kiwi.inventory;

import de.kiwi.util.Mc;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Vergleicht ein Kit mit dem aktuellen Inventar. */
public final class KitCompare {
    public enum State { OK, MISSING, WRONG_PLACE, TOO_FEW }

    public record Entry(String id, int want, int have, State state, List<Integer> slots) {}

    public final List<Entry> entries = new ArrayList<>();
    public final boolean[] slotOk = new boolean[Kit.SLOTS];
    public int missing, wrongPlace, ok;

    public KitCompare(Kit kit, Inventory inv) {
        Map<String, Integer> want = new LinkedHashMap<>(), have = new LinkedHashMap<>();
        Map<String, List<Integer>> wantSlots = new LinkedHashMap<>();
        for (int i = 0; i < Kit.SLOTS; i++) {
            if (!kit.items[i].isEmpty()) {
                want.merge(kit.items[i], Math.max(1, kit.counts[i]), Integer::sum);
                wantSlots.computeIfAbsent(kit.items[i], k -> new ArrayList<>()).add(i);
            }
            ItemStack s = i < inv.getContainerSize() ? inv.getItem(i) : ItemStack.EMPTY;
            if (!s.isEmpty()) have.merge(Mc.id(s), s.getCount(), Integer::sum);
            slotOk[i] = kit.items[i].isEmpty() || (!s.isEmpty() && Mc.id(s).equals(kit.items[i]));
        }
        for (Map.Entry<String, Integer> e : want.entrySet()) {
            String id = e.getKey();
            int w = e.getValue(), h = have.getOrDefault(id, 0);
            boolean allPlaced = true;
            for (int s : wantSlots.get(id)) if (!slotOk[s]) allPlaced = false;
            State st;
            if (h == 0) { st = State.MISSING; missing++; }
            else if (h < w) { st = State.TOO_FEW; missing++; }
            else if (!allPlaced) { st = State.WRONG_PLACE; wrongPlace++; }
            else { st = State.OK; ok++; }
            entries.add(new Entry(id, w, h, st, wantSlots.get(id)));
        }
        entries.sort((a, b) -> Integer.compare(a.state() == State.OK ? 3 : a.state().ordinal() == 1 ? 0 : a.state() == State.TOO_FEW ? 1 : 2,
                b.state() == State.OK ? 3 : b.state().ordinal() == 1 ? 0 : b.state() == State.TOO_FEW ? 1 : 2));
    }
}
