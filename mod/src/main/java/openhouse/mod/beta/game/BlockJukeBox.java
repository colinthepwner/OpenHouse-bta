package openhouse.mod.beta.game;

import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;

public class BlockJukeBox extends Block {
    public BlockJukeBox(int id, int tex) { super(id, tex, Material.wood); }
    @Override public int getBlockTextureFromSide(int side) { return blockIndexInTexture + (side == 1 ? 1 : 0); }

    public void ejectRecord(World w, int x, int y, int z, int item) {
        if (w.isClientSide) return;
        net.minecraft.core.block.entity.TileEntity t = w.getTileEntity(x, y, z);
        if (!(t instanceof net.minecraft.core.block.entity.TileEntityJukebox)) return;
        ((net.minecraft.core.block.entity.TileEntityJukebox) t).record = openhouse.mod.beta.Beta.item_to_bta(item);
        t.setChanged();
        SWorld.setBlockMetadataWithNotify(w, x, y, z, 1);
    }
    static void play(World w, int x, int y, int z, int item) { w.playBlockEvent(null, 1005, x, y, z, openhouse.mod.beta.Beta.item_to_bta(item)); }
    public BlockJukeBox(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
