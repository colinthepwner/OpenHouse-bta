package openhouse.mod.beta.game;

import java.util.Random;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SItemStack;
import openhouse.mod.beta.SWorld;

public class BlockCrops extends BlockFlower {
    public BlockCrops(int id, int tex) { super(id, tex); setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.25F, 1.0F); }
    @Override public boolean canThisPlantGrowOnThisBlockID(int id) { return id == Block.tilledField.blockID; }
    @Override public void updateTick(World w, int x, int y, int z, Random r) {
        super.updateTick(w, x, y, z, r);
        if (view || SWorld.getBlockId(w, x, y, z) != blockID || SWorld.getBlockLightValue(w, x, y + 1, z) < 9) return;
        int m = SWorld.getBlockMetadata(w, x, y, z);
        if (m < 7 && r.nextInt((int) (100.0F / getGrowthRate(w, x, y, z))) == 0) SWorld.setBlockMetadataWithNotify(w, x, y, z, m + 1);
    }
    public void fertilize(World w, int x, int y, int z) { SWorld.setBlockMetadataWithNotify(w, x, y, z, 7); }
    private boolean same(World w, int x, int y, int z) { return SWorld.getBlockId(w, x, y, z) == blockID; }

    public float getGrowthRate(World w, int x, int y, int z) {
        float f = 1.0F;
        boolean ns = same(w, x, y, z - 1) || same(w, x, y, z + 1), we = same(w, x - 1, y, z) || same(w, x + 1, y, z);
        boolean dia = same(w, x - 1, y, z - 1) || same(w, x + 1, y, z - 1) || same(w, x + 1, y, z + 1) || same(w, x - 1, y, z + 1);
        for (int a = x - 1; a <= x + 1; a++) for (int c = z - 1; c <= z + 1; c++) {
            if (SWorld.getBlockId(w, a, y - 1, c) != Block.tilledField.blockID) continue;
            float g = SWorld.getBlockMetadata(w, a, y - 1, c) > 0 ? 3.0F : 1.0F;
            f += a != x || c != z ? g / 4.0F : g;
        }
        return dia || we && ns ? f / 2.0F : f;
    }
    @Override public int getBlockTextureFromSideAndMetadata(int side, int meta) { return blockIndexInTexture + (meta < 0 ? 7 : meta); }
    @Override public int getRenderType() { return 6; }
    @Override public void dropBlockAsItemWithChance(World w, int x, int y, int z, int meta, float chance) {
        super.dropBlockAsItemWithChance(w, x, y, z, meta, chance);
        if (w.isClientSide || view) return;
        for (int i = 0; i < 3; i++) if (w.rand.nextInt(15) <= meta) dropBlockAsItem_do(w, x, y, z, SItemStack.make(295, 1, 0));
    }
    @Override public int idDropped(int meta, Random r) { return meta == 7 ? 296 : -1; }
    @Override public int quantityDropped(Random r) { return 1; }
    public BlockCrops(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
