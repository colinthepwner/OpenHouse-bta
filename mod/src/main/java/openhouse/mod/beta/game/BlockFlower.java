package openhouse.mod.beta.game;

import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;

import java.util.Random;

public class BlockFlower extends Block {
    public BlockFlower(int id, int tex) {
        super(id, Material.plants);
        blockIndexInTexture = tex;
        setTickOnLoad(true);
        float f = 0.2F;
        setBlockBounds(0.5F - f, 0.0F, 0.5F - f, 0.5F + f, f * 3.0F, 0.5F + f);
    }
    public BlockFlower(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }

    @Override public boolean canPlaceBlockAt(World w, int x, int y, int z) {
        if (view) return super.canPlaceBlockAt(w, x, y, z);
        return super.canPlaceBlockAt(w, x, y, z) && canThisPlantGrowOnThisBlockID(SWorld.getBlockId(w, x, y - 1, z));
    }
    public boolean canThisPlantGrowOnThisBlockID(int id) { return id == Block.grass.blockID || id == Block.dirt.blockID || id == Block.tilledField.blockID; }
    @Override public void onNeighborBlockChange(World w, int x, int y, int z, int id) {
        super.onNeighborBlockChange(w, x, y, z, id);
        if (!view) method_1684(w, x, y, z);
    }
    @Override public void updateTick(World w, int x, int y, int z, Random r) { if (view) super.updateTick(w, x, y, z, r); else method_1684(w, x, y, z); }
    public final void method_1684(World w, int x, int y, int z) {
        if (!canBlockStay(w, x, y, z)) {
            dropBlockAsItem(w, x, y, z, SWorld.getBlockMetadata(w, x, y, z));
            w.setBlockWithNotify(x, y, z, 0);
        }
    }
    @Override public boolean canBlockStay(World w, int x, int y, int z) {
        if (view) return super.canBlockStay(w, x, y, z);
        return (w.getFullBlockLightValue(x, y, z) >= 8 || w.canBlockSeeTheSky(x, y, z)) && canThisPlantGrowOnThisBlockID(SWorld.getBlockId(w, x, y - 1, z));
    }
    @Override public AABB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) { return view ? super.getCollisionBoundingBoxFromPool(w, x, y, z) : null; }
    @Override public boolean isOpaqueCube() { return view ? super.isOpaqueCube() : false; }
    @Override public boolean renderAsNormalBlock() { return view ? super.renderAsNormalBlock() : false; }
    @Override public int getRenderType() { return 1; }
}
