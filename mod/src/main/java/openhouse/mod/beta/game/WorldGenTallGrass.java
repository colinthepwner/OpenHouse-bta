package openhouse.mod.beta.game;

import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;

import java.util.Random;

public class WorldGenTallGrass extends WorldGenerator {
    public final int plant, meta;
    public WorldGenTallGrass(int id, int m) { plant = id; meta = m; }
    @Override public boolean generate(World w, Random r, int x, int y, int z) {
        for (int id; y > 0 && ((id = SWorld.getBlockId(w, x, y, z)) == 0 || id == Block.leaves.blockID); ) y--;
        for (int i = 0; i < 128; i++) {
            int a = x + r.nextInt(8) - r.nextInt(8), b = y + r.nextInt(4) - r.nextInt(4), c = z + r.nextInt(8) - r.nextInt(8);
            if (SWorld.isAirBlock(w, a, b, c) && Block.blocksList[plant].canBlockStay(w, a, b, c)) SWorld.setBlockAndMetadata(w, a, b, c, plant, meta);
        }
        return true;
    }
}
