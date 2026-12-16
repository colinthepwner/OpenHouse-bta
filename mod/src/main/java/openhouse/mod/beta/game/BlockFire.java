package openhouse.mod.beta.game;

import java.util.Arrays;
import net.minecraft.core.block.BlockLogicFire;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import openhouse.mod.beta.Beta;

public class BlockFire extends Block {

    public int[] chanceToEncourageFire = chances("flameChance"), abilityToCatchFire = chances("burnChance");
    public int[][] was = { chanceToEncourageFire.clone(), abilityToCatchFire.clone() };
    public BlockFire(int id, int tex, Material m) { super(id, tex, m); setTickOnLoad(true); }
    public BlockFire(int id, int tex) { this(id, tex, Material.fire); }
    public BlockFire(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
    private static int[] bta(String name) {
        try { java.lang.reflect.Field f = BlockLogicFire.class.getDeclaredField(name); f.setAccessible(true); return (int[]) f.get(null); }
        catch (ReflectiveOperationException e) { Beta.log_once("no " + name + " in bta's fire: " + e); return new int[Blocks.blocksList.length]; }
    }
    private static int[] chances(String name) {
        int[] r = new int[256], b = bta(name);
        for (int i = 1; i < r.length; i++) { net.minecraft.core.block.Block<?> k = i <= 96 ? Beta.bta_block(Beta.to_bta(i, 0)) : null; if (k != null) r[i] = b[k.id()]; }
        return r;
    }
    public void setBurnRate(int id, int speed, int ease) { chanceToEncourageFire[id] = speed; abilityToCatchFire[id] = ease; }
    static void burn() {
        BlockFire f = fire;
        if (f == null || Arrays.equals(f.was[0], f.chanceToEncourageFire) && Arrays.equals(f.was[1], f.abilityToCatchFire)) return;
        for (int i = 1; i < Blocks.blocksList.length; i++) {
            int n = Blocks.blocksList[i] == null ? 0 : Beta.to_beta(i);
            if (n > 0 && n < 256 && (f.was[0][n] != f.chanceToEncourageFire[n] || f.was[1][n] != f.abilityToCatchFire[n])) BlockLogicFire.setFlammable(Blocks.blocksList[i], f.chanceToEncourageFire[n], f.abilityToCatchFire[n]);
        }
        f.was = new int[][] { f.chanceToEncourageFire.clone(), f.abilityToCatchFire.clone() };
    }
    @Override public AABB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) { return view ? super.getCollisionBoundingBoxFromPool(w, x, y, z) : null; }
    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }
    @Override public int getRenderType() { return 3; }
    @Override public int quantityDropped(java.util.Random r) { return 0; }
    @Override public int tickRate() { return 40; }
    @Override public boolean isCollidable() { return false; }
    static boolean floor(World w, int x, int y, int z) { return openhouse.mod.beta.SWorld.isBlockNormalCube(w, x, y - 1, z); }
    @Override public boolean canPlaceBlockAt(World w, int x, int y, int z) { return view ? super.canPlaceBlockAt(w, x, y, z) : floor(w, x, y, z) || method_1826(w, x, y, z); }
    @Override public void onNeighborBlockChange(World w, int x, int y, int z, int id) {
        if (view) super.onNeighborBlockChange(w, x, y, z, id);
        else if (!canPlaceBlockAt(w, x, y, z)) openhouse.mod.beta.SWorld.setBlockWithNotify(w, x, y, z, 0);
    }
    @Override public void onBlockAdded(World w, int x, int y, int z) {
        if (view) super.onBlockAdded(w, x, y, z);
        else if (!canPlaceBlockAt(w, x, y, z)) openhouse.mod.beta.SWorld.setBlockWithNotify(w, x, y, z, 0);
        else openhouse.mod.beta.SWorld.scheduleBlockUpdate(w, x, y, z, blockID, tickRate());
    }

    public boolean method_1826(World w, int x, int y, int z) {
        for (int[] d : BESIDE) if (canBlockCatchFire(w, x + d[0], y + d[1], z + d[2])) return true;
        return false;
    }
    public static final int[][] BESIDE = { { 1, 0, 0 }, { -1, 0, 0 }, { 0, -1, 0 }, { 0, 1, 0 }, { 0, 0, -1 }, { 0, 0, 1 } };
    static boolean wet(World w, int x, int y, int z) {
        for (int[] d : BESIDE) if (d[1] == 0 && w.canBlockBeRainedOn(x + d[0], y, z + d[2])) return true;
        return w.canBlockBeRainedOn(x, y, z);
    }
    @Override public void updateTick(World w, int x, int y, int z, java.util.Random r) {
        if (view) { super.updateTick(w, x, y, z, r); return; }
        boolean lasts = openhouse.mod.beta.SWorld.getBlockId(w, x, y - 1, z) == netherrack.blockID, rain = openhouse.mod.beta.SWorld.method_270(w);
        int age = openhouse.mod.beta.SWorld.getBlockMetadata(w, x, y, z);
        boolean fuel = method_1826(w, x, y, z);
        if (!canPlaceBlockAt(w, x, y, z) || !lasts && (rain && wet(w, x, y, z) || !fuel && age > 3 || age == 15 && r.nextInt(4) == 0 && !canBlockCatchFire(w, x, y - 1, z))) {
            openhouse.mod.beta.SWorld.setBlockWithNotify(w, x, y, z, 0);
            return;
        }
        if (age < 15) openhouse.mod.beta.SWorld.setBlockMetadata(w, x, y, z, age + r.nextInt(3) / 2);
        openhouse.mod.beta.SWorld.scheduleBlockUpdate(w, x, y, z, blockID, tickRate());
        if (!lasts && !fuel) return;
        for (int[] d : BESIDE) tryToCatchBlockOnFire(w, x + d[0], y + d[1], z + d[2], d[1] == 0 ? 300 : 250, r, age);
        for (int a = x - 1; a <= x + 1; a++) for (int c = z - 1; c <= z + 1; c++) for (int b = y - 1; b <= y + 4; b++) {
            int n = getChanceOfNeighborsEncouragingFire(w, a, b, c);
            if (n <= 0 || r.nextInt(b > y + 1 ? (b - y) * 100 : 100) > (n + 40) / (age + 30) || rain && wet(w, a, b, c)) continue;
            openhouse.mod.beta.SWorld.setBlockAndMetadataWithNotify(w, a, b, c, blockID, Math.min(15, age + r.nextInt(5) / 4));
        }
    }

    public void tryToCatchBlockOnFire(World w, int x, int y, int z, int odds, java.util.Random r, int age) {
        if (r.nextInt(odds) >= bta("burnChance")[w.getBlockType(pos(x, y, z)).id()]) return;
        boolean tnt_ = openhouse.mod.beta.SWorld.getBlockId(w, x, y, z) == tnt.blockID;
        if (r.nextInt(age + 10) < 5 && !w.canBlockBeRainedOn(x, y, z)) openhouse.mod.beta.SWorld.setBlockAndMetadataWithNotify(w, x, y, z, blockID, Math.min(15, age + r.nextInt(5) / 4));
        else openhouse.mod.beta.SWorld.setBlockWithNotify(w, x, y, z, 0);
        if (tnt_) tnt.onBlockDestroyedByPlayer(w, x, y, z, 1);
    }

    public boolean RenderFire(RenderBlocks r, WorldSource w, int x, int y, int z, Block as) { return r.renderBlockFire(as, x, y, z); }
    public boolean canBlockCatchFire(WorldSource w, int x, int y, int z) { return bta("flameChance")[w.getBlockType(pos(x, y, z)).id()] > 0; }
    public int getChanceOfNeighborsEncouragingFire(World w, int x, int y, int z) {
        if (!openhouse.mod.beta.SWorld.isAirBlock(w, x, y, z)) return 0;
        int n = getChanceToEncourageFire(w, x, y - 1, z, getChanceToEncourageFire(w, x, y + 1, z, 0));
        for (int d = -1; d < 2; d += 2) n = getChanceToEncourageFire(w, x, y, z + d, getChanceToEncourageFire(w, x + d, y, z, n));
        return n;
    }
    public int getChanceToEncourageFire(World w, int x, int y, int z, int n) { return Math.max(n, bta("flameChance")[w.getBlockType(pos(x, y, z)).id()]); }
}
