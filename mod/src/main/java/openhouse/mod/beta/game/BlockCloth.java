package openhouse.mod.beta.game;

public class BlockCloth extends Block {
    public BlockCloth(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
    @Override public int getBlockTextureFromSideAndMetadata(int side, int meta) { int d = ~meta & 15; return d == 15 ? blockIndexInTexture : 113 + (d >> 3) + (d & 7) * 16; }
    public static int method_1(int d) { return ~d & 15; }
    public static int method_2(int d) { return ~d & 15; }
}
