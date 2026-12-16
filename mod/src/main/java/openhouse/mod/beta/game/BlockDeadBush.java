package openhouse.mod.beta.game;

import java.util.Random;

public class BlockDeadBush extends BlockFlower {
    public BlockDeadBush(int id, int tex) { super(id, tex); setBlockBounds(0.1F, 0.0F, 0.1F, 0.9F, 0.8F, 0.9F); }
    @Override public boolean canThisPlantGrowOnThisBlockID(int id) { return id == Block.sand.blockID; }
    @Override public int getBlockTextureFromSideAndMetadata(int side, int meta) { return blockIndexInTexture; }
    @Override public int idDropped(int meta, Random r) { return -1; }
    public BlockDeadBush(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
