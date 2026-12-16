package openhouse.mod.beta.game;

import java.util.Random;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.util.phys.Vec3;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import openhouse.mod.beta.SWorld;

public class BlockDoor extends Block {
    public BlockDoor(int id, Material m) { super(id, m); blockIndexInTexture = m == Material.iron ? 98 : 97; }
    @Override public int getBlockTextureFromSideAndMetadata(int side, int meta) {
        if (side <= 1) return blockIndexInTexture;
        int st = getState(meta);
        if ((st == 0 || st == 2) ^ side <= 3) return blockIndexInTexture;
        int flip = st / 2 + (side & 1 ^ st) + (meta & 4) / 4, t = blockIndexInTexture - (meta & 8) * 2;
        return (flip & 1) != 0 ? -t : t;
    }
    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }
    @Override public int getRenderType() { return 7; }
    @Override public AABB getSelectedBoundingBoxFromPool(World w, int x, int y, int z) { setBlockBoundsBasedOnState(w, x, y, z); return super.getSelectedBoundingBoxFromPool(w, x, y, z); }
    @Override public AABB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) { setBlockBoundsBasedOnState(w, x, y, z); return super.getCollisionBoundingBoxFromPool(w, x, y, z); }
    @Override public void setBlockBoundsBasedOnState(WorldSource w, int x, int y, int z) { setDoorRotation(getState(SWorld.getBlockMetadata(w, x, y, z))); }
    public void setDoorRotation(int st) {
        float t = 0.1875F;
        switch (st) {
            case 0: setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, t); break;
            case 1: setBlockBounds(1.0F - t, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F); break;
            case 2: setBlockBounds(0.0F, 0.0F, 1.0F - t, 1.0F, 1.0F, 1.0F); break;
            case 3: setBlockBounds(0.0F, 0.0F, 0.0F, t, 1.0F, 1.0F); break;
            default: setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 2.0F, 1.0F);
        }
    }
    @Override public void onBlockClicked(World w, int x, int y, int z, Player p) { blockActivated(w, x, y, z, p); }
    @Override public boolean blockActivated(World w, int x, int y, int z, Player p) {
        if (blockMaterial != Material.iron) flip(w, x, y, z, p);
        return true;
    }
    private void flip(World w, int x, int y, int z, Player p) {
        int m = SWorld.getBlockMetadata(w, x, y, z);
        if ((m & 8) != 0) {
            if (SWorld.getBlockId(w, x, y - 1, z) == blockID) flip(w, x, y - 1, z, p);
            return;
        }
        if (SWorld.getBlockId(w, x, y + 1, z) == blockID) SWorld.setBlockMetadataWithNotify(w, x, y + 1, z, (m ^ 4) + 8);
        SWorld.setBlockMetadataWithNotify(w, x, y, z, m ^ 4);
        SWorld.markBlocksDirty(w, x, y - 1, z, x, y, z);
        w.playBlockEvent(p, 1003, x, y, z, 0);
    }
    public void onPoweredBlockChange(World w, int x, int y, int z, boolean on) {
        int m = SWorld.getBlockMetadata(w, x, y, z);
        if ((m & 8) != 0) { if (SWorld.getBlockId(w, x, y - 1, z) == blockID) onPoweredBlockChange(w, x, y - 1, z, on); }
        else if ((m & 4) > 0 != on) flip(w, x, y, z, null);
    }
    @Override public void onNeighborBlockChange(World w, int x, int y, int z, int id) {
        int m = SWorld.getBlockMetadata(w, x, y, z);
        boolean power = id > 0 && id < 256 && Block.blocksList[id] != null && Block.blocksList[id].canProvidePower();
        if ((m & 8) != 0) {
            if (SWorld.getBlockId(w, x, y - 1, z) != blockID) SWorld.setBlockWithNotify(w, x, y, z, 0);
            else if (power) onNeighborBlockChange(w, x, y - 1, z, id);
            return;
        }
        boolean gone = SWorld.getBlockId(w, x, y + 1, z) != blockID, hang = !SWorld.isBlockNormalCube(w, x, y - 1, z);
        if (gone || hang) {
            SWorld.setBlockWithNotify(w, x, y, z, 0);
            if (hang && !gone) SWorld.setBlockWithNotify(w, x, y + 1, z, 0);
            dropBlockAsItem(w, x, y, z, m);
        } else if (power) onPoweredBlockChange(w, x, y, z, SWorld.isBlockIndirectlyGettingPowered(w, x, y, z) || SWorld.isBlockIndirectlyGettingPowered(w, x, y + 1, z));
    }
    @Override public int idDropped(int meta, Random r) { return (meta & 8) != 0 ? 0 : blockMaterial == Material.iron ? 330 : 324; }
    @Override public MovingObjectPosition collisionRayTrace(World w, int x, int y, int z, Vec3 a, Vec3 b) { setBlockBoundsBasedOnState(w, x, y, z); return super.collisionRayTrace(w, x, y, z, a, b); }
    public int getState(int meta) { return (meta & 4) == 0 ? meta - 1 & 3 : meta & 3; }
    @Override public boolean canPlaceBlockAt(World w, int x, int y, int z) { return y < 255 && SWorld.isBlockNormalCube(w, x, y - 1, z) && super.canPlaceBlockAt(w, x, y, z) && super.canPlaceBlockAt(w, x, y + 1, z); }
    public static boolean isOpen(int meta) { return (meta & 4) != 0; }
    @Override public int getMobilityFlag() { return 1; }
    public BlockDoor(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
