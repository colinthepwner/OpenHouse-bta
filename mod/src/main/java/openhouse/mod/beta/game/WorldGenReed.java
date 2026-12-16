package openhouse.mod.beta.game;

import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;

import java.util.Random;

public class WorldGenReed extends WorldGenerator {
    private static boolean wet(World w, int x, int y, int z) { return SWorld.getBlockMaterial(w, x, y, z) == Material.water; }
    @Override public boolean generate(World w, Random r, int x, int y, int z) {
        for (int i = 0; i < 20; i++) {
            int a = x + r.nextInt(4) - r.nextInt(4), c = z + r.nextInt(4) - r.nextInt(4);
            if (!SWorld.isAirBlock(w, a, y, c) || !(wet(w, a - 1, y - 1, c) || wet(w, a + 1, y - 1, c) || wet(w, a, y - 1, c - 1) || wet(w, a, y - 1, c + 1))) continue;
            int h = 2 + r.nextInt(r.nextInt(3) + 1);
            for (int k = 0; k < h; k++) if (Block.reed.canBlockStay(w, a, y + k, c)) SWorld.setBlock(w, a, y + k, c, Block.reed.blockID);
        }
        return true;
    }
}
