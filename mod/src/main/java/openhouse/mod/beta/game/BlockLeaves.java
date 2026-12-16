package openhouse.mod.beta.game;

import java.util.Random;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import openhouse.mod.beta.SItemStack;
import openhouse.mod.beta.SWorld;

public class BlockLeaves extends BlockLeavesBase {
    public int[] adjacentTreeBlocks;
    public int baseIndexInPNG;
    public BlockLeaves(int id, int tex) { super(id, tex, Material.leaves, false); baseIndexInPNG = tex; setTickOnLoad(true); }
    @Override public int getRenderColor(int meta) { return (meta & 1) == 1 ? ColorizerFoliage.getFoliageColorPine() : (meta & 2) == 2 ? ColorizerFoliage.getFoliageColorBirch() : ColorizerFoliage.method_1083(); }
    @Override public int colorMultiplier(WorldSource w, int x, int y, int z) {
        int m = SWorld.getBlockMetadata(w, x, y, z);
        return (m & 3) != 0 ? getRenderColor(m) : ColorizerFoliage.at(w, x, y, z);
    }
    @Override public void onBlockRemoval(World w, int x, int y, int z) {
        if (!SWorld.checkChunksExist(w, x - 2, y - 2, z - 2, x + 2, y + 2, z + 2)) return;
        for (int a = x - 1; a <= x + 1; a++) for (int b = y - 1; b <= y + 1; b++) for (int c = z - 1; c <= z + 1; c++)
            if (SWorld.getBlockId(w, a, b, c) == blockID) SWorld.setBlockMetadata(w, a, b, c, SWorld.getBlockMetadata(w, a, b, c) | 8);
    }
    @Override public void updateTick(World w, int x, int y, int z, Random r) {
        if (w.isClientSide || view) return;
        int m = SWorld.getBlockMetadata(w, x, y, z);
        if ((m & 8) == 0 || !SWorld.checkChunksExist(w, x - 5, y - 5, z - 5, x + 5, y + 5, z + 5)) return;
        if (log_near(w, x, y, z)) SWorld.setBlockMetadata(w, x, y, z, m & ~8);
        else removeLeaves(w, x, y, z);
    }
    public void removeLeaves(World w, int x, int y, int z) { dropBlockAsItem(w, x, y, z, SWorld.getBlockMetadata(w, x, y, z)); SWorld.setBlockWithNotify(w, x, y, z, 0); }

    private boolean log_near(World w, int x, int y, int z) {
        boolean[] seen = new boolean[729];
        java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<>();
        q.add(new int[]{0, 0, 0, 0});
        seen[364] = true;
        while (!q.isEmpty()) {
            int[] c = q.poll();
            for (int d = 0; d < 6; d++) {
                int a = c[0] + (d == 0 ? 1 : d == 1 ? -1 : 0), b = c[1] + (d == 2 ? 1 : d == 3 ? -1 : 0), e = c[2] + (d == 4 ? 1 : d == 5 ? -1 : 0);
                if (Math.abs(a) > 4 || Math.abs(b) > 4 || Math.abs(e) > 4 || seen[(a + 4) * 81 + (b + 4) * 9 + e + 4]) continue;
                seen[(a + 4) * 81 + (b + 4) * 9 + e + 4] = true;
                int id = SWorld.getBlockId(w, x + a, y + b, z + e);
                if (id == Block.wood.blockID) return true;
                if ((id == Block.leaves.blockID || id == blockID) && c[3] < 3) q.add(new int[]{a, b, e, c[3] + 1});
            }
        }
        return false;
    }
    @Override public int quantityDropped(Random r) { return r.nextInt(20) == 0 ? 1 : 0; }
    @Override public int idDropped(int meta, Random r) { return Block.sapling.blockID; }
    @Override public int damageDropped(int meta) { return meta & 3; }
    @Override public void harvestBlock(World w, Player p, int x, int y, int z, int meta) {
        net.minecraft.core.item.ItemStack s = p.inventory.getCurrentItem();
        if (!w.isClientSide && s != null && SItemStack.get_itemID(s) == 359) dropBlockAsItem_do(w, x, y, z, SItemStack.make(Block.leaves.blockID, 1, meta & 3));
        else super.harvestBlock(w, p, x, y, z, meta);
    }
    @Override public boolean isOpaqueCube() { return !graphicsLevel; }
    @Override public int getBlockTextureFromSideAndMetadata(int side, int meta) { return (meta & 3) == 1 ? blockIndexInTexture + 80 : blockIndexInTexture; }
    public void setGraphicsLevel(boolean fancy) { graphicsLevel = fancy; blockIndexInTexture = baseIndexInPNG + (fancy ? 0 : 1); }
    public BlockLeaves(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); baseIndexInPNG = tex; }
}
