package openhouse.mod.beta.game;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.World;

public class ItemReed extends Item {
    public int field_1062;
    public ItemReed(int id, Block b) { super(id); field_1062 = b.blockID; }
    @Override protected void view(int beta) { super.view(beta); field_1062 = beta == 354 ? 92 : beta == 356 ? 93 : 83; }
    @Override public boolean onItemUse(ItemStack s, Player p, World w, int x, int y, int z, int side) { return ItemBlock.place(s, p, w, x, y, z, side, field_1062, 0); }
}
