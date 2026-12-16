package openhouse.mod.beta.game;

public class BlockSandStone extends Block {
    public BlockSandStone(int id) { super(id, 192, Material.rock); }
    @Override public int getBlockTextureFromSide(int side) { return side == 1 ? blockIndexInTexture - 16 : side == 0 ? blockIndexInTexture + 16 : blockIndexInTexture; }
    public BlockSandStone(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); blockIndexInTexture = 192; }
}
