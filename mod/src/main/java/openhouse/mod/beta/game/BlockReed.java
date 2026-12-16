package openhouse.mod.beta.game;

import java.util.Random;
import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;

public class BlockReed extends Block {
    public BlockReed(int id, int tex) { super(id, Material.plants); blockIndexInTexture = tex; setBlockBounds(0.125F, 0.0F, 0.125F, 0.875F, 1.0F, 0.875F); setTickOnLoad(true); }
    @Override public AABB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) { return null; }
    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }
    @Override public int getRenderType() { return 1; }
    @Override public int idDropped(int meta, Random r) { return 338; }
    @Override public void updateTick(World w, int x, int y, int z, Random r) {
        if (view) { super.updateTick(w, x, y, z, r); return; }
        if (!SWorld.isAirBlock(w, x, y + 1, z)) return;
        int n = 1, m = SWorld.getBlockMetadata(w, x, y, z);
        while (SWorld.getBlockId(w, x, y - n, z) == blockID) n++;
        if (n >= 3) return;
        if (m == 15) SWorld.setBlockWithNotify(w, x, y + 1, z, blockID);
        SWorld.setBlockMetadataWithNotify(w, x, y, z, m == 15 ? 0 : m + 1);
    }
    @Override public boolean canPlaceBlockAt(World w, int x, int y, int z) {
        if (view) return super.canPlaceBlockAt(w, x, y, z);
        int id = SWorld.getBlockId(w, x, y - 1, z);
        if (id == blockID) return true;
        if (id != Block.grass.blockID && id != Block.dirt.blockID) return false;
        for (int[] d : new int[][] { { -1, 0 }, { 1, 0 }, { 0, -1 }, { 0, 1 } }) if (SWorld.getBlockMaterial(w, x + d[0], y - 1, z + d[1]) == Material.water) return true;
        return false;
    }
    @Override public boolean canBlockStay(World w, int x, int y, int z) { return view ? super.canBlockStay(w, x, y, z) : canPlaceBlockAt(w, x, y, z); }
    @Override public void onNeighborBlockChange(World w, int x, int y, int z, int id) { if (view) super.onNeighborBlockChange(w, x, y, z, id); else checkBlockCoordValid(w, x, y, z); }
    public final void checkBlockCoordValid(World w, int x, int y, int z) { if (!canBlockStay(w, x, y, z)) Hung.fall(this, w, x, y, z); }
    public BlockReed(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
