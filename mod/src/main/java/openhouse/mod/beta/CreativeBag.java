package openhouse.mod.beta;

import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.core.InventoryAction;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.player.inventory.container.Container;
import net.minecraft.core.player.inventory.container.ContainerCrafting;
import net.minecraft.core.player.inventory.container.ContainerInventory;
import net.minecraft.core.player.inventory.menu.MenuInventory;
import net.minecraft.core.player.inventory.menu.MenuInventoryCreative;
import net.minecraft.core.player.inventory.slot.Slot;
import net.minecraft.core.player.inventory.slot.SlotCreative;
import net.minecraft.core.player.inventory.slot.SlotResult;

import java.util.ArrayList;
import java.util.List;

public class CreativeBag extends MenuInventoryCreative {
    final int first;
    public final MenuInventory his;
    public CreativeBag(ContainerInventory i, MenuInventory his) {
        super(i);
        this.his = his;
        List<Slot> left = new ArrayList<>(slots);
        first = slots.size();
        for (Slot s : his.slots) {
            Slot o = same(left, s, his);
            if (o != null) { o.x = s.x; o.y = s.y; left.remove(o); continue; }

            if (s.getContainer() == inventory && at(s) < inventory.mainInventory.length + inventory.armorInventory.length || grid(s, his) || result(s, his)) continue;
            s.index = slots.size();
            slots.add(s);
            lastSlots.add(null);
        }
    }
    static boolean grid(Slot s, MenuInventory m) { return s.getContainer() == m.craftSlots || s.getContainer() instanceof ContainerCrafting; }
    static boolean result(Slot s, MenuInventory m) { return s.getContainer() == m.resultSlots || s instanceof SlotResult; }
    private Slot same(List<Slot> left, Slot s, MenuInventory his) {
        boolean g = grid(s, his), r = result(s, his);
        Container c = s.getContainer();
        int n = at(s);

        if (g) { int w = Math.max(2, (int) Math.round(Math.sqrt(c.getContainerSize()))); n = n % w < 2 && n / w < 2 ? n / w * 2 + n % w : -2; }
        for (Slot o : left) {
            if (o instanceof SlotCreative) continue;
            if (r ? result(o, this) : g ? !result(o, this) && grid(o, this) && at(o) == n : c == inventory && o.getContainer() == c && n == at(o)) return o;
        }
        return null;
    }
    private static int at(Slot s) {
        Container c = s.getContainer();
        for (int i = 0, n = c.getContainerSize(); i < n; i++) if (s.isAt(c, i)) return i;
        return -1;
    }

    static void back(MenuInventory his) { for (int n = 0; n < his.slots.size(); n++) his.slots.get(n).index = n; }

    @Override public IntList getMoveSlots(InventoryAction a, Slot s, int target, Player p) { return s.index < first ? super.getMoveSlots(a, s, target, p) : IntList.of(s.index); }
}
