package openhouse.mod.beta.game;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SItem;

public class ItemRedstone extends Item {
    public ItemRedstone(int id) { super(id); }
    @Override public boolean onItemUse(ItemStack s, Player p, World w, int x, int y, int z, int side) { return SItem.onItemUse(SItem.item(331), s, p, w, x, y, z, side); }
}
