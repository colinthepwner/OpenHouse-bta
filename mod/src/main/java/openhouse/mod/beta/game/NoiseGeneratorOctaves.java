package openhouse.mod.beta.game;

import java.util.Random;

public class NoiseGeneratorOctaves extends NoiseGenerator {
    public final NoiseGeneratorPerlin[] oct;
    public NoiseGeneratorOctaves(Random r, int n) { oct = new NoiseGeneratorPerlin[n]; for (int i = 0; i < n; i++) oct[i] = new NoiseGeneratorPerlin(r); }
    public double method_1513(double x, double y) {
        double v = 0.0, f = 1.0;
        for (NoiseGeneratorPerlin o : oct) { v += o.method_1204(x * f, y * f) / f; f /= 2.0; }
        return v;
    }
    public double[] generateNoiseOctaves(double[] out, double x, double y, double z, int nx, int ny, int nz, double sx, double sy, double sz) {
        if (out == null) out = new double[nx * ny * nz]; else java.util.Arrays.fill(out, 0.0);
        double f = 1.0;
        for (NoiseGeneratorPerlin o : oct) { o.method_1202(out, x, y, z, nx, ny, nz, sx * f, sy * f, sz * f, f); f /= 2.0; }
        return out;
    }
    public double[] method_1515(double[] out, int x, int z, int nx, int nz, double sx, double sz, double unused) { return generateNoiseOctaves(out, x, 10.0, z, nx, 1, nz, sx, 1.0, sz); }
}
