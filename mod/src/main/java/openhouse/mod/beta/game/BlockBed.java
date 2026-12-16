package openhouse.mod.beta.game;

import java.util.Random;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;

public class BlockBed extends Block {
    public BlockBed(int id) { super(id, 134, Material.cloth); setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.5625F, 1.0F); }
    public static final int[][] headBlockToFootBlockMap = { { 0, 1 }, { -1, 0 }, { 0, -1 }, { 1, 0 } };
    public static int getDirectionFromMetadata(int meta) { return meta & 3; }
    public static boolean isBlockFootOfBed(int meta) { return (meta & 8) != 0; }
    public static boolean isBedOccupied(int meta) { return (meta & 4) != 0; }
    public static void setBedOccupied(World w, int x, int y, int z, boolean on) {
        int m = SWorld.getBlockMetadata(w, x, y, z);
        SWorld.setBlockMetadataWithNotify(w, x, y, z, on ? m | 4 : m & ~4);
    }
    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }
    @Override public int getRenderType() { return 14; }
    @Override public int idDropped(int meta, Random r) { return (meta & 8) != 0 ? 0 : 355; }
    public BlockBed(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
