package openhouse.mod.beta.game;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SItem;

public class ItemSign extends Item {
    public ItemSign(int id) { super(id); setMaxStackSize(1); }
    @Override public boolean onItemUse(ItemStack s, Player p, World w, int x, int y, int z, int side) { return SItem.onItemUse(SItem.item(323), s, p, w, x, y, z, side); }
}
