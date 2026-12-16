package openhouse.mod.beta.game;

public class BlockNote extends BlockContainer {
    public BlockNote(int id) { super(id, 74, Material.wood); }
    @Override public net.minecraft.core.block.entity.TileEntity getBlockEntity() { return new net.minecraft.core.block.entity.TileEntityNoteblock(); }
    @Override public int getBlockTextureFromSide(int side) { return blockIndexInTexture; }
    public BlockNote(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
