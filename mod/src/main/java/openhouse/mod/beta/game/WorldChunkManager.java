package openhouse.mod.beta.game;

import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import net.minecraft.core.world.biome.Biome;
import openhouse.mod.beta.SBiome;

import java.util.Map;
import java.util.WeakHashMap;

public class WorldChunkManager {
    public static final Map<WorldSource, WorldChunkManager> MADE = new WeakHashMap<>();
    public WorldSource w;
    public double[] temperature, humidity, field_2237;
    public Biome[] field_2238;
    public WorldChunkManager() { }
    public WorldChunkManager(World w) { this.w = w; }
    public static synchronized WorldChunkManager of(WorldSource w) {
        WorldChunkManager m = MADE.get(w);
        if (m == null) { m = new WorldChunkManager(); m.w = w; MADE.put(w, m); }
        return m;
    }

    private net.minecraft.core.world.biome.provider.BiomeProviderB173 beta;
    private boolean own() {
        if (beta == null && w instanceof World && openhouse.mod.beta.BetaDim.runs((World) w, this)) beta = new net.minecraft.core.world.biome.provider.BiomeProviderB173((World) w);
        return beta != null;
    }

    private int sea() { return w instanceof World && !(w instanceof openhouse.mod.beta.LowWorld) ? ((World) w).getWorldType().getOceanY() : 64; }

    public Biome getBiomeGenAt(int x, int z) {
        if (own()) return method_1788(x, z, 1, 1)[0];
        if (w instanceof World && !((World) w).isChunkLoaded(x >> 4, z >> 4)) return SBiome.beta(((World) w).getBiomeProvider().getBiome(x, sea(), z));
        return SBiome.beta(w.getBlockBiome(x, sea(), z));
    }
    public Biome getBiomeGenAtChunkCoord(ChunkCoordIntPair p) { return getBiomeGenAt(p.chunkXPos << 4, p.chunkZPos << 4); }
    public double getTemperature(int x, int z) { return own() ? beta.getTemperature(x, z) : w instanceof World ? ((World) w).getBiomeProvider().getTemperature(x, z) : w.getBlockTemperature(x, z); }
    public Biome[] method_1788(int x, int z, int wx, int wz) { return field_2238 = loadBlockGeneratorData(field_2238, x, z, wx, wz); }
    public double[] getTemperatures(double[] out, int x, int z, int wx, int wz) {
        if (out == null || out.length < wx * wz) out = new double[wx * wz];
        for (int i = 0; i < wx; i++) for (int j = 0; j < wz; j++) out[i * wz + j] = getTemperature(x + i, z + j);
        return out;
    }
    public Biome[] loadBlockGeneratorData(Biome[] out, int x, int z, int wx, int wz) {
        int n = wx * wz;
        if (out == null || out.length < n) out = new Biome[n];
        if (own()) {
            beta.getBiomes(null, temperature = new double[n], humidity = new double[n], field_2237 = new double[n], x, 64, z, wx, 1, wz);
            for (int i = 0; i < n; i++) out[i] = SBiome.getBiomeFromLookup(temperature[i], humidity[i]);
            return out;
        }
        temperature = getTemperatures(temperature, x, z, wx, wz);
        if (humidity == null || humidity.length < n) { humidity = new double[n]; field_2237 = new double[n]; }
        for (int i = 0; i < wx; i++) for (int j = 0; j < wz; j++) {
            out[i * wz + j] = getBiomeGenAt(x + i, z + j);
            humidity[i * wz + j] = w instanceof World ? ((World) w).getBiomeProvider().getHumidity(x + i, z + j) : w.getBlockHumidity(x + i, z + j);
        }
        return out;
    }
}
