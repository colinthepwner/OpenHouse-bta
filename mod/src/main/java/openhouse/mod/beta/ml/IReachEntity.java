package openhouse.mod.beta.ml;

import net.minecraft.core.item.ItemStack;

public interface IReachEntity {
    boolean reachEntityItemMatches(ItemStack s);
    float getReachEntity(ItemStack s);
}
