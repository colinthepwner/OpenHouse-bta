package openhouse.mod.beta.ml;

import net.minecraft.core.item.ItemStack;

public interface IReachBlock {
    boolean reachBlockItemMatches(ItemStack s);
    float getReachBlock(ItemStack s);
}
