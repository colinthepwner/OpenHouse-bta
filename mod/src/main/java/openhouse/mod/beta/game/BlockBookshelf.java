package openhouse.mod.beta.game;

import java.util.Random;

public class BlockBookshelf extends Block {
    public BlockBookshelf(int id, int tex) { super(id, tex, Material.wood); }
    @Override public int getBlockTextureFromSide(int side) { return side <= 1 ? 4 : blockIndexInTexture; }
    @Override public int quantityDropped(Random r) { return 0; }
    public BlockBookshelf(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
