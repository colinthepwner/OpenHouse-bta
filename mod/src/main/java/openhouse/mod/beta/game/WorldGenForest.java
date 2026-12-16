package openhouse.mod.beta.game;

import net.minecraft.core.world.World;

import java.util.Random;

public class WorldGenForest extends WorldGenerator {
    @Override public boolean generate(World w, Random r, int x, int y, int z) { return Trunks.round(w, r, x, y, z, r.nextInt(3) + 5, 2); }
}
