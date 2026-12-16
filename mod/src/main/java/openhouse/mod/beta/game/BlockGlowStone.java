package openhouse.mod.beta.game;

import java.util.Random;

public class BlockGlowStone extends Block {
    public BlockGlowStone(int id, int tex, Material m) { super(id, tex, m); }
    @Override public int quantityDropped(Random r) { return 2 + r.nextInt(3); }
    @Override public int idDropped(int meta, Random r) { return 348; }
    public BlockGlowStone(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
