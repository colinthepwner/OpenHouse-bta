package openhouse.mod.beta.game;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;

public class ItemRecord extends Item {
    public String recordName;
    public ItemRecord(int id, String name) { super(id); recordName = name; setMaxStackSize(1); }
    @Override protected void view(int beta) { super.view(beta); recordName = beta == 2257 ? "cat" : "13"; }
    @Override public boolean onItemUse(ItemStack s, Player p, World w, int x, int y, int z, int side) {
        if (SWorld.getBlockId(w, x, y, z) != Block.jukebox.blockID || SWorld.getBlockMetadata(w, x, y, z) != 0) return false;
        if (w.isClientSide) return true;
        ((BlockJukeBox) Block.jukebox).ejectRecord(w, x, y, z, shiftedIndex);
        BlockJukeBox.play(w, x, y, z, shiftedIndex);
        s.consumeItem(p);
        return true;
    }
}
