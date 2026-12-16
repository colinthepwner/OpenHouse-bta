package openhouse.mod.beta.game;

import net.minecraft.core.world.World;
import net.minecraft.core.world.biome.Biome;
import openhouse.mod.beta.SBiome;
import openhouse.mod.beta.SWorld;

import java.util.Random;

public class ChunkProviderSky implements IChunkProvider {
    public final World w;
    public final Random r;
    public final NoiseGeneratorOctaves low, high, mix, deep, trees;
    public final MapGenBase caves = new MapGenCaves();
    public double[] n0, n1, n2, den, top;
    public Biome[] biomes;

    public ChunkProviderSky(World w, long seed) {
        this.w = w;
        r = new Random(seed);
        low = new NoiseGeneratorOctaves(r, 16);
        high = new NoiseGeneratorOctaves(r, 16);
        mix = new NoiseGeneratorOctaves(r, 8);
        new NoiseGeneratorOctaves(r, 4);
        deep = new NoiseGeneratorOctaves(r, 4);
        new NoiseGeneratorOctaves(r, 10);
        new NoiseGeneratorOctaves(r, 16);
        trees = new NoiseGeneratorOctaves(r, 8);
    }

    private void density(int x, int z) {
        double s = 684.412;
        n0 = mix.generateNoiseOctaves(n0, x, 0, z, 3, 33, 3, s * 2 / 80, s / 160, s * 2 / 80);
        n1 = low.generateNoiseOctaves(n1, x, 0, z, 3, 33, 3, s * 2, s, s * 2);
        n2 = high.generateNoiseOctaves(n2, x, 0, z, 3, 33, 3, s * 2, s, s * 2);
        if (den == null) den = new double[3 * 33 * 3];
        for (int i = 0; i < den.length; i++) {
            int y = i % 33;
            double a = n1[i] / 512, b = n2[i] / 512, t = (n0[i] / 10 + 1) / 2, d = (t < 0 ? a : t > 1 ? b : a + (b - a) * t) - 8;
            if (y > 1) { double f = (float) (y - 1) / 31f; d = d * (1 - f) - 30 * f; }
            if (y < 8) { double f = (float) (8 - y) / 7f; d = d * (1 - f) - 30 * f; }
            den[i] = d;
        }
    }
    private void rock(int cx, int cz, byte[] b) {
        density(cx * 2, cz * 2);
        for (int gx = 0; gx < 2; gx++) for (int gz = 0; gz < 2; gz++) for (int gy = 0; gy < 32; gy++) {
            int at = (gx * 3 + gz) * 33 + gy;
            for (int dy = 0; dy < 4; dy++) {
                double v = dy * 0.25;
                double a = den[at] + (den[at + 1] - den[at]) * v, c = den[at + 33] + (den[at + 34] - den[at + 33]) * v;
                double e = den[at + 99] + (den[at + 100] - den[at + 99]) * v, g = den[at + 132] + (den[at + 133] - den[at + 132]) * v;
                for (int dx = 0; dx < 8; dx++) {
                    double p = a + (e - a) * dx * 0.125, q = c + (g - c) * dx * 0.125;
                    for (int dz = 0; dz < 8; dz++) if (p + (q - p) * dz * 0.125 > 0) b[(gx * 8 + dx) << 11 | (gz * 8 + dz) << 7 | gy * 4 + dy] = (byte) Block.stone.blockID;
                }
            }
        }
    }
    private void skin(int cx, int cz, byte[] b) {
        double s = 0.03125;
        top = deep.generateNoiseOctaves(top, cx * 16, cz * 16, 0, 16, 16, 1, s * 2, s * 2, s * 2);
        byte stone = (byte) Block.stone.blockID, sand = (byte) Block.sand.blockID;
        for (int k = 0; k < 16; k++) for (int l = 0; l < 16; l++) {
            Biome m = biomes[k + l * 16];
            int thick = (int) (top[k + l * 16] / 3 + 3 + r.nextDouble() * 0.25), left = -1;
            byte up = SBiome.get_topBlock(m), fill = SBiome.get_fillerBlock(m);
            for (int y = 127; y >= 0; y--) {
                int i = (l * 16 + k) * 128 + y;
                if (b[i] == 0) { left = -1; continue; }
                if (b[i] != stone) continue;
                if (left == -1) {
                    if (thick <= 0) { up = 0; fill = stone; }
                    left = thick;
                    b[i] = up;
                } else if (left > 0) {
                    b[i] = fill;
                    if (--left == 0 && fill == sand) { left = r.nextInt(4); fill = (byte) Block.sandStone.blockID; }
                }
            }
        }
    }

    @Override public Chunk prepareChunk(int x, int z) { return provideChunk(x, z); }
    @Override public Chunk provideChunk(int x, int z) {
        r.setSeed(x * 341873128712L + z * 132897987541L);
        byte[] b = new byte[32768];
        biomes = SWorld.getWorldChunkManager(w).loadBlockGeneratorData(biomes, x * 16, z * 16, 16, 16);
        rock(x, z, b);
        skin(x, z, b);
        caves.method_395(this, w, x, z, b);
        return new Chunk(w, b, x, z);
    }

