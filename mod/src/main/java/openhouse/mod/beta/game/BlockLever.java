package openhouse.mod.beta.game;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import openhouse.mod.beta.SWorld;
import openhouse.mod.beta.forge.ForgeHooks;

public class BlockLever extends Block {
    public BlockLever(int id, int tex) { super(id, tex, Material.circuits); }
    @Override public AABB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) { return null; }
    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }
    @Override public int getRenderType() { return 12; }
    @Override public boolean canProvidePower() { return true; }
    @Override public boolean canPlaceBlockOnSide(World w, int x, int y, int z, int side) { return side == 1 && Hung.on(w, x, y, z, 5) || side > 1 && Hung.on(w, x, y, z, 6 - side); }
    @Override public boolean canPlaceBlockAt(World w, int x, int y, int z) { return view ? super.canPlaceBlockAt(w, x, y, z) : Hung.any(w, x, y, z) || Hung.on(w, x, y, z, 5); }
    @Override public void onBlockPlaced(World w, int x, int y, int z, int side) {
        if (!canPlaceBlockOnSide(w, x, y, z, side)) { Hung.fall(this, w, x, y, z); return; }
        SWorld.setBlockMetadataWithNotify(w, x, y, z, (side == 1 ? 5 + w.rand.nextInt(2) : 6 - side) + (SWorld.getBlockMetadata(w, x, y, z) & 8));
    }
    @Override public void onNeighborBlockChange(World w, int x, int y, int z, int id) {
        if (view) super.onNeighborBlockChange(w, x, y, z, id);
        else if (!Hung.on(w, x, y, z, SWorld.getBlockMetadata(w, x, y, z) & 7)) Hung.fall(this, w, x, y, z);
    }
    @Override public void setBlockBoundsBasedOnState(WorldSource w, int x, int y, int z) {
        switch (SWorld.getBlockMetadata(w, x, y, z) & 7) {
            case 1: setBlockBounds(0.0F, 0.2F, 0.3125F, 0.375F, 0.8F, 0.6875F); break;
            case 2: setBlockBounds(0.625F, 0.2F, 0.3125F, 1.0F, 0.8F, 0.6875F); break;
            case 3: setBlockBounds(0.3125F, 0.2F, 0.0F, 0.6875F, 0.8F, 0.375F); break;
            case 4: setBlockBounds(0.3125F, 0.2F, 0.625F, 0.6875F, 0.8F, 1.0F); break;
            default: setBlockBounds(0.25F, 0.0F, 0.25F, 0.75F, 0.6F, 0.75F);
        }
    }
    @Override public void onBlockClicked(World w, int x, int y, int z, Player p) { if (view) super.onBlockClicked(w, x, y, z, p); else blockActivated(w, x, y, z, p); }
    @Override public boolean blockActivated(World w, int x, int y, int z, Player p) {
        if (view) return super.blockActivated(w, x, y, z, p);
        if (w.isClientSide) return true;
        int m = SWorld.getBlockMetadata(w, x, y, z) ^ 8;
        SWorld.setBlockMetadataWithNotify(w, x, y, z, m);
        Hung.told(this, w, x, y, z, m, (m & 8) != 0 ? 0.6F : 0.5F);
        return true;
    }
    @Override public void onBlockRemoval(World w, int x, int y, int z) { if (!view && (ForgeHooks.last_meta & 8) != 0) Hung.told(this, w, x, y, z, ForgeHooks.last_meta, 0); }
    @Override public boolean isPoweringTo(WorldSource w, int x, int y, int z, int side) { return view ? super.isPoweringTo(w, x, y, z, side) : (SWorld.getBlockMetadata(w, x, y, z) & 8) != 0; }
    @Override public boolean isIndirectlyPoweringTo(World w, int x, int y, int z, int side) { return view ? super.isIndirectlyPoweringTo(w, x, y, z, side) : Hung.through(SWorld.getBlockMetadata(w, x, y, z), side); }
    public BlockLever(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
