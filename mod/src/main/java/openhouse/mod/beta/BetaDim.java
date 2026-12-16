package openhouse.mod.beta;

import net.minecraft.core.block.Blocks;
import net.minecraft.core.util.helper.MathHelper;
import net.minecraft.core.world.World;
import net.minecraft.core.world.biome.Biome;
import net.minecraft.core.world.biome.Biomes;
import net.minecraft.core.world.biome.provider.BiomeProvider;
import net.minecraft.core.world.biome.provider.BiomeProviderB173;
import net.minecraft.core.world.chunk.Chunk;
import net.minecraft.core.world.generate.chunk.ChunkGenerator;
import net.minecraft.core.world.generate.chunk.ChunkGeneratorResult;
import net.minecraft.core.world.type.WorldType;
import net.minecraft.core.world.weather.Weather;
import openhouse.mod.beta.game.IChunkProvider;
import openhouse.mod.beta.game.WorldChunkManager;
import openhouse.mod.beta.game.WorldProvider;
import openhouse.mod.beta.ml.DimensionBase;

public class BetaDim extends WorldType {
    final DimensionBase d;

    BetaDim(DimensionBase d, WorldProvider p, String key) { super(props(p, key)); this.d = d; }
    static Properties props(WorldProvider p, String key) {
        Properties r = Properties.of("worldType." + key).bounds(0, 127, 64).brightnessRamp(ramp(p)).oceanBlocks(Blocks.FLUID_WATER_STILL).fillerBlock(Blocks.STONE).withNoAurora();
        if (p != null && p.hasNoSky) r.withCeiling();
        return p != null && p.canRespawnHere() ? r.allowRespawn() : r;
    }
    static float[] ramp(WorldProvider p) {
        float[] r = new float[32];
        for (int i = 0; i < 32; i++) { float f = i > 15 ? 0f : 1f - i / 15f; r[i] = (1f - f) / (f * 3f + 1f) * 0.95f + 0.05f; }
        return r;
    }

    @Override public BiomeProvider createBiomeProvider(World w) {
        WorldChunkManager m = Dims.ask(w, p -> p.worldChunkMgr);
        return m == null || m.getClass() == WorldChunkManager.class ? new BiomeProviderB173(w) : new Biomes_(w, m);
    }
    @Override public Biome[] allBiomes() { return BiomeProviderB173.allBiomes(); }
    @Override public ChunkGenerator createChunkGenerator(World w) { return new Gen(w); }
    @Override public boolean isValidSpawn(World w, int x, int y, int z) { return Dims.ask(w, p -> p.canCoordinateBeSpawn(x, z)); }
    @Override public float getCelestialAngle(World w, long t, float f) { return Dims.ask(w, p -> p.calculateCelestialAngle(t, f)); }
    @Override public int getSkyDarken(World w, long t, float f) {
        float n = 1f - (MathHelper.cos(getCelestialAngle(w, t, f) * (float) Math.PI * 2f) * 2f + 0.5f), wet = 0f;
        n = n < 0 ? 0 : n > 1 ? 1 : n;
        Weather now = w.getCurrentWeather();
        if (now != null) wet = now.getLightLevelSubtracted() * w.getWeatherManager().getWeatherIntensity() * w.getWeatherManager().getWeatherPower();
        return (int) (n * (11f - wet) + wet);
    }

    static final class Gen extends ChunkGenerator {
        final IChunkProvider p;
        Gen(World w) { this(w, Dims.chunks(w)); }
        private Gen(World w, IChunkProvider plant) {
            super(w, c -> { if (plant != null) try { plant.populate(plant, c.pos.x(), c.pos.z()); } catch (Throwable t) { Beta.log_once("planting " + w.dimension + ": " + t); } });
            p = Dims.chunks(w);
        }
        @Override protected ChunkGeneratorResult doBlockGeneration(Chunk c) {
            ChunkGeneratorResult r = new ChunkGeneratorResult();
            if (p == null) return r;
            Chunk made;
            try { synchronized (p) { made = p.provideChunk(c.pos.x(), c.pos.z()).pour().c; } }
            catch (Throwable t) { Beta.log_once("making " + world.dimension + ": " + t); return r; }
            for (int y = 0; y < 256; y++) for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                int id = made.getBlockID(x, y, z);
                if (id == 0) continue;
                r.setBlock(x, y, z, id);
                int m = made.getBlockMetadata(x, y, z);
                if (m != 0) c.getSection(y >> 4).setData(x, y & 15, z, m);
            }
            return r;
        }
    }

    public static boolean runs(World w, WorldChunkManager m) { return w.getBiomeProvider() instanceof Biomes_ && ((Biomes_) w.getBiomeProvider()).m == m; }
    static final class Biomes_ extends BiomeProvider {
        final WorldChunkManager m;
        Biomes_(World w, WorldChunkManager m) { super(w); this.m = m; }
        static Biome ok(Biome b) { return b != null && net.minecraft.core.data.registry.Registries.BIOMES.getNumericIdOfItem(b) >= 0 ? b : Biomes.OVERWORLD_PLAINS; }
        @Override public synchronized Biome[] getBiomes(Biome[] out, double[] a, double[] b, double[] c, int x, int y, int z, int nx, int ny, int nz) {
            if (out == null || out.length < nx * ny * nz) out = new Biome[nx * ny * nz];
            Biome[] got = m.loadBlockGeneratorData(null, x, z, nx, nz);
            for (int i = 0; i < nx; i++) for (int j = 0; j < nz; j++) { Biome o = ok(got[i * nz + j]); for (int k = 0; k < ny; k++) out[k * nx * nz + j * nx + i] = o; }
            return out;
        }
        @Override public synchronized double[] getTemperatures(double[] out, int x, int z, int nx, int nz) { m.loadBlockGeneratorData(null, x, z, nx, nz); return copy(out, m.temperature, nx * nz); }
        @Override public synchronized double[] getHumidities(double[] out, int x, int z, int nx, int nz) { m.loadBlockGeneratorData(null, x, z, nx, nz); return copy(out, m.humidity, nx * nz); }
        static double[] copy(double[] out, double[] in, int n) {
            if (out == null || out.length < n) out = new double[n];
            if (in == null || in.length < n) java.util.Arrays.fill(out, 0, n, 0.5); else System.arraycopy(in, 0, out, 0, n);
            return out;
        }
        @Override public double[] getVarieties(double[] out, int x, int z, int nx, int nz) { return flat(out, nx * nz, 0); }
        @Override public double[] getBiomenesses(double[] out, int x, int y, int z, int nx, int ny, int nz) { return flat(out, nx * ny * nz, 1); }
        static double[] flat(double[] out, int n, double v) { if (out == null || out.length < n) out = new double[n]; java.util.Arrays.fill(out, v); return out; }
        @Override public Biome lookupBiome(double t, double h, double a, double v) { return Biomes.OVERWORLD_PLAINS; }
    }
}
