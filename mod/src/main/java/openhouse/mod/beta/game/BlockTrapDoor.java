package openhouse.mod.beta.game;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.util.phys.Vec3;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import openhouse.mod.beta.SWorld;

public class BlockTrapDoor extends Block {
    public BlockTrapDoor(int id, Material m) { super(id, m); blockIndexInTexture = m == Material.iron ? 85 : 84; setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F); }
    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }
    public static boolean isTrapdoorOpen(int meta) { return (meta & 4) != 0; }
    @Override public int getRenderType() { return view ? super.getRenderType() : 0; }
    @Override public AABB getSelectedBoundingBoxFromPool(World w, int x, int y, int z) { setBlockBoundsBasedOnState(w, x, y, z); return super.getSelectedBoundingBoxFromPool(w, x, y, z); }
    @Override public AABB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) { setBlockBoundsBasedOnState(w, x, y, z); return super.getCollisionBoundingBoxFromPool(w, x, y, z); }
    @Override public MovingObjectPosition collisionRayTrace(World w, int x, int y, int z, Vec3 a, Vec3 b) { setBlockBoundsBasedOnState(w, x, y, z); return super.collisionRayTrace(w, x, y, z, a, b); }
    @Override public void setBlockBoundsBasedOnState(WorldSource w, int x, int y, int z) { setBlockBoundsForBlockRender(SWorld.getBlockMetadata(w, x, y, z)); }
    @Override public void setBlockBoundsForItemRender() { setBlockBounds(0.0F, 0.40625F, 0.0F, 1.0F, 0.59375F, 1.0F); }
    public void setBlockBoundsForBlockRender(int m) {
        float t = 0.1875F;
        if (!isTrapdoorOpen(m)) { setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, t, 1.0F); return; }
        switch (m & 3) {
            case 0: setBlockBounds(0.0F, 0.0F, 1.0F - t, 1.0F, 1.0F, 1.0F); break;
            case 1: setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, t); break;
            case 2: setBlockBounds(1.0F - t, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F); break;
            default: setBlockBounds(0.0F, 0.0F, 0.0F, t, 1.0F, 1.0F);
        }
    }
    @Override public void onBlockClicked(World w, int x, int y, int z, Player p) { if (view) super.onBlockClicked(w, x, y, z, p); else blockActivated(w, x, y, z, p); }
    @Override public boolean blockActivated(World w, int x, int y, int z, Player p) {
        if (view) return super.blockActivated(w, x, y, z, p);
        if (blockMaterial != Material.iron) flip(w, x, y, z, p);
        return true;
    }
    private void flip(World w, int x, int y, int z, Player p) {
        SWorld.setBlockMetadataWithNotify(w, x, y, z, SWorld.getBlockMetadata(w, x, y, z) ^ 4);
        w.playBlockEvent(p, 1003, x, y, z, 0);
    }
    public void onPoweredBlockChange(World w, int x, int y, int z, boolean on) { if (isTrapdoorOpen(SWorld.getBlockMetadata(w, x, y, z)) != on) flip(w, x, y, z, null); }
    @Override public void onNeighborBlockChange(World w, int x, int y, int z, int id) {
        if (view) { super.onNeighborBlockChange(w, x, y, z, id); return; }
        if (w.isClientSide) return;
        int m = SWorld.getBlockMetadata(w, x, y, z), d = m & 3;
        if (!disableValidation && !SWorld.isBlockNormalCube(w, d == 2 ? x + 1 : d == 3 ? x - 1 : x, y, d == 0 ? z + 1 : d == 1 ? z - 1 : z)) {
            SWorld.setBlockWithNotify(w, x, y, z, 0);
            dropBlockAsItem(w, x, y, z, m);
            return;
        }
        if (id > 0 && id < 256 && Block.blocksList[id] != null && Block.blocksList[id].canProvidePower()) onPoweredBlockChange(w, x, y, z, SWorld.isBlockIndirectlyGettingPowered(w, x, y, z));
    }
    @Override public void onBlockPlaced(World w, int x, int y, int z, int side) { SWorld.setBlockMetadataWithNotify(w, x, y, z, side < 2 ? 0 : side - 2); }
    @Override public boolean canPlaceBlockOnSide(World w, int x, int y, int z, int side) {
        if (disableValidation) return true;
        return side > 1 && SWorld.isBlockNormalCube(w, side == 4 ? x + 1 : side == 5 ? x - 1 : x, y, side == 2 ? z + 1 : side == 3 ? z - 1 : z);
    }

    public static boolean disableValidation;
    public BlockTrapDoor(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
