package openhouse.mod.beta.game;

import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;

import java.util.Random;

public class WorldGenLiquids extends WorldGenerator {
    public final int liquid;
    public WorldGenLiquids(int id) { liquid = id; }
    private static int rock(World w, int x, int y, int z) { return SWorld.getBlockId(w, x, y, z) == Block.stone.blockID ? 1 : 0; }
    private static int air(World w, int x, int y, int z) { return SWorld.isAirBlock(w, x, y, z) ? 1 : 0; }
    @Override public boolean generate(World w, Random r, int x, int y, int z) {
        if (rock(w, x, y + 1, z) == 0 || rock(w, x, y - 1, z) == 0 || rock(w, x, y, z) + air(w, x, y, z) == 0) return false;
        if (rock(w, x - 1, y, z) + rock(w, x + 1, y, z) + rock(w, x, y, z - 1) + rock(w, x, y, z + 1) == 3 && air(w, x - 1, y, z) + air(w, x + 1, y, z) + air(w, x, y, z - 1) + air(w, x, y, z + 1) == 1) {
            SWorld.setBlockWithNotify(w, x, y, z, liquid);
            SWorld.scheduleBlockUpdate(w, x, y, z, liquid, 1);
        }
        return true;
    }
}
