package openhouse.mod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.item.ItemStack;

public final class Drops {
    private Drops() { }

    public static ItemStack[] real(ItemStack[] l) {
        if (l == null) return null;
        List<ItemStack> ok = new ArrayList<>(l.length);
        for (ItemStack s : l) if (s != null) ok.add(s);
        return ok.size() == l.length ? l : ok.toArray(new ItemStack[0]);
    }
}
