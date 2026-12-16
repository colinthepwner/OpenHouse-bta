package openhouse.mod.beta.game;

import java.util.Random;
import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import openhouse.mod.beta.SWorld;

public class BlockTorch extends Block {
    public BlockTorch(int id, int tex) { super(id, tex, Material.circuits); setTickOnLoad(true); }
    @Override public AABB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) { return null; }
    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }
    @Override public int getRenderType() { return 2; }

    public boolean method_1674(World w, int x, int y, int z) { return SWorld.isBlockNormalCube(w, x, y, z) || SWorld.getBlockId(w, x, y, z) == Block.fence.blockID; }
    @Override public boolean canPlaceBlockAt(World w, int x, int y, int z) {
        return SWorld.isBlockNormalCube(w, x - 1, y, z) || SWorld.isBlockNormalCube(w, x + 1, y, z) || SWorld.isBlockNormalCube(w, x, y, z - 1) || SWorld.isBlockNormalCube(w, x, y, z + 1) || method_1674(w, x, y - 1, z);
    }
    @Override public void onBlockPlaced(World w, int x, int y, int z, int side) {
        int m = SWorld.getBlockMetadata(w, x, y, z);
        if (side == 1 && method_1674(w, x, y - 1, z)) m = 5;
        if (side == 2 && SWorld.isBlockNormalCube(w, x, y, z + 1)) m = 4;
        if (side == 3 && SWorld.isBlockNormalCube(w, x, y, z - 1)) m = 3;
        if (side == 4 && SWorld.isBlockNormalCube(w, x + 1, y, z)) m = 2;
        if (side == 5 && SWorld.isBlockNormalCube(w, x - 1, y, z)) m = 1;
        SWorld.setBlockMetadataWithNotify(w, x, y, z, m);
    }
    @Override public void updateTick(World w, int x, int y, int z, Random r) { if (view) super.updateTick(w, x, y, z, r); else if (SWorld.getBlockMetadata(w, x, y, z) == 0) onBlockAdded(w, x, y, z); }
    @Override public void onBlockAdded(World w, int x, int y, int z) {
        if (view) return;
        if (SWorld.isBlockNormalCube(w, x - 1, y, z)) SWorld.setBlockMetadataWithNotify(w, x, y, z, 1);
        else if (SWorld.isBlockNormalCube(w, x + 1, y, z)) SWorld.setBlockMetadataWithNotify(w, x, y, z, 2);
        else if (SWorld.isBlockNormalCube(w, x, y, z - 1)) SWorld.setBlockMetadataWithNotify(w, x, y, z, 3);
        else if (SWorld.isBlockNormalCube(w, x, y, z + 1)) SWorld.setBlockMetadataWithNotify(w, x, y, z, 4);
        else if (method_1674(w, x, y - 1, z)) SWorld.setBlockMetadataWithNotify(w, x, y, z, 5);
        dropTorchIfCantStay(w, x, y, z);
    }
    @Override public void onNeighborBlockChange(World w, int x, int y, int z, int id) {
        if (view) { super.onNeighborBlockChange(w, x, y, z, id); return; }
        if (!dropTorchIfCantStay(w, x, y, z)) return;
        int m = SWorld.getBlockMetadata(w, x, y, z);
        boolean off = m == 1 && !SWorld.isBlockNormalCube(w, x - 1, y, z) || m == 2 && !SWorld.isBlockNormalCube(w, x + 1, y, z) || m == 3 && !SWorld.isBlockNormalCube(w, x, y, z - 1)
            || m == 4 && !SWorld.isBlockNormalCube(w, x, y, z + 1) || m == 5 && !method_1674(w, x, y - 1, z);
        if (off) { dropBlockAsItem(w, x, y, z, m); SWorld.setBlockWithNotify(w, x, y, z, 0); }
    }
    public boolean dropTorchIfCantStay(World w, int x, int y, int z) {
        if (canPlaceBlockAt(w, x, y, z)) return true;
        dropBlockAsItem(w, x, y, z, SWorld.getBlockMetadata(w, x, y, z));
        SWorld.setBlockWithNotify(w, x, y, z, 0);
        return false;
    }
    @Override public void setBlockBoundsBasedOnState(WorldSource w, int x, int y, int z) {
        int m = SWorld.getBlockMetadata(w, x, y, z) & 7;
        if (m == 1) setBlockBounds(0.0F, 0.2F, 0.35F, 0.3F, 0.8F, 0.65F);
        else if (m == 2) setBlockBounds(0.7F, 0.2F, 0.35F, 1.0F, 0.8F, 0.65F);
        else if (m == 3) setBlockBounds(0.35F, 0.2F, 0.0F, 0.65F, 0.8F, 0.3F);
        else if (m == 4) setBlockBounds(0.35F, 0.2F, 0.7F, 0.65F, 0.8F, 1.0F);
        else setBlockBounds(0.4F, 0.0F, 0.4F, 0.6F, 0.6F, 0.6F);
    }
    @Override public void randomDisplayTick(World w, int x, int y, int z, Random r) {
        if (view) { super.randomDisplayTick(w, x, y, z, r); return; }
        int m = SWorld.getBlockMetadata(w, x, y, z);
        double a = x + 0.5 + (m == 1 ? -0.27 : m == 2 ? 0.27 : 0.0), b = y + 0.7 + (m >= 1 && m <= 4 ? 0.22 : 0.0), c = z + 0.5 + (m == 3 ? -0.27 : m == 4 ? 0.27 : 0.0);
        SWorld.spawnParticle(w, "smoke", a, b, c, 0.0, 0.0, 0.0);
        SWorld.spawnParticle(w, "flame", a, b, c, 0.0, 0.0, 0.0);
    }
    public BlockTorch(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
