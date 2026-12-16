package openhouse.mod.beta.game;

import java.util.Random;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import openhouse.mod.beta.SWorld;

public class BlockDispenser extends BlockContainer {
    public Random random = new Random();
    public BlockDispenser(int id) { super(id, Material.rock); blockIndexInTexture = 45; }
    @Override public net.minecraft.core.block.entity.TileEntity getBlockEntity() { return new net.minecraft.core.block.entity.TileEntityDispenser(); }
    @Override public int tickRate() { return 4; }
    @Override public int getBlockTextureFromSide(int side) { return side <= 1 ? blockIndexInTexture + 17 : side == 3 ? blockIndexInTexture + 1 : blockIndexInTexture; }
    @Override public int getBlockTexture(WorldSource w, int x, int y, int z, int side) { return side <= 1 ? blockIndexInTexture + 17 : side != SWorld.getBlockMetadata(w, x, y, z) ? blockIndexInTexture : blockIndexInTexture + 1; }
    @Override public void onBlockPlacedBy(World w, int x, int y, int z, Mob m) {
        int d = net.minecraft.core.util.helper.MathHelper.floor(m.yRot * 4.0F / 360.0F + 0.5) & 3;
        SWorld.setBlockMetadataWithNotify(w, x, y, z, d == 0 ? 2 : d == 1 ? 5 : d == 2 ? 3 : 4);
    }
    @Override public int idDropped(int meta, Random r) { return Block.dispenser.blockID; }
    @Override public void onBlockAdded(World w, int x, int y, int z) {
        super.onBlockAdded(w, x, y, z);
        if (view || w.isClientSide) return;
        boolean n = wall(w, x, y, z - 1), s = wall(w, x, y, z + 1), we = wall(w, x - 1, y, z), e = wall(w, x + 1, y, z);
        SWorld.setBlockMetadataWithNotify(w, x, y, z, e && !we ? 4 : we && !e ? 5 : s && !n ? 2 : 3);
    }
    private static boolean wall(World w, int x, int y, int z) { int id = SWorld.getBlockId(w, x, y, z); return id > 0 && id < 256 && opaqueCubeLookup[id]; }
    @Override public boolean blockActivated(World w, int x, int y, int z, Player p) {
        if (view) return super.blockActivated(w, x, y, z, p);
        net.minecraft.core.block.entity.TileEntity t = w.isClientSide ? null : w.getTileEntity(x, y, z);
        if (t instanceof net.minecraft.core.block.entity.TileEntityDispenser) p.displayDispenserScreen((net.minecraft.core.block.entity.TileEntityDispenser) t);
        return true;
    }
    private static boolean on(World w, int x, int y, int z) { return SWorld.isBlockIndirectlyGettingPowered(w, x, y, z) || SWorld.isBlockIndirectlyGettingPowered(w, x, y + 1, z); }
    @Override public void onNeighborBlockChange(World w, int x, int y, int z, int id) {
        if (view) super.onNeighborBlockChange(w, x, y, z, id);
        else if (id > 0 && id < 256 && Block.blocksList[id] != null && Block.blocksList[id].canProvidePower() && on(w, x, y, z)) SWorld.scheduleBlockUpdate(w, x, y, z, blockID, tickRate());
    }

    @Override public void updateTick(World w, int x, int y, int z, Random r) {
        if (view) super.updateTick(w, x, y, z, r);
        else if (on(w, x, y, z)) dispenseItem(w, x, y, z, r);
    }
    public void dispenseItem(World w, int x, int y, int z, Random r) { if (w.getTileEntity(x, y, z) instanceof net.minecraft.core.block.entity.TileEntityDispenser) Block.dispenser.updateTick(w, x, y, z, r); }
    public BlockDispenser(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
