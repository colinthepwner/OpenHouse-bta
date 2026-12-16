package openhouse.mod.beta.game;

import java.util.Random;

public class BlockClay extends Block {
    public BlockClay(int id, int tex) { super(id, tex, Material.clay); }
    @Override public int idDropped(int meta, Random r) { return 337; }
    @Override public int quantityDropped(Random r) { return 4; }
    public BlockClay(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
