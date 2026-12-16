package openhouse.mod.beta.game;

import java.util.Random;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import openhouse.mod.beta.SWorld;
import openhouse.mod.beta.forge.ForgeHooks;

public class BlockButton extends Block {
    public BlockButton(int id, int tex) { super(id, tex, Material.circuits); setTickOnLoad(true); }
    @Override public AABB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) { return null; }
    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }
    @Override public int tickRate() { return 20; }
    @Override public boolean canProvidePower() { return true; }
    @Override public boolean canPlaceBlockOnSide(World w, int x, int y, int z, int side) { return side > 1 && Hung.on(w, x, y, z, 6 - side); }
    @Override public boolean canPlaceBlockAt(World w, int x, int y, int z) { return view ? super.canPlaceBlockAt(w, x, y, z) : Hung.any(w, x, y, z); }
    @Override public void onBlockPlaced(World w, int x, int y, int z, int side) {
        int at = 6 - side;
        if (!canPlaceBlockOnSide(w, x, y, z, side)) { at = 1; while (at < 5 && !Hung.on(w, x, y, z, at)) at++; if (at == 5) at = 1; }
        SWorld.setBlockMetadataWithNotify(w, x, y, z, at + (SWorld.getBlockMetadata(w, x, y, z) & 8));
    }
    @Override public void onNeighborBlockChange(World w, int x, int y, int z, int id) {
        if (view) super.onNeighborBlockChange(w, x, y, z, id);
        else if (!Hung.on(w, x, y, z, SWorld.getBlockMetadata(w, x, y, z) & 7)) Hung.fall(this, w, x, y, z);
    }
    @Override public void setBlockBoundsBasedOnState(WorldSource w, int x, int y, int z) {
        int m = SWorld.getBlockMetadata(w, x, y, z);
        float d = (m & 8) != 0 ? 0.0625F : 0.125F;
        switch (m & 7) {
            case 1: setBlockBounds(0.0F, 0.375F, 0.3125F, d, 0.625F, 0.6875F); break;
            case 2: setBlockBounds(1.0F - d, 0.375F, 0.3125F, 1.0F, 0.625F, 0.6875F); break;
            case 3: setBlockBounds(0.3125F, 0.375F, 0.0F, 0.6875F, 0.625F, d); break;
            case 4: setBlockBounds(0.3125F, 0.375F, 1.0F - d, 0.6875F, 0.625F, 1.0F); break;
        }
    }
    @Override public void setBlockBoundsForItemRender() { setBlockBounds(0.3125F, 0.375F, 0.375F, 0.6875F, 0.625F, 0.625F); }
    @Override public void onBlockClicked(World w, int x, int y, int z, Player p) { if (view) super.onBlockClicked(w, x, y, z, p); else blockActivated(w, x, y, z, p); }
    @Override public boolean blockActivated(World w, int x, int y, int z, Player p) {
        if (view) return super.blockActivated(w, x, y, z, p);
        int m = SWorld.getBlockMetadata(w, x, y, z);
        if ((m & 8) != 0) return true;
        SWorld.setBlockMetadataWithNotify(w, x, y, z, m | 8);
        Hung.told(this, w, x, y, z, m, 0.6F);
        SWorld.scheduleBlockUpdate(w, x, y, z, blockID, tickRate());
        return true;
    }
    @Override public void updateTick(World w, int x, int y, int z, Random r) {
        if (view) { super.updateTick(w, x, y, z, r); return; }
        int m = SWorld.getBlockMetadata(w, x, y, z);
        if (w.isClientSide || (m & 8) == 0) return;
        SWorld.setBlockMetadataWithNotify(w, x, y, z, m & 7);
        Hung.told(this, w, x, y, z, m, 0.5F);
    }
    @Override public void onBlockRemoval(World w, int x, int y, int z) { if (!view && (ForgeHooks.last_meta & 8) != 0) Hung.told(this, w, x, y, z, ForgeHooks.last_meta, 0); }
    @Override public boolean isPoweringTo(WorldSource w, int x, int y, int z, int side) { return view ? super.isPoweringTo(w, x, y, z, side) : (SWorld.getBlockMetadata(w, x, y, z) & 8) != 0; }
    @Override public boolean isIndirectlyPoweringTo(World w, int x, int y, int z, int side) { return view ? super.isIndirectlyPoweringTo(w, x, y, z, side) : Hung.through(SWorld.getBlockMetadata(w, x, y, z), side); }
    public BlockButton(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
