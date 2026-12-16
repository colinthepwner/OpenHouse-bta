package openhouse.mod.beta.ml;

import net.minecraft.core.item.ItemStack;
import openhouse.mod.beta.SItemStack;

import java.util.Random;

public class DungeonLoot {
    public final ItemStack loot;
    public final int min, max;
    public DungeonLoot(ItemStack s) { this(s, SItemStack.get_stackSize(s), SItemStack.get_stackSize(s)); }
    public DungeonLoot(ItemStack s, int lo, int hi) { loot = s.copy(); loot.stackSize = 1; min = lo; max = hi; }
    public ItemStack getStack() { ItemStack s = loot.copy(); s.stackSize = min + new Random().nextInt(max - min + 1); return s; }
}
