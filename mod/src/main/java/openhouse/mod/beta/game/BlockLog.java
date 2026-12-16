package openhouse.mod.beta.game;

public class BlockLog extends Block {
    public BlockLog(int id) { super(id, 20, Material.wood); }
    @Override public int getBlockTextureFromSideAndMetadata(int side, int meta) { return side <= 1 ? 21 : meta == 1 ? 116 : meta == 2 ? 117 : 20; }
    @Override public int damageDropped(int meta) { return meta; }
    public BlockLog(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
