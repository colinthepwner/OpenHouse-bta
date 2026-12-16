package openhouse.mod.beta.game;

import java.util.Random;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import openhouse.mod.beta.SWorld;

public class BlockFurnace extends BlockContainer {
    public BlockFurnace(int id, boolean lit) { super(id, Material.rock); isActive = lit; blockIndexInTexture = 45; }
    @Override public net.minecraft.core.block.entity.TileEntity getBlockEntity() { return new net.minecraft.core.block.entity.TileEntityFurnace(); }
    public boolean isActive;
    public Random furnaceRand = new Random();
    public static boolean keepFurnaceInventory;
    public static void updateFurnaceBlockState(boolean lit, World w, int x, int y, int z) {
        net.minecraft.core.block.entity.TileEntity t = w.getTileEntity(x, y, z);
        if (t instanceof net.minecraft.core.block.entity.TileEntityFurnace) net.minecraft.core.block.BlockLogicFurnace.updateFurnaceBlockState(w, pos(x, y, z), lit);
    }
    @Override public int getBlockTextureFromSide(int side) { return side <= 1 ? blockIndexInTexture + 17 : side == 3 ? blockIndexInTexture - 1 : blockIndexInTexture; }
    @Override public int getBlockTexture(WorldSource w, int x, int y, int z, int side) { return side <= 1 ? blockIndexInTexture + 17 : side != SWorld.getBlockMetadata(w, x, y, z) ? blockIndexInTexture : isActive ? blockIndexInTexture + 16 : blockIndexInTexture - 1; }
    @Override public int idDropped(int meta, Random r) { return Block.stoneOvenIdle.blockID; }
    @Override public boolean blockActivated(World w, int x, int y, int z, Player p) {
        if (view) return super.blockActivated(w, x, y, z, p);
        net.minecraft.core.block.entity.TileEntity t = w.isClientSide ? null : w.getTileEntity(x, y, z);
        if (t instanceof net.minecraft.core.block.entity.TileEntityFurnace) p.displayFurnaceScreen((net.minecraft.core.block.entity.TileEntityFurnace) t);
        return true;
    }
    @Override public void onBlockPlacedBy(World w, int x, int y, int z, net.minecraft.core.entity.Mob m) {
        int d = net.minecraft.core.util.helper.MathHelper.floor(m.yRot * 4.0F / 360.0F + 0.5) & 3;
        SWorld.setBlockMetadataWithNotify(w, x, y, z, d == 0 ? 2 : d == 1 ? 5 : d == 2 ? 3 : 4);
    }
    @Override public void randomDisplayTick(World w, int x, int y, int z, Random r) {
        if (view) { super.randomDisplayTick(w, x, y, z, r); return; }
        int m = SWorld.getBlockMetadata(w, x, y, z);
        if (!isActive || m < 2 || m > 5) return;
        double a = x + 0.5, b = y + r.nextFloat() * 6.0F / 16.0F, c = z + 0.5, s = r.nextFloat() * 0.6F - 0.3F;
        if (m < 4) { a += s; c += m == 2 ? -0.52 : 0.52; } else { c += s; a += m == 4 ? -0.52 : 0.52; }
        SWorld.spawnParticle(w, "smoke", a, b, c, 0, 0, 0);
        SWorld.spawnParticle(w, "flame", a, b, c, 0, 0, 0);
    }
    public BlockFurnace(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); isActive = id == 62; }
}
