package openhouse.mod.beta.game;

import java.util.Random;

public class NoiseGeneratorOctaves2 extends NoiseGenerator {
    public final NoiseGenerator2[] oct;
    public NoiseGeneratorOctaves2(Random r, int n) { oct = new NoiseGenerator2[n]; for (int i = 0; i < n; i++) oct[i] = new NoiseGenerator2(r); }
    public double[] method_1516(double[] out, double x, double z, int nx, int nz, double sx, double sz, double f) { return method_1517(out, x, z, nx, nz, sx, sz, f, 0.5); }
    public double[] method_1517(double[] out, double x, double z, int nx, int nz, double sx, double sz, double f, double g) {
        if (out == null || out.length < nx * nz) out = new double[nx * nz]; else java.util.Arrays.fill(out, 0.0);
        double a = 1.0, b = 1.0;
        for (NoiseGenerator2 o : oct) { o.method_1759(out, x, z, nx, nz, sx / 1.5 * b, sz / 1.5 * b, 0.55 / a); b *= f; a *= g; }
        return out;
    }
}
