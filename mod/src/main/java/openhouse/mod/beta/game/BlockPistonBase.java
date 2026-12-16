package openhouse.mod.beta.game;

public class BlockPistonBase extends Block {
    public BlockPistonBase(int id, int tex, boolean sticky) { super(id, tex, Material.field_972); isSticky = sticky; }
    public boolean isSticky;
    public static int getOrientation(int meta) { return meta & 7; }
    public static boolean isPowered(int meta) { return (meta & 8) != 0; }
    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }
    @Override public int getRenderType() { return 16; }
    public BlockPistonBase(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); isSticky = id == 29; }
}
