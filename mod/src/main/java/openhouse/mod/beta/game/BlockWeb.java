package openhouse.mod.beta.game;

import java.util.Random;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.world.World;

public class BlockWeb extends Block {
    public BlockWeb(int id, int tex) { super(id, tex, Material.field_971); }
    @Override public AABB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) { return null; }
    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }
    @Override public int getRenderType() { return 1; }
    @Override public int idDropped(int meta, Random r) { return 287; }
    @Override public void onEntityCollidedWithBlock(World w, int x, int y, int z, Entity e) { Block.web.lg().onEntityCollision(w, pos(x, y, z), e); }
    public BlockWeb(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
