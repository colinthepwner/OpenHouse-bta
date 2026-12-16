package openhouse.mod.beta.game;

import net.minecraft.core.world.biome.Biome;

import java.util.Arrays;

public class WorldChunkManagerHell extends WorldChunkManager {
    public final Biome biome;
    public final double temp, humid;
    public WorldChunkManagerHell(Biome b, double t, double h) { biome = b; temp = t; humid = h; }
    @Override public Biome getBiomeGenAt(int x, int z) { return biome; }
    @Override public double getTemperature(int x, int z) { return temp; }
    @Override public double[] getTemperatures(double[] out, int x, int z, int nx, int nz) {
        if (out == null || out.length < nx * nz) out = new double[nx * nz];
        Arrays.fill(out, 0, nx * nz, temp);
        return out;
    }
    @Override public Biome[] loadBlockGeneratorData(Biome[] out, int x, int z, int nx, int nz) {
        int n = nx * nz;
        if (out == null || out.length < n) out = new Biome[n];
        temperature = getTemperatures(temperature, x, z, nx, nz);
        if (humidity == null || humidity.length < n) humidity = new double[n];
        Arrays.fill(humidity, 0, n, humid);
        Arrays.fill(out, 0, n, biome);
        return out;
    }
}
