package openhouse.mod.beta.forge;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.World;

public interface IUseItemFirst {
    boolean onItemUseFirst(ItemStack s, Player p, World w, int x, int y, int z, int side);
}
