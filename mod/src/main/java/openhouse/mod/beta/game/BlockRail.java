package openhouse.mod.beta.game;

import java.util.Random;
import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import openhouse.mod.beta.SWorld;

public class BlockRail extends Block {
    public BlockRail(int id, int tex, boolean powered) { super(id, tex, Material.circuits); isPowered = powered; setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.125F, 1.0F); }
    public boolean isPowered;
    public static boolean isRailBlockAt(World w, int x, int y, int z) { return isRailBlock(SWorld.getBlockId(w, x, y, z)); }
    public static boolean isRailBlock(int id) { return id == Block.rail.blockID || id == Block.railPowered.blockID || id == Block.railDetector.blockID || id > 0 && id < 256 && Block.blocksList[id] instanceof BlockRail; }
    public boolean getIsPowered() { return isPowered; }
    @Override public void setBlockBoundsBasedOnState(WorldSource w, int x, int y, int z) { int m = SWorld.getBlockMetadata(w, x, y, z); setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, m >= 2 && m <= 5 ? 0.625F : 0.125F, 1.0F); }
    @Override public int getBlockTextureFromSideAndMetadata(int side, int meta) { return isPowered ? blockID == Block.railPowered.blockID && (meta & 8) == 0 ? blockIndexInTexture - 16 : blockIndexInTexture : meta >= 6 ? blockIndexInTexture - 16 : blockIndexInTexture; }
    @Override public boolean canPlaceBlockAt(World w, int x, int y, int z) { return SWorld.isBlockNormalCube(w, x, y - 1, z); }
    @Override public int getMobilityFlag() { return 0; }
    @Override public AABB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) { return null; }
    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }
    @Override public int getRenderType() { return 9; }
    @Override public int quantityDropped(Random r) { return 1; }
    public BlockRail(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); isPowered = id != 66; }
}
