package openhouse.mod.beta.game;

import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;

import java.util.Random;

public class WorldGenCactus extends WorldGenerator {
    @Override public boolean generate(World w, Random r, int x, int y, int z) {
        for (int i = 0; i < 10; i++) {
            int a = x + r.nextInt(8) - r.nextInt(8), b = y + r.nextInt(4) - r.nextInt(4), c = z + r.nextInt(8) - r.nextInt(8);
            if (SWorld.isAirBlock(w, a, b, c)) {
                int h = 1 + r.nextInt(r.nextInt(3) + 1);
                for (int k = 0; k < h; k++) if (Block.cactus.canBlockStay(w, a, b + k, c)) SWorld.setBlock(w, a, b + k, c, Block.cactus.blockID);
            }
        }
        return true;
    }
}
