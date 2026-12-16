package openhouse.mod.beta.game;

import java.util.Random;

public class BlockGlass extends BlockBreakable {
    public BlockGlass(int id, int tex, Material m, boolean all_sides) { super(id, tex, m, all_sides); }
    @Override public int quantityDropped(Random r) { return 0; }
    @Override public int getRenderBlockPass() { return 0; }
    public BlockGlass(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
