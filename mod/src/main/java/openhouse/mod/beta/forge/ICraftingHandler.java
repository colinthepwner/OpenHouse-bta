package openhouse.mod.beta.forge;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import openhouse.mod.beta.game.IInventory;

public interface ICraftingHandler {
    void onTakenFromCrafting(Player p, ItemStack s, IInventory grid);
}
