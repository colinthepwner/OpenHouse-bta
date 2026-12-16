package openhouse.mod.beta.game;

import java.util.Random;

public class BlockGravel extends BlockSand {
    public BlockGravel(int id, int tex) { super(id, tex); }
    @Override public int idDropped(int meta, Random r) { return r.nextInt(10) == 0 ? 318 : blockID; }
    public BlockGravel(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
