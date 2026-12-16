package openhouse.mod.beta.game;

import java.util.Random;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;

public class BlockSapling extends BlockFlower {
    public BlockSapling(int id, int tex) { super(id, tex); setBlockBounds(0.1F, 0.0F, 0.1F, 0.9F, 0.8F, 0.9F); }
    @Override public void updateTick(World w, int x, int y, int z, Random r) {
        if (w.isClientSide) return;
        super.updateTick(w, x, y, z, r);
        if (view || SWorld.getBlockLightValue(w, x, y + 1, z) < 9 || r.nextInt(30) != 0) return;
        int m = SWorld.getBlockMetadata(w, x, y, z);
        if ((m & 8) == 0) SWorld.setBlockMetadataWithNotify(w, x, y, z, m | 8); else growTree(w, x, y, z, r);
    }
    @Override public int getBlockTextureFromSideAndMetadata(int side, int meta) { return (meta & 3) == 1 ? 63 : (meta & 3) == 2 ? 79 : super.getBlockTextureFromSideAndMetadata(side, meta & 3); }
    public void growTree(World w, int x, int y, int z, Random r) {

        if (view && SWorld.getBlockId(w, x, y, z) == blockID && grow_bta(w, x, y, z, r)) return;
        int kind = SWorld.getBlockMetadata(w, x, y, z) & 3;
        SWorld.setBlock(w, x, y, z, 0);
        WorldGenerator g = kind == 1 ? new WorldGenTaiga2() : kind == 2 ? new WorldGenForest() : r.nextInt(10) == 0 ? new WorldGenBigTree() : new WorldGenTrees();
        if (!g.generate(w, r, x, y, z)) SWorld.setBlockAndMetadata(w, x, y, z, blockID, kind);
    }
    private static boolean grow_bta(World w, int x, int y, int z, Random r) {
        net.minecraft.core.block.Block<?> b = w.getBlock(x, y, z);
        if (!(b.getLogic() instanceof net.minecraft.core.block.BlockLogicSaplingBase)) return false;
        ((net.minecraft.core.block.BlockLogicSaplingBase) b.getLogic()).growTree(w, pos(x, y, z), r);
        return true;
    }
    @Override public int damageDropped(int meta) { return meta & 3; }
    public BlockSapling(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
