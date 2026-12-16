package openhouse.mod.beta.game;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;

public class ItemSeeds extends Item {
    public int field_1430;
    public ItemSeeds(int id, int crop) { super(id); field_1430 = crop; }
    @Override protected void view(int beta) { super.view(beta); field_1430 = Block.crops.blockID; }
    @Override public boolean onItemUse(ItemStack s, Player p, World w, int x, int y, int z, int side) {
        if (side != 1 || SWorld.getBlockId(w, x, y, z) != Block.tilledField.blockID || !SWorld.isAirBlock(w, x, y + 1, z)) return false;
        SWorld.setBlockWithNotify(w, x, y + 1, z, field_1430);
        s.consumeItem(p);
        return true;
    }
}
