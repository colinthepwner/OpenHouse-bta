package openhouse.mod.beta.game;

import java.util.Random;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import openhouse.mod.beta.SEntity;
import openhouse.mod.beta.SWorld;

public class BlockPortal extends BlockBreakable {
    public BlockPortal(int id, int tex) { super(id, tex, Material.portal, false); }
    public BlockPortal(int id, int tex, Material m) { super(id, tex, m, false); }
    public int getDimNumber() { return -1; }
    @Override public void onEntityCollidedWithBlock(World w, int x, int y, int z, Entity e) {
        if (view) super.onEntityCollidedWithBlock(w, x, y, z, e);
        else if (e.vehicle == null && e.passenger == null) SEntity.setInPortal(e);
    }
    @Override public AABB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) { return null; }
    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }
    @Override public void setBlockBoundsBasedOnState(WorldSource w, int x, int y, int z) {
        if (SWorld.getBlockId(w, x - 1, y, z) != blockID && SWorld.getBlockId(w, x + 1, y, z) != blockID) setBlockBounds(0.375F, 0.0F, 0.0F, 0.625F, 1.0F, 1.0F);
        else setBlockBounds(0.0F, 0.0F, 0.375F, 1.0F, 1.0F, 0.625F);
    }

    public boolean tryToCreatePortal(World w, int x, int y, int z) {
        boolean ew = obs(w, x - 1, y, z) || obs(w, x + 1, y, z), ns = obs(w, x, y, z - 1) || obs(w, x, y, z + 1);
        if (ew == ns) return false;
        int dx = ew ? 1 : 0, dz = ns ? 1 : 0;
        if (SWorld.getBlockId(w, x - dx, y, z - dz) == 0) { x -= dx; z -= dz; }
        for (int i = -1; i <= 2; i++) for (int h = -1; h <= 3; h++) {
            boolean side = i == -1 || i == 2, end = h == -1 || h == 3;
            if (side && end) continue;
            int id = SWorld.getBlockId(w, x + dx * i, y + h, z + dz * i);
            if (side || end ? id != Block.obsidian.blockID : id != 0 && id != Block.fire.blockID) return false;
        }
        boolean was = w.noNeighborUpdate;
        w.noNeighborUpdate = true;
        for (int i = 0; i < 2; i++) for (int h = 0; h < 3; h++) SWorld.setBlockWithNotify(w, x + dx * i, y + h, z + dz * i, blockID);
        w.noNeighborUpdate = was;
        return true;
    }
    private static boolean obs(World w, int x, int y, int z) { return SWorld.getBlockId(w, x, y, z) == Block.obsidian.blockID; }
    @Override public void onNeighborBlockChange(World w, int x, int y, int z, int id) {
        if (view) return;
        int dx = SWorld.getBlockId(w, x - 1, y, z) == blockID || SWorld.getBlockId(w, x + 1, y, z) == blockID ? 1 : 0, dz = 1 - dx, b = y;
        while (SWorld.getBlockId(w, x, b - 1, z) == blockID) b--;
        boolean ok = obs(w, x, b - 1, z);
        int h = 1;
        while (h < 4 && SWorld.getBlockId(w, x, b + h, z) == blockID) h++;
        ok &= h == 3 && obs(w, x, b + h, z);
        boolean ew = SWorld.getBlockId(w, x - 1, y, z) == blockID || SWorld.getBlockId(w, x + 1, y, z) == blockID, ns = SWorld.getBlockId(w, x, y, z - 1) == blockID || SWorld.getBlockId(w, x, y, z + 1) == blockID;
        ok &= !(ew && ns);
        ok &= obs(w, x + dx, y, z + dz) && SWorld.getBlockId(w, x - dx, y, z - dz) == blockID || obs(w, x - dx, y, z - dz) && SWorld.getBlockId(w, x + dx, y, z + dz) == blockID;
        if (!ok) SWorld.setBlockWithNotify(w, x, y, z, 0);
    }
    @Override public boolean shouldSideBeRendered(WorldSource w, int x, int y, int z, int side) {
        if (SWorld.getBlockId(w, x, y, z) == blockID) return false;
        boolean a = SWorld.getBlockId(w, x - 1, y, z) == blockID && SWorld.getBlockId(w, x - 2, y, z) != blockID, b = SWorld.getBlockId(w, x + 1, y, z) == blockID && SWorld.getBlockId(w, x + 2, y, z) != blockID;
        boolean c = SWorld.getBlockId(w, x, y, z - 1) == blockID && SWorld.getBlockId(w, x, y, z - 2) != blockID, d = SWorld.getBlockId(w, x, y, z + 1) == blockID && SWorld.getBlockId(w, x, y, z + 2) != blockID;
        return (a || b) && (side == 4 || side == 5) || (c || d) && (side == 2 || side == 3);
    }
    @Override public int quantityDropped(Random r) { return 0; }
    @Override public int getRenderBlockPass() { return 1; }
    @Override public void randomDisplayTick(World w, int x, int y, int z, Random r) {
        if (view) { super.randomDisplayTick(w, x, y, z, r); return; }
        if (r.nextInt(100) == 0) SWorld.playSoundEffect(w, x + 0.5, y + 0.5, z + 0.5, "portal.portal", 1.0F, r.nextFloat() * 0.4F + 0.8F);
        boolean across = SWorld.getBlockId(w, x - 1, y, z) != blockID && SWorld.getBlockId(w, x + 1, y, z) != blockID;
        for (int i = 0; i < 4; i++) {
            int s = r.nextInt(2) * 2 - 1;
            double a = x + r.nextFloat(), b = y + r.nextFloat(), c = z + r.nextFloat(), va = (r.nextFloat() - 0.5) * 0.5, vb = (r.nextFloat() - 0.5) * 0.5, vc = (r.nextFloat() - 0.5) * 0.5;
            if (across) { a = x + 0.5 + 0.25 * s; va = r.nextFloat() * 2.0F * s; } else { c = z + 0.5 + 0.25 * s; vc = r.nextFloat() * 2.0F * s; }
            SWorld.spawnParticle(w, "portal", a, b, c, va, vb, vc);
        }
    }
    public BlockPortal(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
