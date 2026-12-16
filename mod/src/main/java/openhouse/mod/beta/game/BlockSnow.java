package openhouse.mod.beta.game;

import java.util.Random;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import openhouse.mod.beta.SItemStack;
import openhouse.mod.beta.SWorld;

public class BlockSnow extends Block {
    public BlockSnow(int id, int tex) { super(id, tex, Material.snow); setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.125F, 1.0F); setTickOnLoad(true); }
    @Override public AABB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) {
        return (SWorld.getBlockMetadata(w, x, y, z) & 7) < 3 ? null : AABB.getPermanentBB(x + minX, y + minY, z + minZ, x + maxX, y + 0.5F, z + maxZ);
    }
    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }
    @Override public void setBlockBoundsBasedOnState(WorldSource w, int x, int y, int z) { setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 2 * (1 + (SWorld.getBlockMetadata(w, x, y, z) & 7)) / 16.0F, 1.0F); }
    @Override public boolean canPlaceBlockAt(World w, int x, int y, int z) {
        int id = SWorld.getBlockId(w, x, y - 1, z);
        return id != 0 && Block.blocksList[id].isOpaqueCube() && SWorld.getBlockMaterial(w, x, y - 1, z).isSolid();
    }
    @Override public void onNeighborBlockChange(World w, int x, int y, int z, int id) {
        if (view || canPlaceBlockAt(w, x, y, z)) return;
        dropBlockAsItem(w, x, y, z, SWorld.getBlockMetadata(w, x, y, z));
        SWorld.setBlockWithNotify(w, x, y, z, 0);
    }
    @Override public void harvestBlock(World w, Player p, int x, int y, int z, int meta) { dropBlockAsItem_do(w, x, y, z, SItemStack.make(332, 1, 0)); }
    @Override public int idDropped(int meta, Random r) { return 332; }
    @Override public int quantityDropped(Random r) { return 0; }
    @Override public void updateTick(World w, int x, int y, int z, Random r) {
        if (view || w.getSavedLightValue(net.minecraft.core.enums.LightLayer.Block, x, y, z) <= 11) return;
        dropBlockAsItem(w, x, y, z, SWorld.getBlockMetadata(w, x, y, z));
        SWorld.setBlockWithNotify(w, x, y, z, 0);
    }
    @Override public boolean shouldSideBeRendered(WorldSource w, int x, int y, int z, int side) { return side == 1 || SWorld.getBlockMaterial(w, x, y, z) != blockMaterial && super.shouldSideBeRendered(w, x, y, z, side); }
    public BlockSnow(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
