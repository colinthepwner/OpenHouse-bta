package openhouse.mod.beta.ml;

import net.minecraft.core.item.ItemStack;

public interface IReach {
    boolean reachItemMatches(ItemStack s);
    float getReach(ItemStack s);
}
