package openhouse.mod.beta.game;

import java.util.Random;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;

public class BlockSand extends Block {
    public static boolean fallInstantly = false;
    public BlockSand(int id, int tex) { super(id, tex, Material.sand); }
    @Override public void onBlockAdded(World w, int x, int y, int z) { SWorld.scheduleBlockUpdate(w, x, y, z, blockID, tickRate()); }
    @Override public void onNeighborBlockChange(World w, int x, int y, int z, int id) { SWorld.scheduleBlockUpdate(w, x, y, z, blockID, tickRate()); }
    @Override public void updateTick(World w, int x, int y, int z, Random r) { tryToFall(w, x, y, z); }
    @Override public int tickRate() { return 3; }
    public void tryToFall(World w, int x, int y, int z) {
        if (y < 0 || !canFallBelow(w, x, y - 1, z)) return;
        if (!fallInstantly && SWorld.checkChunksExist(w, x - 32, y - 32, z - 32, x + 32, y + 32, z + 32)) {
            w.entityJoinedWorld(new net.minecraft.core.entity.EntityFallingBlock(w, x + 0.5, y + 0.5, z + 0.5, w.getBlockId(x, y, z), w.getBlockMetadata(x, y, z), null));
            return;
        }
        int meta = SWorld.getBlockMetadata(w, x, y, z);
        SWorld.setBlockWithNotify(w, x, y, z, 0);
        while (y > 0 && canFallBelow(w, x, y - 1, z)) y--;
        if (y > 0) SWorld.setBlockAndMetadataWithNotify(w, x, y, z, blockID, meta);
    }
    public static boolean canFallBelow(World w, int x, int y, int z) {
        int id = SWorld.getBlockId(w, x, y, z);
        if (id == 0 || id == Block.fire.blockID) return true;
        Material m = SWorld.getBlockMaterial(w, x, y, z);
        return m == Material.water || m == Material.lava;
    }
    public BlockSand(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
