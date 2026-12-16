package openhouse.mod.beta.game;

import java.util.Random;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;

public class BlockMushroom extends BlockFlower {
    public BlockMushroom(int id, int tex) { super(id, tex); setBlockBounds(0.3F, 0.0F, 0.3F, 0.7F, 0.4F, 0.7F); setTickOnLoad(true); }
    @Override public void updateTick(World w, int x, int y, int z, Random r) {
        if (r.nextInt(100) != 0) return;
        int a = x + r.nextInt(3) - 1, b = y + r.nextInt(2) - r.nextInt(2), c = z + r.nextInt(3) - 1;
        if (SWorld.isAirBlock(w, a, b, c) && canBlockStay(w, a, b, c)) SWorld.setBlockWithNotify(w, a, b, c, blockID);
    }
    @Override public boolean canThisPlantGrowOnThisBlockID(int id) { return opaqueCubeLookup[id]; }
    @Override public boolean canBlockStay(World w, int x, int y, int z) {
        return y >= 0 && y < 256 && w.getFullBlockLightValue(x, y, z) < 13 && canThisPlantGrowOnThisBlockID(SWorld.getBlockId(w, x, y - 1, z));
    }
    public BlockMushroom(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
