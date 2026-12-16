package openhouse.mod.beta.game;

import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;

import java.util.Random;

public class WorldGenPumpkin extends WorldGenerator {
    @Override public boolean generate(World w, Random r, int x, int y, int z) {
        for (int i = 0; i < 64; i++) {
            int a = x + r.nextInt(8) - r.nextInt(8), b = y + r.nextInt(4) - r.nextInt(4), c = z + r.nextInt(8) - r.nextInt(8);
            if (SWorld.isAirBlock(w, a, b, c) && SWorld.getBlockId(w, a, b - 1, c) == Block.grass.blockID && Block.pumpkin.canPlaceBlockAt(w, a, b, c)) SWorld.setBlockAndMetadata(w, a, b, c, Block.pumpkin.blockID, r.nextInt(4));
        }
        return true;
    }
}
