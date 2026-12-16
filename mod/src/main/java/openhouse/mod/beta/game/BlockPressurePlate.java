package openhouse.mod.beta.game;

import java.util.List;
import java.util.Random;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import openhouse.mod.beta.SWorld;

public class BlockPressurePlate extends Block {
    public EnumMobType triggerMobType;
    public BlockPressurePlate(int id, int tex, EnumMobType who, Material m) { super(id, tex, m); triggerMobType = who; setTickOnLoad(true); setBlockBounds(0.0625F, 0.0F, 0.0625F, 0.9375F, 0.03125F, 0.9375F); }
    @Override public int tickRate() { return 20; }
    @Override public AABB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) { return null; }
    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }
    @Override public boolean canPlaceBlockAt(World w, int x, int y, int z) { return SWorld.isBlockNormalCube(w, x, y - 1, z); }
    @Override public void onNeighborBlockChange(World w, int x, int y, int z, int id) {
        if (view || SWorld.isBlockNormalCube(w, x, y - 1, z)) return;
        dropBlockAsItem(w, x, y, z, SWorld.getBlockMetadata(w, x, y, z));
        SWorld.setBlockWithNotify(w, x, y, z, 0);
    }
    @Override public void updateTick(World w, int x, int y, int z, Random r) { if (!w.isClientSide && SWorld.getBlockMetadata(w, x, y, z) != 0) setStateIfMobInteractsWithPlate(w, x, y, z); }
    @Override public void onEntityCollidedWithBlock(World w, int x, int y, int z, Entity e) { if (!w.isClientSide && SWorld.getBlockMetadata(w, x, y, z) != 1) setStateIfMobInteractsWithPlate(w, x, y, z); }
    public void setStateIfMobInteractsWithPlate(World w, int x, int y, int z) {
        boolean was = SWorld.getBlockMetadata(w, x, y, z) == 1;
        AABB box = AABB.getPermanentBB(x + 0.125, y, z + 0.125, x + 0.875, y + 0.25, z + 0.875);
        List<?> l = triggerMobType == EnumMobType.everything ? SWorld.getEntitiesWithinAABBExcludingEntity(w, null, box)
            : SWorld.getEntitiesWithinAABB(w, triggerMobType == EnumMobType.players ? net.minecraft.core.entity.player.Player.class : net.minecraft.core.entity.Mob.class, box);
        boolean on = !l.isEmpty();
        if (on != was) {
            SWorld.setBlockMetadataWithNotify(w, x, y, z, on ? 1 : 0);
            SWorld.notifyBlocksOfNeighborChange(w, x, y, z, blockID);
            SWorld.notifyBlocksOfNeighborChange(w, x, y - 1, z, blockID);
            SWorld.markBlocksDirty(w, x, y, z, x, y, z);
            SWorld.playSoundEffect(w, x + 0.5, y + 0.1, z + 0.5, "random.click", 0.3F, on ? 0.6F : 0.5F);
        }
        if (on) SWorld.scheduleBlockUpdate(w, x, y, z, blockID, tickRate());
    }

    @Override public void onBlockRemoval(World w, int x, int y, int z) {
        SWorld.notifyBlocksOfNeighborChange(w, x, y, z, blockID);
        SWorld.notifyBlocksOfNeighborChange(w, x, y - 1, z, blockID);
    }
    @Override public void setBlockBoundsBasedOnState(WorldSource w, int x, int y, int z) { setBlockBounds(0.0625F, 0.0F, 0.0625F, 0.9375F, SWorld.getBlockMetadata(w, x, y, z) == 1 ? 0.03125F : 0.0625F, 0.9375F); }
    @Override public boolean isPoweringTo(WorldSource w, int x, int y, int z, int side) { return view ? super.isPoweringTo(w, x, y, z, side) : SWorld.getBlockMetadata(w, x, y, z) > 0; }
    @Override public boolean isIndirectlyPoweringTo(World w, int x, int y, int z, int side) { return view ? super.isIndirectlyPoweringTo(w, x, y, z, side) : side == 1 && SWorld.getBlockMetadata(w, x, y, z) != 0; }
    @Override public boolean canProvidePower() { return true; }
    @Override public void setBlockBoundsForItemRender() { setBlockBounds(0.0F, 0.375F, 0.0F, 1.0F, 0.625F, 1.0F); }
    @Override public int getMobilityFlag() { return 1; }
    public BlockPressurePlate(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); triggerMobType = id == 70 ? EnumMobType.mobs : EnumMobType.everything; }
}
