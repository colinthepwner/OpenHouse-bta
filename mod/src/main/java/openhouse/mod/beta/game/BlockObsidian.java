package openhouse.mod.beta.game;

import java.util.Random;

public class BlockObsidian extends BlockStone {
    public BlockObsidian(int id, int tex) { super(id, tex); }
    @Override public int quantityDropped(Random r) { return 1; }
    @Override public int idDropped(int meta, Random r) { return Block.obsidian.blockID; }
    public BlockObsidian(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
