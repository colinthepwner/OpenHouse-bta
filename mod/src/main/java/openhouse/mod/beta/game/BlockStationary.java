package openhouse.mod.beta.game;

import java.util.Random;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;

public class BlockStationary extends BlockFluid {
    public BlockStationary(int id, Material m) { super(id, m); setTickOnLoad(m == Material.lava); }
    @Override public void onNeighborBlockChange(World w, int x, int y, int z, int id) {
        super.onNeighborBlockChange(w, x, y, z, id);
        if (view || SWorld.getBlockId(w, x, y, z) != blockID) return;
        boolean was = w.noNeighborUpdate;
        w.noNeighborUpdate = true;
        SWorld.setBlockAndMetadata(w, x, y, z, blockID - 1, SWorld.getBlockMetadata(w, x, y, z));
        SWorld.markBlocksDirty(w, x, y, z, x, y, z);
        SWorld.scheduleBlockUpdate(w, x, y, z, blockID - 1, tickRate());
        w.noNeighborUpdate = was;
    }
    @Override public void updateTick(World w, int x, int y, int z, Random r) {
        if (view || blockMaterial != Material.lava) return;
        for (int n = r.nextInt(3); n > 0; n--) {
            x += r.nextInt(3) - 1; y++; z += r.nextInt(3) - 1;
            if (SWorld.getBlockId(w, x, y, z) == 0) {
                boolean burn = burns(w, x, y - 1, z) || burns(w, x, y + 1, z);
                for (int i = 0; i < 4; i++) burn |= burns(w, x + DX[i], y, z + DZ[i]);
                if (burn) { SWorld.setBlockWithNotify(w, x, y, z, Block.fire.blockID); return; }
            } else if (SWorld.getBlockMaterial(w, x, y, z).getIsSolid()) return;
        }
    }
    private static boolean burns(World w, int x, int y, int z) { return SWorld.getBlockMaterial(w, x, y, z).getBurning(); }
    public BlockStationary(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
