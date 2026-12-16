package openhouse.mod.beta.game;

import java.util.Random;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import openhouse.mod.beta.SWorld;

public class BlockStairs extends Block {
    public Block modelBlock;
    public BlockStairs(int id, Block of) {
        super(id, of.blockIndexInTexture, of.blockMaterial);
        modelBlock = of;
        setHardness(of.blockHardness); setResistance(of.blockResistance / 3.0F); setStepSound(of.stepSound); setLightOpacity(255);
    }
    @Override public void setBlockBoundsBasedOnState(WorldSource w, int x, int y, int z) { setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F); }
    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }
    @Override public int getRenderType() { return 10; }

    @SuppressWarnings("rawtypes")
    @Override public void getCollidingBoundingBoxes(World w, int x, int y, int z, AABB box, java.util.ArrayList out) {
        int m = SWorld.getBlockMetadata(w, x, y, z);
        if (m <= 1) {
            setBlockBounds(0.0F, 0.0F, 0.0F, 0.5F, m == 0 ? 0.5F : 1.0F, 1.0F); super.getCollidingBoundingBoxes(w, x, y, z, box, out);
            setBlockBounds(0.5F, 0.0F, 0.0F, 1.0F, m == 0 ? 1.0F : 0.5F, 1.0F); super.getCollidingBoundingBoxes(w, x, y, z, box, out);
        } else if (m <= 3) {
            setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, m == 2 ? 0.5F : 1.0F, 0.5F); super.getCollidingBoundingBoxes(w, x, y, z, box, out);
            setBlockBounds(0.0F, 0.0F, 0.5F, 1.0F, m == 2 ? 1.0F : 0.5F, 1.0F); super.getCollidingBoundingBoxes(w, x, y, z, box, out);
        }
        setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
    }
    @Override public void randomDisplayTick(World w, int x, int y, int z, Random r) { modelBlock.randomDisplayTick(w, x, y, z, r); }
    @Override public void onBlockClicked(World w, int x, int y, int z, Player p) { modelBlock.onBlockClicked(w, x, y, z, p); }
    @Override public void onBlockDestroyedByPlayer(World w, int x, int y, int z, int meta) { modelBlock.onBlockDestroyedByPlayer(w, x, y, z, meta); }
    @Override public float getBlockBrightness(WorldSource w, int x, int y, int z) { return modelBlock.getBlockBrightness(w, x, y, z); }
    @Override public float getExplosionResistance(Entity e) { return modelBlock.getExplosionResistance(e); }
    @Override public int getRenderBlockPass() { return modelBlock.getRenderBlockPass(); }
    @Override public int idDropped(int meta, Random r) { return modelBlock.idDropped(meta, r); }
    @Override public int quantityDropped(Random r) { return modelBlock.quantityDropped(r); }
    @Override public int getBlockTextureFromSideAndMetadata(int side, int meta) { return modelBlock.getBlockTextureFromSideAndMetadata(side, meta); }
    @Override public int getBlockTextureFromSide(int side) { return modelBlock.getBlockTextureFromSide(side); }
    @Override public int getBlockTexture(WorldSource w, int x, int y, int z, int side) { return modelBlock.getBlockTexture(w, x, y, z, side); }
    @Override public int tickRate() { return modelBlock.tickRate(); }
    @Override public AABB getSelectedBoundingBoxFromPool(World w, int x, int y, int z) { return AABB.getPermanentBB(x, y, z, x + 1, y + 1, z + 1); }
    @Override public boolean canPlaceBlockAt(World w, int x, int y, int z) { return modelBlock.canPlaceBlockAt(w, x, y, z); }
    @Override public void dropBlockAsItemWithChance(World w, int x, int y, int z, int meta, float chance) { modelBlock.dropBlockAsItemWithChance(w, x, y, z, meta, chance); }
    @Override public void onEntityWalking(World w, int x, int y, int z, Entity e) { modelBlock.onEntityWalking(w, x, y, z, e); }
    @Override public boolean blockActivated(World w, int x, int y, int z, Player p) { return !modelBlock.view && modelBlock.blockActivated(w, x, y, z, p); }
    @Override public void onBlockPlacedBy(World w, int x, int y, int z, Mob m) {
        int d = net.minecraft.core.util.helper.MathHelper.floor(m.yRot * 4.0F / 360.0F + 0.5) & 3;
        SWorld.setBlockMetadataWithNotify(w, x, y, z, d == 0 ? 2 : d == 1 ? 1 : d == 2 ? 3 : 0);
    }
    public BlockStairs(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); modelBlock = id == 53 ? Block.planks : Block.cobblestone; }
}
