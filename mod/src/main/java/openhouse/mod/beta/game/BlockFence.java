package openhouse.mod.beta.game;

import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;

public class BlockFence extends Block {
    public BlockFence(int id, int tex) { super(id, tex, Material.wood); }
    @Override public boolean canPlaceBlockAt(World w, int x, int y, int z) {
        if (SWorld.getBlockId(w, x, y - 1, z) == blockID) return true;
        return SWorld.getBlockMaterial(w, x, y - 1, z).isSolid() && super.canPlaceBlockAt(w, x, y, z);
    }
    @Override public AABB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) { return AABB.getPermanentBB(x, y, z, x + 1, y + 1.5F, z + 1); }
    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }
    @Override public int getRenderType() { return 11; }
    public BlockFence(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
