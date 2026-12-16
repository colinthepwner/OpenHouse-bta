package openhouse.mod.beta.game;

import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;

import java.util.Random;

public class MapGenBase {
    public int field_330 = 8;
    public Random rand = new Random();
    public void method_395(IChunkProvider from, World w, int cx, int cz, byte[] blocks) {
        long seed = SWorld.getRandomSeed(w);
        rand.setSeed(seed);
        long a = rand.nextLong() / 2L * 2L + 1L, b = rand.nextLong() / 2L * 2L + 1L;
        for (int x = cx - field_330; x <= cx + field_330; x++) for (int z = cz - field_330; z <= cz + field_330; z++) {
            rand.setSeed(x * a + z * b ^ seed);
            method_396(w, x, z, cx, cz, blocks);
        }
    }
    public void method_396(World w, int x, int z, int cx, int cz, byte[] blocks) { }
}
