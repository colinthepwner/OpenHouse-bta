package openhouse.mod.beta.game;

public abstract class BlockContainer extends Block {
    public BlockContainer(int id, Material m) { super(id, m); hook(); }
    public BlockContainer(int id, int tex, Material m) { super(id, tex, m); hook(); }
    public BlockContainer(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
    private void hook() {
        isBlockContainer[blockID] = true;
        block.withEntity(() -> {
            net.minecraft.core.block.entity.TileEntity t = getBlockEntity();
            return t != null ? t : new TileEntity();
        });
    }
    public abstract net.minecraft.core.block.entity.TileEntity getBlockEntity();
}
