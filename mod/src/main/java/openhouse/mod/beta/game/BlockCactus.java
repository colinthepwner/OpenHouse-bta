package openhouse.mod.beta.game;

import java.util.Random;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SEntity;
import openhouse.mod.beta.SWorld;

public class BlockCactus extends Block {
    public BlockCactus(int id, int tex) { super(id, tex, Material.cactus); setTickOnLoad(true); }
    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }
    @Override public int getRenderType() { return 13; }
    @Override public int getBlockTextureFromSide(int side) { return side == 1 ? blockIndexInTexture - 1 : side == 0 ? blockIndexInTexture + 1 : blockIndexInTexture; }
    @Override public void updateTick(World w, int x, int y, int z, Random r) {
        if (view) { super.updateTick(w, x, y, z, r); return; }
        if (!SWorld.isAirBlock(w, x, y + 1, z)) return;
        int n = 1, m = SWorld.getBlockMetadata(w, x, y, z);
        while (SWorld.getBlockId(w, x, y - n, z) == blockID) n++;
        if (n >= 3) return;
        if (m == 15) SWorld.setBlockWithNotify(w, x, y + 1, z, blockID);
        SWorld.setBlockMetadataWithNotify(w, x, y, z, m == 15 ? 0 : m + 1);
    }
    @Override public void onNeighborBlockChange(World w, int x, int y, int z, int id) { if (view) super.onNeighborBlockChange(w, x, y, z, id); else if (!canBlockStay(w, x, y, z)) Hung.fall(this, w, x, y, z); }
    @Override public boolean canPlaceBlockAt(World w, int x, int y, int z) { return super.canPlaceBlockAt(w, x, y, z) && (view || canBlockStay(w, x, y, z)); }
    @Override public boolean canBlockStay(World w, int x, int y, int z) {
        if (view) return super.canBlockStay(w, x, y, z);
        for (int[] d : new int[][] { { -1, 0 }, { 1, 0 }, { 0, -1 }, { 0, 1 } }) if (SWorld.getBlockMaterial(w, x + d[0], y, z + d[1]).isSolid()) return false;
        int id = SWorld.getBlockId(w, x, y - 1, z);
        return id == Block.cactus.blockID || id == Block.sand.blockID;
    }
    @Override public AABB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) { return AABB.getPermanentBB(x + 0.0625, y, z + 0.0625, x + 0.9375, y + 0.9375, z + 0.9375); }
    @Override public AABB getSelectedBoundingBoxFromPool(World w, int x, int y, int z) { return AABB.getPermanentBB(x + 0.0625, y, z + 0.0625, x + 0.9375, y + 1.0, z + 0.9375); }
    @Override public void onEntityCollidedWithBlock(World w, int x, int y, int z, Entity e) { if (view) super.onEntityCollidedWithBlock(w, x, y, z, e); else SEntity.attackEntityFrom(e, null, 1); }
    public BlockCactus(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
