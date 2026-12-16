package openhouse.mod.beta.game;

import java.util.Random;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.util.phys.Vec3;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import openhouse.mod.beta.SWorld;

public abstract class BlockFluid extends Block {
    public BlockFluid(int id, Material m) { super(id, (m == Material.lava ? 14 : 12) * 16 + 13, m); setTickOnLoad(true); }
    @Override public int colorMultiplier(WorldSource w, int x, int y, int z) { return 0xFFFFFF; }
    public static float getPercentAir(int meta) { return ((meta >= 8 ? 0 : meta) + 1) / 9.0F; }
    @Override public int getBlockTextureFromSide(int side) { return side <= 1 ? blockIndexInTexture : blockIndexInTexture + 1; }
    public int getFlowDecay(World w, int x, int y, int z) { return mine(w, x, y, z) ? SWorld.getBlockMetadata(w, x, y, z) : -1; }
    public int getEffectiveFlowDecay(WorldSource w, int x, int y, int z) {
        if (!mine(w, x, y, z)) return -1;
        int m = SWorld.getBlockMetadata(w, x, y, z);
        return m >= 8 ? 0 : m;
    }
    boolean mine(WorldSource w, int x, int y, int z) { return SWorld.getBlockMaterial(w, x, y, z) == blockMaterial; }
    @Override public boolean renderAsNormalBlock() { return false; }
    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean canCollideCheck(int meta, boolean liquids) { return liquids && meta == 0; }
    @Override public boolean getIsBlockSolid(WorldSource w, int x, int y, int z, int side) {
        Material m = SWorld.getBlockMaterial(w, x, y, z);
        return m != blockMaterial && m != Material.ice && (side == 1 || super.getIsBlockSolid(w, x, y, z, side));
    }
    @Override public boolean shouldSideBeRendered(WorldSource w, int x, int y, int z, int side) {
        Material m = SWorld.getBlockMaterial(w, x, y, z);
        return m != blockMaterial && m != Material.ice && (side == 1 || super.shouldSideBeRendered(w, x, y, z, side));
    }
    @Override public AABB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) { return null; }
    @Override public int getRenderType() { return 4; }
    @Override public int idDropped(int meta, Random r) { return 0; }
    @Override public int quantityDropped(Random r) { return 0; }
    public static final int[] DX = { -1, 0, 1, 0 }, DZ = { 0, -1, 0, 1 };
    public Vec3 getFlowVector(WorldSource w, int x, int y, int z) {
        double vx = 0.0, vy = 0.0, vz = 0.0;
        int here = getEffectiveFlowDecay(w, x, y, z);
        for (int i = 0; i < 4; i++) {
            int a = x + DX[i], c = z + DZ[i], d = getEffectiveFlowDecay(w, a, y, c), f = 0;
            if (d >= 0) f = d - here;
            else if (!SWorld.getBlockMaterial(w, a, y, c).getIsSolid()) {
                d = getEffectiveFlowDecay(w, a, y - 1, c);
                if (d >= 0) f = d - (here - 8);
            }
            vx += DX[i] * f; vz += DZ[i] * f;
        }
        if (SWorld.getBlockMetadata(w, x, y, z) >= 8) {
            boolean wall = false;
            for (int i = 0; i < 4 && !wall; i++) for (int h = 0; h < 2; h++) wall |= getIsBlockSolid(w, x + DX[i], y + h, z + DZ[i], i == 0 ? 4 : i == 1 ? 2 : i == 2 ? 5 : 3);
            if (wall) {
                double n = Math.sqrt(vx * vx + vz * vz);
                if (n >= 1.0E-4) { vx /= n; vz /= n; } else vx = vz = 0.0;
                vy = -6.0;
            }
        }
        double n = Math.sqrt(vx * vx + vy * vy + vz * vz);
        return n < 1.0E-4 ? Vec3.getPermanentVec3(0.0, 0.0, 0.0) : Vec3.getPermanentVec3(vx / n, vy / n, vz / n);
    }
    @Override public void velocityToAddToEntity(World w, int x, int y, int z, Entity e, Vec3 v) {
        Vec3 f = getFlowVector(w, x, y, z);
        v.x += f.x; v.y += f.y; v.z += f.z;
    }
    @Override public int tickRate() { return blockMaterial == Material.water ? 5 : blockMaterial == Material.lava ? 30 : 0; }
    @Override public float getBlockBrightness(WorldSource w, int x, int y, int z) { return Math.max(SWorld.getLightBrightness(w, x, y, z), SWorld.getLightBrightness(w, x, y + 1, z)); }
    @Override public int getRenderBlockPass() { return blockMaterial == Material.water ? 1 : 0; }
    @Override public void randomDisplayTick(World w, int x, int y, int z, Random r) {
        if (view) { super.randomDisplayTick(w, x, y, z, r); return; }
        if (blockMaterial == Material.water && r.nextInt(64) == 0) {
            int m = SWorld.getBlockMetadata(w, x, y, z);
            if (m > 0 && m < 8) SWorld.playSoundEffect(w, x + 0.5, y + 0.5, z + 0.5, "liquid.water", r.nextFloat() * 0.25F + 0.75F, r.nextFloat() + 0.5F);
        }
        if (blockMaterial == Material.lava && SWorld.isAirBlock(w, x, y + 1, z) && r.nextInt(100) == 0) SWorld.spawnParticle(w, "lava", x + r.nextFloat(), y + maxY, z + r.nextFloat(), 0.0, 0.0, 0.0);
    }
    public static double method_1223(WorldSource w, int x, int y, int z, Material m) {
        Block b = m == Material.lava ? Block.lavaMoving : Block.waterMoving;
        Vec3 v = ((BlockFluid) b).getFlowVector(w, x, y, z);
        return v.x == 0.0 && v.z == 0.0 ? -1000.0 : Math.atan2(v.z, v.x) - Math.PI / 2;
    }
    @Override public void onBlockAdded(World w, int x, int y, int z) { if (!view) checkForHarden(w, x, y, z); }
    @Override public void onNeighborBlockChange(World w, int x, int y, int z, int id) { if (!view) checkForHarden(w, x, y, z); }
    public void checkForHarden(World w, int x, int y, int z) {
        if (SWorld.getBlockId(w, x, y, z) != blockID || blockMaterial != Material.lava) return;
        boolean wet = SWorld.getBlockMaterial(w, x, y + 1, z) == Material.water;
        for (int i = 0; i < 4; i++) wet |= SWorld.getBlockMaterial(w, x + DX[i], y, z + DZ[i]) == Material.water;
        if (!wet) return;
        int m = SWorld.getBlockMetadata(w, x, y, z);
        if (m <= 4) SWorld.setBlockWithNotify(w, x, y, z, m == 0 ? Block.obsidian.blockID : Block.cobblestone.blockID);
        triggerLavaMixEffects(w, x, y, z);
    }
    public void triggerLavaMixEffects(World w, int x, int y, int z) {
        SWorld.playSoundEffect(w, x + 0.5, y + 0.5, z + 0.5, "random.fizz", 0.5F, 2.6F + (w.rand.nextFloat() - w.rand.nextFloat()) * 0.8F);
        for (int i = 0; i < 8; i++) SWorld.spawnParticle(w, "largesmoke", x + Math.random(), y + 1.2, z + Math.random(), 0.0, 0.0, 0.0);
    }
    public BlockFluid(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
