package openhouse.mod.beta.game;

import java.util.Random;

public class BlockStone extends Block {
    public BlockStone(int id, int tex) { super(id, tex, Material.rock); }
    @Override public int idDropped(int meta, Random r) { return Block.cobblestone.blockID; }
    public BlockStone(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
