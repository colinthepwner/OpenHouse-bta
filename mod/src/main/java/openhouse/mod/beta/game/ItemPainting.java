package openhouse.mod.beta.game;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SItem;

public class ItemPainting extends Item {
    public ItemPainting(int id) { super(id); }
    @Override public boolean onItemUse(ItemStack s, Player p, World w, int x, int y, int z, int side) { return SItem.onItemUse(SItem.item(321), s, p, w, x, y, z, side); }
}
