package openhouse.mod.beta.game;

import java.util.Random;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import openhouse.mod.beta.SWorld;

public class BlockDetectorRail extends BlockRail {
    public BlockDetectorRail(int id, int tex) { super(id, tex, true); setTickOnLoad(true); }
    @Override public int tickRate() { return 20; }
    @Override public boolean canProvidePower() { return true; }
    @Override public void onEntityCollidedWithBlock(World w, int x, int y, int z, Entity e) { int m = SWorld.getBlockMetadata(w, x, y, z); if (!w.isClientSide && !view && (m & 8) == 0) look(w, x, y, z, m); }
    @Override public void updateTick(World w, int x, int y, int z, Random r) { int m = SWorld.getBlockMetadata(w, x, y, z); if (!w.isClientSide && !view && (m & 8) != 0) look(w, x, y, z, m); }
    @Override public boolean isPoweringTo(WorldSource w, int x, int y, int z, int side) { return view ? super.isPoweringTo(w, x, y, z, side) : (SWorld.getBlockMetadata(w, x, y, z) & 8) != 0; }
    @Override public boolean isIndirectlyPoweringTo(World w, int x, int y, int z, int side) { return view ? super.isIndirectlyPoweringTo(w, x, y, z, side) : side == 1 && (SWorld.getBlockMetadata(w, x, y, z) & 8) != 0; }
    private void look(World w, int x, int y, int z, int m) {
        boolean was = (m & 8) != 0, on = !SWorld.getEntitiesWithinAABB(w, net.minecraft.core.entity.vehicle.EntityMinecart.class, net.minecraft.core.util.phys.AABB.getPermanentBB(x + 0.125, y, z + 0.125, x + 0.875, y + 0.25, z + 0.875)).isEmpty();
        if (on != was) {
            SWorld.setBlockMetadataWithNotify(w, x, y, z, on ? m | 8 : m & 7);
            SWorld.notifyBlocksOfNeighborChange(w, x, y, z, blockID);
            SWorld.notifyBlocksOfNeighborChange(w, x, y - 1, z, blockID);
            SWorld.markBlocksDirty(w, x, y, z, x, y, z);
        }
        if (on) SWorld.scheduleBlockUpdate(w, x, y, z, blockID, tickRate());
    }
    public BlockDetectorRail(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
