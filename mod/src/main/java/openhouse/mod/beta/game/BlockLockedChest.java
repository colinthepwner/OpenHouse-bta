package openhouse.mod.beta.game;

public class BlockLockedChest extends Block {
    public BlockLockedChest(int id) { super(id, Material.wood); blockIndexInTexture = 26; }
    public BlockLockedChest(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
