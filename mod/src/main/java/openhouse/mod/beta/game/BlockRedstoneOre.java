package openhouse.mod.beta.game;

import java.util.Random;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;

public class BlockRedstoneOre extends Block {
    public BlockRedstoneOre(int id, int tex, boolean lit) { super(id, tex, Material.rock); setTickOnLoad(lit); }
    @Override public int tickRate() { return 30; }
    @Override public int idDropped(int meta, Random r) { return 331; }
    @Override public int quantityDropped(Random r) { return 4 + r.nextInt(2); }
    private void glow(World w, int x, int y, int z) {
        sparks(w, x, y, z);
        if (blockID == Block.oreRedstone.blockID) SWorld.setBlockWithNotify(w, x, y, z, Block.oreRedstoneGlowing.blockID);
    }
    private static void sparks(World w, int x, int y, int z) {
        Random r = w.rand;
        for (int i = 0; i < 6; i++) {
            double[] at = { x + r.nextFloat(), y + r.nextFloat(), z + r.nextFloat() };
            int k = i < 2 ? 1 : i < 4 ? 2 : 0, d = i % 2 == 0 ? 1 : -1;
            if (SWorld.isBlockOpaqueCube(w, k == 0 ? x + d : x, k == 1 ? y + d : y, k == 2 ? z + d : z)) continue;
            at[k] = (k == 0 ? x : k == 1 ? y : z) + (d > 0 ? 1.0625 : -0.0625);
            SWorld.spawnParticle(w, "reddust", at[0], at[1], at[2], 0, 0, 0);
        }
    }
    @Override public void onBlockClicked(World w, int x, int y, int z, Player p) { if (view) super.onBlockClicked(w, x, y, z, p); else glow(w, x, y, z); }
    @Override public void onEntityWalking(World w, int x, int y, int z, Entity e) { if (view) super.onEntityWalking(w, x, y, z, e); else glow(w, x, y, z); }
    @Override public boolean blockActivated(World w, int x, int y, int z, Player p) {
        if (view) return super.blockActivated(w, x, y, z, p);
        glow(w, x, y, z);
        return false;
    }
    @Override public void updateTick(World w, int x, int y, int z, Random r) { if (view) super.updateTick(w, x, y, z, r); else if (blockID == Block.oreRedstoneGlowing.blockID) SWorld.setBlockWithNotify(w, x, y, z, Block.oreRedstone.blockID); }
    @Override public void randomDisplayTick(World w, int x, int y, int z, Random r) { if (view) super.randomDisplayTick(w, x, y, z, r); else if (tickOnLoad[blockID]) sparks(w, x, y, z); }
    public BlockRedstoneOre(net.minecraft.core.block.Block<?> b, int id, int tex) { super(b, id, tex); }
}
