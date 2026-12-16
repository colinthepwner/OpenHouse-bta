package openhouse.mod.beta.game;

import java.util.Random;

public class BlockRedstoneRepeater extends Block {
    public BlockRedstoneRepeater(int id, boolean lit) { super(id, 6, Material.circuits); isRepeaterPowered = lit; setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.125F, 1.0F); }
    public boolean isRepeaterPowered;
    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }
    @Override public int getRenderType() { return 15; }
    @Override public int idDropped(int meta, Random r) { return 356; }
    public BlockRedstoneRepeater(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); isRepeaterPowered = id == 94; }
}
