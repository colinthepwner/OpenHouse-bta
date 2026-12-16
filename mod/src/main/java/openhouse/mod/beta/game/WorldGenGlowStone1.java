package openhouse.mod.beta.game;

import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;

import java.util.Random;

public class WorldGenGlowStone1 extends WorldGenerator {
    @Override public boolean generate(World w, Random r, int x, int y, int z) {
        if (!SWorld.isAirBlock(w, x, y, z)) return false;
        if (SWorld.getBlockId(w, x, y + 1, z) != Block.netherrack.blockID) return false;
        int glow = Block.glowStone.blockID;
        SWorld.setBlockWithNotify(w, x, y, z, glow);
        for (int i = 0; i < 1500; i++) {
            int px = x + r.nextInt(8) - r.nextInt(8), py = y - r.nextInt(12), pz = z + r.nextInt(8) - r.nextInt(8);
            if (SWorld.getBlockId(w, px, py, pz) != 0) continue;
            int n = 0;
            if (SWorld.getBlockId(w, px - 1, py, pz) == glow) n++;
            if (SWorld.getBlockId(w, px + 1, py, pz) == glow) n++;
            if (SWorld.getBlockId(w, px, py - 1, pz) == glow) n++;
            if (SWorld.getBlockId(w, px, py + 1, pz) == glow) n++;
            if (SWorld.getBlockId(w, px, py, pz - 1) == glow) n++;
            if (SWorld.getBlockId(w, px, py, pz + 1) == glow) n++;
            if (n == 1) SWorld.setBlockWithNotify(w, px, py, pz, glow);
        }
        return true;
    }
}
