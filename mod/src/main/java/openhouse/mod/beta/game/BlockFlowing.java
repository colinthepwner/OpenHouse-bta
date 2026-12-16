package openhouse.mod.beta.game;

import java.util.Random;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;

public class BlockFlowing extends BlockFluid {
    public int numAdjacentSources;
    public boolean[] isOptimalFlowDirection = new boolean[4];
    public int[] flowCost = new int[4];

    public static final int[] SX = { -1, 1, 0, 0 }, SZ = { 0, 0, -1, 1 };
    public BlockFlowing(int id, Material m) { super(id, m); }
    private void still(World w, int x, int y, int z) {
        SWorld.setBlockAndMetadata(w, x, y, z, blockID + 1, SWorld.getBlockMetadata(w, x, y, z));
        SWorld.markBlocksDirty(w, x, y, z, x, y, z);
        SWorld.markBlockNeedsUpdate(w, x, y, z);
    }
    @Override public void updateTick(World w, int x, int y, int z, Random r) {
        if (view) { super.updateTick(w, x, y, z, r); return; }
        int here = getFlowDecay(w, x, y, z), step = blockMaterial == Material.lava && !WorldProvider.of(w).isHellWorld ? 2 : 1;
        boolean settle = true;
        if (here > 0) {
            int low = -100;
            numAdjacentSources = 0;
            for (int i = 0; i < 4; i++) low = getSmallestFlowDecay(w, x + SX[i], y, z + SZ[i], low);
            int to = low + step;
            if (to >= 8 || low < 0) to = -1;
            int up = getFlowDecay(w, x, y + 1, z);
            if (up >= 0) to = up >= 8 ? up : up + 8;
            if (numAdjacentSources >= 2 && blockMaterial == Material.water
                && (SWorld.getBlockMaterial(w, x, y - 1, z).isSolid() || mine(w, x, y - 1, z) && SWorld.getBlockMetadata(w, x, y, z) == 0)) to = 0;
            if (blockMaterial == Material.lava && here < 8 && to < 8 && to > here && r.nextInt(4) != 0) { to = here; settle = false; }
            if (to != here) {
                here = to;
                if (to < 0) SWorld.setBlockWithNotify(w, x, y, z, 0);
                else {
                    SWorld.setBlockMetadataWithNotify(w, x, y, z, to);
                    SWorld.scheduleBlockUpdate(w, x, y, z, blockID, tickRate());
                    SWorld.notifyBlocksOfNeighborChange(w, x, y, z, blockID);
                }
            } else if (settle) still(w, x, y, z);
        } else still(w, x, y, z);
        if (liquidCanDisplaceBlock(w, x, y - 1, z)) SWorld.setBlockAndMetadataWithNotify(w, x, y - 1, z, blockID, here >= 8 ? here : here + 8);
        else if (here >= 0 && (here == 0 || blockBlocksFlow(w, x, y - 1, z))) {
            boolean[] go = getOptimalFlowDirections(w, x, y, z);
            int to = here >= 8 ? 1 : here + step;
            if (to >= 8) return;
            for (int i = 0; i < 4; i++) if (go[i]) flowIntoBlock(w, x + SX[i], y, z + SZ[i], to);
        }
    }
    public void flowIntoBlock(World w, int x, int y, int z, int meta) {
        if (!liquidCanDisplaceBlock(w, x, y, z)) return;
        int id = SWorld.getBlockId(w, x, y, z);
        if (id > 0) {
            if (blockMaterial == Material.lava) triggerLavaMixEffects(w, x, y, z);
            else Block.blocksList[id].dropBlockAsItem(w, x, y, z, SWorld.getBlockMetadata(w, x, y, z));
        }
        SWorld.setBlockAndMetadataWithNotify(w, x, y, z, blockID, meta);
    }
    private boolean open(World w, int x, int y, int z) { return !blockBlocksFlow(w, x, y, z) && (!mine(w, x, y, z) || SWorld.getBlockMetadata(w, x, y, z) != 0); }

    public int calculateFlowCost(World w, int x, int y, int z, int n, int from) {
        int best = 1000;
        for (int i = 0; i < 4; i++) {
            int a = x + SX[i], c = z + SZ[i];
            if (i == (from ^ 1) || !open(w, a, y, c)) continue;
            if (!blockBlocksFlow(w, a, y - 1, c)) return n;
            if (n < 4) best = Math.min(best, calculateFlowCost(w, a, y, c, n + 1, i));
        }
        return best;
    }
    public boolean[] getOptimalFlowDirections(World w, int x, int y, int z) {
        int best = 1000;
        for (int i = 0; i < 4; i++) {
            int a = x + SX[i], c = z + SZ[i];
            flowCost[i] = !open(w, a, y, c) ? 1000 : !blockBlocksFlow(w, a, y - 1, c) ? 0 : calculateFlowCost(w, a, y, c, 1, i);
            best = Math.min(best, flowCost[i]);
        }
        for (int i = 0; i < 4; i++) isOptimalFlowDirection[i] = flowCost[i] == best;
        return isOptimalFlowDirection;
    }
    public boolean blockBlocksFlow(World w, int x, int y, int z) {
        int id = SWorld.getBlockId(w, x, y, z);
        if (id == 0) return false;
        return id == Block.doorWood.blockID || id == Block.doorSteel.blockID || id == Block.signPost.blockID || id == Block.ladder.blockID || id == Block.reed.blockID || SWorld.getBlockMaterial(w, x, y, z).getIsSolid();
    }
    public int getSmallestFlowDecay(World w, int x, int y, int z, int low) {
        int d = getFlowDecay(w, x, y, z);
        if (d < 0) return low;
        if (d == 0) numAdjacentSources++;
        if (d >= 8) d = 0;
        return low >= 0 && d >= low ? low : d;
    }
    public boolean liquidCanDisplaceBlock(World w, int x, int y, int z) {
        Material m = SWorld.getBlockMaterial(w, x, y, z);
        return m != blockMaterial && m != Material.lava && !blockBlocksFlow(w, x, y, z);
    }
    @Override public void onBlockAdded(World w, int x, int y, int z) {
        super.onBlockAdded(w, x, y, z);
        if (!view && SWorld.getBlockId(w, x, y, z) == blockID) SWorld.scheduleBlockUpdate(w, x, y, z, blockID, tickRate());
    }
    public BlockFlowing(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
