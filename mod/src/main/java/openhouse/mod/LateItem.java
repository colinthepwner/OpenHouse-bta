package openhouse.mod;

import net.minecraft.core.block.Block;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.item.Item;

import java.lang.reflect.Field;
import java.util.function.Supplier;

public final class LateItem {
    private LateItem() { }
    static Field has_init, stat_parent;

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void make(Object block) {
        try {
            if (!(block instanceof Block)) return;
            Block<?> b = (Block<?>) block;
            int id = b.id();
            Item[] l = Item.itemsList;
            if (id < 0 || id >= l.length || l[id] != null || b.blockItemSupplier == null) return;
            if (has_init == null) {
                stat_parent = Block.class.getDeclaredField("statParent");
                stat_parent.setAccessible(true);
                Field f = Blocks.class.getDeclaredField("hasInit");
                f.setAccessible(true);
                has_init = f;
            }
            if (!has_init.getBoolean(null)) return;
            Item it = b.blockItemSupplier.get();
            if (it == null) return;
            Supplier p = (Supplier) stat_parent.get(b);
            if (p != null) it.setStatParent(p);
            if (l[id] == null) l[id] = it;
        } catch (Throwable t) { System.out.println("[OpenHouse] a late block's item: " + t); }
    }
}
