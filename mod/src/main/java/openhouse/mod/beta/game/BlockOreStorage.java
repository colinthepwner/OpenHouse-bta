package openhouse.mod.beta.game;

public class BlockOreStorage extends Block {
    public BlockOreStorage(int id, int tex) { super(id, Material.iron); blockIndexInTexture = tex; }
    @Override public int getBlockTextureFromSide(int side) { return blockIndexInTexture; }
    public BlockOreStorage(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
