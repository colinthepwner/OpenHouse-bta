package openhouse.mod.beta.forge;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;

public interface IDestroyToolHandler {
    void onDestroyCurrentItem(Player p, ItemStack s);
}
