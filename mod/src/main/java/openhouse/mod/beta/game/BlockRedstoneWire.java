package openhouse.mod.beta.game;

import java.util.Random;
import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import openhouse.mod.beta.SWorld;

public class BlockRedstoneWire extends Block {
    public BlockRedstoneWire(int id, int tex) { super(id, tex, Material.circuits); setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.0625F, 1.0F); }

    public static boolean isPowerProviderOrWire(WorldSource w, int x, int y, int z, int side) {
        int id = SWorld.getBlockId(w, x, y, z);
        if (id == Block.redstoneWire.blockID) return true;
        if (id == 0) return false;
        if (id == Block.redstoneRepeaterIdle.blockID || id == Block.redstoneRepeaterActive.blockID) return side == ((SWorld.getBlockMetadata(w, x, y, z) & 3) + 2 & 3) || side == (SWorld.getBlockMetadata(w, x, y, z) & 3);
        return Block.blocksList[id].canProvidePower();
    }
    @Override public AABB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) { return null; }
    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }
    @Override public int getRenderType() { return 5; }
    @Override public int idDropped(int meta, Random r) { return 331; }
    public BlockRedstoneWire(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
