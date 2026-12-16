package openhouse.mod.beta.game;

import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;

import java.util.Random;

public class WorldGenFlowers extends WorldGenerator {
    public final int plant;
    public WorldGenFlowers(int id) { plant = id; }
    @Override public boolean generate(World w, Random r, int x, int y, int z) {
        for (int i = 0; i < 64; i++) {
            int a = x + r.nextInt(8) - r.nextInt(8), b = y + r.nextInt(4) - r.nextInt(4), c = z + r.nextInt(8) - r.nextInt(8);
            if (SWorld.isAirBlock(w, a, b, c) && Block.blocksList[plant].canBlockStay(w, a, b, c)) SWorld.setBlock(w, a, b, c, plant);
        }
        return true;
    }
}