    private void ore(Block b, int size, int tries, int high, int x, int z) {
        for (int i = 0; i < tries; i++) new WorldGenMinable(b.blockID, size).generate(w, r, x + r.nextInt(16), r.nextInt(high), z + r.nextInt(16));
    }
    private void put(WorldGenerator g, int high, int x, int z) { g.generate(w, r, x + r.nextInt(16) + 8, r.nextInt(high), z + r.nextInt(16) + 8); }
    private int how_many_trees(Biome b, int x, int z) {
        int n = (int) ((trees.method_1513(x * 0.5, z * 0.5) / 8 + r.nextDouble() * 4 + 4) / 3), c = r.nextInt(10) == 0 ? 1 : 0;
        if (b == SBiome.get_forest() || b == SBiome.get_rainforest() || b == SBiome.get_taiga()) c += n + 5;
        if (b == SBiome.get_seasonalForest()) c += n + 2;
        if (b == SBiome.get_desert() || b == SBiome.get_tundra() || b == SBiome.get_plains()) c -= 20;
        return c;
    }
    @Override public void populate(IChunkProvider p, int cx, int cz) {
        int x = cx * 16, z = cz * 16;
        Biome b = SWorld.getWorldChunkManager(w).getBiomeGenAt(x + 16, z + 16);
        r.setSeed(SWorld.getRandomSeed(w));
        long a = r.nextLong() / 2 * 2 + 1, c = r.nextLong() / 2 * 2 + 1;
        r.setSeed(cx * a + cz * c ^ SWorld.getRandomSeed(w));
        if (r.nextInt(4) == 0) put(new WorldGenLakes(Block.waterStill.blockID), 128, x, z);
        if (r.nextInt(8) == 0) {
            int lx = x + r.nextInt(16) + 8, ly = r.nextInt(r.nextInt(120) + 8), lz = z + r.nextInt(16) + 8;
            if (ly < 64 || r.nextInt(10) == 0) new WorldGenLakes(Block.lavaStill.blockID).generate(w, r, lx, ly, lz);
        }
        for (int i = 0; i < 8; i++) put(new WorldGenDungeons(), 128, x, z);
        for (int i = 0; i < 10; i++) new WorldGenClay(32).generate(w, r, x + r.nextInt(16), r.nextInt(128), z + r.nextInt(16));
        ore(Block.dirt, 32, 20, 128, x, z);
        ore(Block.gravel, 32, 10, 128, x, z);
        ore(Block.oreCoal, 16, 20, 128, x, z);
        ore(Block.oreIron, 8, 20, 64, x, z);
        ore(Block.oreGold, 8, 2, 32, x, z);
        ore(Block.oreRedstone, 7, 8, 16, x, z);
        ore(Block.oreDiamond, 7, 1, 16, x, z);
        new WorldGenMinable(Block.oreLapis.blockID, 6).generate(w, r, x + r.nextInt(16), r.nextInt(16) + r.nextInt(16), z + r.nextInt(16));
        for (int i = how_many_trees(b, x, z); i > 0; i--) {
            int tx = x + r.nextInt(16) + 8, tz = z + r.nextInt(16) + 8;
            WorldGenerator g = SBiome.getRandomWorldGenForTrees(b, r);
            g.method_1143(1, 1, 1);
            g.generate(w, r, tx, SWorld.getHeightValue(w, tx, tz), tz);
        }
        for (int i = 0; i < 2; i++) put(new WorldGenFlowers(Block.plantYellow.blockID), 128, x, z);
        if (r.nextInt(2) == 0) put(new WorldGenFlowers(Block.plantRed.blockID), 128, x, z);
        if (r.nextInt(4) == 0) put(new WorldGenFlowers(Block.mushroomBrown.blockID), 128, x, z);
        if (r.nextInt(8) == 0) put(new WorldGenFlowers(Block.mushroomRed.blockID), 128, x, z);
        for (int i = 0; i < 10; i++) put(new WorldGenReed(), 128, x, z);
        if (r.nextInt(32) == 0) put(new WorldGenPumpkin(), 128, x, z);
        if (b == SBiome.get_desert()) for (int i = 0; i < 10; i++) put(new WorldGenCactus(), 128, x, z);
        for (int i = 0; i < 50; i++) new WorldGenLiquids(Block.waterMoving.blockID).generate(w, r, x + r.nextInt(16) + 8, r.nextInt(r.nextInt(120) + 8), z + r.nextInt(16) + 8);
        for (int i = 0; i < 20; i++) new WorldGenLiquids(Block.lavaMoving.blockID).generate(w, r, x + r.nextInt(16) + 8, r.nextInt(r.nextInt(r.nextInt(112) + 8) + 8), z + r.nextInt(16) + 8);
    }

    @Override public boolean chunkExists(int x, int z) { return true; }
    @Override public boolean saveChunks(boolean all, IProgressUpdate u) { return true; }
    @Override public boolean unload100OldestChunks() { return false; }
    @Override public boolean canSave() { return true; }
    @Override public String makeString() { return "RandomLevelSource"; }
}
