package openhouse.mod.beta.game;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.world.World;

public class BlockSoulSand extends Block {
    public BlockSoulSand(int id, int tex) { super(id, tex, Material.sand); }
    @Override public AABB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) { return AABB.getPermanentBB(x, y, z, x + 1, y + 1 - 0.125F, z + 1); }
    @Override public void onEntityCollidedWithBlock(World w, int x, int y, int z, Entity e) { e.xd *= 0.4; e.zd *= 0.4; }
    public BlockSoulSand(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
