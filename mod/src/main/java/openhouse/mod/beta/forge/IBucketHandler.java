package openhouse.mod.beta.forge;

import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.World;

public interface IBucketHandler {
    ItemStack fillCustomBucket(World w, int x, int y, int z);
}
