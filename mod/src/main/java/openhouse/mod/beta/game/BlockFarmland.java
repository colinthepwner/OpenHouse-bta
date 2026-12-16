package openhouse.mod.beta.game;

import java.util.Random;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;

public class BlockFarmland extends Block {
    public BlockFarmland(int id) { super(id, Material.ground); blockIndexInTexture = 87; setTickOnLoad(true); setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.9375F, 1.0F); setLightOpacity(255); }
    @Override public int getBlockTextureFromSideAndMetadata(int side, int meta) { return side == 1 ? meta > 0 ? 86 : 87 : 2; }
    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }
    @Override public int idDropped(int meta, Random r) { return Block.dirt.blockID; }
    @Override public AABB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) { return AABB.getPermanentBB(x, y, z, x + 1, y + 1, z + 1); }
    @Override public void updateTick(World w, int x, int y, int z, Random r) {
        if (view) { super.updateTick(w, x, y, z, r); return; }
        if (r.nextInt(5) != 0) return;
        int m = SWorld.getBlockMetadata(w, x, y, z);
        if (wet(w, x, y, z) || w.canBlockBeRainedOn(x, y + 1, z)) SWorld.setBlockMetadataWithNotify(w, x, y, z, 7);
        else if (m > 0) SWorld.setBlockMetadataWithNotify(w, x, y, z, m - 1);
        else if (SWorld.getBlockId(w, x, y + 1, z) != Block.crops.blockID) SWorld.setBlockWithNotify(w, x, y, z, Block.dirt.blockID);
    }
    private static boolean wet(World w, int x, int y, int z) {
        for (int a = x - 4; a <= x + 4; a++) for (int b = y; b <= y + 1; b++) for (int c = z - 4; c <= z + 4; c++) if (SWorld.getBlockMaterial(w, a, b, c) == Material.water) return true;
        return false;
    }
    @Override public void onEntityWalking(World w, int x, int y, int z, Entity e) { if (view) super.onEntityWalking(w, x, y, z, e); else if (w.rand.nextInt(4) == 0) SWorld.setBlockWithNotify(w, x, y, z, Block.dirt.blockID); }
    @Override public void onNeighborBlockChange(World w, int x, int y, int z, int id) { if (view) super.onNeighborBlockChange(w, x, y, z, id); else if (SWorld.getBlockMaterial(w, x, y + 1, z).isSolid()) SWorld.setBlockWithNotify(w, x, y, z, Block.dirt.blockID); }
    public BlockFarmland(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
