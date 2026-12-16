package openhouse.mod.beta.game;

import java.util.Random;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import openhouse.mod.beta.SWorld;

public class BlockStep extends Block {
    public static final String[] field_2323 = { "stone", "sand", "wood", "cobble" };
    public boolean blockType;
    public BlockStep(int id, boolean dbl) {
        super(id, 6, Material.rock);
        blockType = dbl;
        if (!dbl) setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.5F, 1.0F);
        setLightOpacity(255);
    }
    @Override public int getBlockTextureFromSideAndMetadata(int side, int meta) {
        switch (meta) {
            case 0: return side <= 1 ? 6 : 5;
            case 1: return side == 0 ? 208 : side == 1 ? 176 : 192;
            case 2: return 4;
            default: return meta == 3 ? 16 : 6;
        }
    }
    @Override public int getBlockTextureFromSide(int side) { return getBlockTextureFromSideAndMetadata(side, 0); }
    @Override public boolean isOpaqueCube() { return blockType; }
    @Override public boolean renderAsNormalBlock() { return blockType; }
    @Override public void onBlockAdded(World w, int x, int y, int z) {
        if (this != Block.stairSingle) super.onBlockAdded(w, x, y, z);
        int m = SWorld.getBlockMetadata(w, x, y, z);
        if (SWorld.getBlockId(w, x, y - 1, z) != Block.stairSingle.blockID || blockID != Block.stairSingle.blockID || SWorld.getBlockMetadata(w, x, y - 1, z) != m) return;
        SWorld.setBlockWithNotify(w, x, y, z, 0);
        SWorld.setBlockAndMetadataWithNotify(w, x, y - 1, z, Block.stairDouble.blockID, m);
    }
    @Override public int idDropped(int meta, Random r) { return Block.stairSingle.blockID; }
    @Override public int quantityDropped(Random r) { return blockType ? 2 : 1; }
    @Override public int damageDropped(int meta) { return meta; }
    @Override public boolean shouldSideBeRendered(WorldSource w, int x, int y, int z, int side) {
        if (side == 1) return true;
        if (!super.shouldSideBeRendered(w, x, y, z, side)) return false;
        return side == 0 || SWorld.getBlockId(w, x, y, z) != blockID;
    }
    public BlockStep(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); blockType = id == 43; }
}
