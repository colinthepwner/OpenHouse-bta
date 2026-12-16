package openhouse.mod.beta.game;

import java.util.List;
import java.util.Random;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import openhouse.mod.beta.SWorld;

public class BlockRedstoneTorch extends BlockTorch {
    public BlockRedstoneTorch(int id, int tex, boolean lit) { super(id, tex); torchActive = lit; }
    public boolean torchActive;
    @Override public int tickRate() { return 2; }
    @Override public boolean canProvidePower() { return true; }
    @Override public int idDropped(int meta, Random r) { return Block.torchRedstoneActive.blockID; }

    public static final List<long[]> flips = new java.util.ArrayList<>();
    private static synchronized boolean burnt(World w, int x, int y, int z, boolean flip) {
        long now = w.getWorldTime(), id = System.identityHashCode(w);
        flips.removeIf(f -> f[0] == id && now - f[4] > 100L);
        if (flip) flips.add(new long[] { id, x, y, z, now });
        return flips.stream().filter(f -> f[0] == id && f[1] == x && f[2] == y && f[3] == z).count() >= 8;
    }
    @Override public int getBlockTextureFromSideAndMetadata(int side, int meta) { return side == 1 && !view ? Block.redstoneWire.getBlockTextureFromSideAndMetadata(side, meta) : super.getBlockTextureFromSideAndMetadata(side, meta); }
    private void tell(World w, int x, int y, int z) {
        for (int[] d : new int[][] { { 0, -1, 0 }, { 0, 1, 0 }, { -1, 0, 0 }, { 1, 0, 0 }, { 0, 0, -1 }, { 0, 0, 1 } }) SWorld.notifyBlocksOfNeighborChange(w, x + d[0], y + d[1], z + d[2], blockID);
    }
    @Override public void onBlockAdded(World w, int x, int y, int z) {
        if (view) { super.onBlockAdded(w, x, y, z); return; }
        if (SWorld.getBlockMetadata(w, x, y, z) == 0) super.onBlockAdded(w, x, y, z);
        if (torchActive) tell(w, x, y, z);
    }
    @Override public void onBlockRemoval(World w, int x, int y, int z) { if (view) super.onBlockRemoval(w, x, y, z); else if (torchActive) tell(w, x, y, z); }
    @Override public boolean isPoweringTo(WorldSource w, int x, int y, int z, int side) {
        if (view) return super.isPoweringTo(w, x, y, z, side);
        int m = SWorld.getBlockMetadata(w, x, y, z);
        return torchActive && side != (m == 5 ? 1 : m > 0 && m < 5 ? 6 - m : -1);
    }
    @Override public boolean isIndirectlyPoweringTo(World w, int x, int y, int z, int side) { return side == 0 && isPoweringTo(w, x, y, z, side); }
    private boolean fed(World w, int x, int y, int z) {
        switch (SWorld.getBlockMetadata(w, x, y, z)) {
            case 1: return SWorld.isBlockIndirectlyProvidingPowerTo(w, x - 1, y, z, 4);
            case 2: return SWorld.isBlockIndirectlyProvidingPowerTo(w, x + 1, y, z, 5);
            case 3: return SWorld.isBlockIndirectlyProvidingPowerTo(w, x, y, z - 1, 2);
            case 4: return SWorld.isBlockIndirectlyProvidingPowerTo(w, x, y, z + 1, 3);
            case 5: return SWorld.isBlockIndirectlyProvidingPowerTo(w, x, y - 1, z, 0);
            default: return false;
        }
    }
    @Override public void updateTick(World w, int x, int y, int z, Random r) {
        if (view) { super.updateTick(w, x, y, z, r); return; }
        boolean fed = fed(w, x, y, z);
        int m = SWorld.getBlockMetadata(w, x, y, z);
        if (!torchActive) {
            if (!fed && !burnt(w, x, y, z, false)) SWorld.setBlockAndMetadataWithNotify(w, x, y, z, Block.torchRedstoneActive.blockID, m);
            return;
        }
        if (!fed) return;
        SWorld.setBlockAndMetadataWithNotify(w, x, y, z, Block.torchRedstoneIdle.blockID, m);
        if (!burnt(w, x, y, z, true)) return;
        SWorld.playSoundEffect(w, x + 0.5, y + 0.5, z + 0.5, "random.fizz", 0.5F, 2.6F + (w.rand.nextFloat() - w.rand.nextFloat()) * 0.8F);
        for (int i = 0; i < 5; i++) SWorld.spawnParticle(w, "smoke", x + r.nextDouble() * 0.6 + 0.2, y + r.nextDouble() * 0.6 + 0.2, z + r.nextDouble() * 0.6 + 0.2, 0, 0, 0);
    }
    @Override public void onNeighborBlockChange(World w, int x, int y, int z, int id) { super.onNeighborBlockChange(w, x, y, z, id); if (!view) SWorld.scheduleBlockUpdate(w, x, y, z, blockID, tickRate()); }
    @Override public void randomDisplayTick(World w, int x, int y, int z, Random r) {
        if (view) { super.randomDisplayTick(w, x, y, z, r); return; }
        if (!torchActive) return;
        int m = SWorld.getBlockMetadata(w, x, y, z);
        double a = x + 0.5 + (r.nextFloat() - 0.5) * 0.2, b = y + 0.7 + (r.nextFloat() - 0.5) * 0.2, c = z + 0.5 + (r.nextFloat() - 0.5) * 0.2;
        if (m > 0 && m < 5) { b += 0.22; a += m == 1 ? -0.27 : m == 2 ? 0.27 : 0; c += m == 3 ? -0.27 : m == 4 ? 0.27 : 0; }
        SWorld.spawnParticle(w, "reddust", a, b, c, 0, 0, 0);
    }
    public BlockRedstoneTorch(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); torchActive = id == 76; }
}
