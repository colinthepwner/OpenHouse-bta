package openhouse.mod.beta.game;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SItem;

public class ItemMinecart extends Item {
    public int minecartType;
    public ItemMinecart(int id, int type) { super(id); setMaxStackSize(1); minecartType = type; }
    @Override protected void view(int beta) { super.view(beta); minecartType = beta == 342 ? 1 : beta == 343 ? 2 : 0; }
    @Override public boolean onItemUse(ItemStack s, Player p, World w, int x, int y, int z, int side) { return SItem.onItemUse(SItem.item(minecartType == 1 ? 342 : minecartType == 2 ? 343 : 328), s, p, w, x, y, z, side); }
}
