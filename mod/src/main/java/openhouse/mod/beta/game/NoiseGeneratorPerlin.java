package openhouse.mod.beta.game;

import java.util.Random;

public class NoiseGeneratorPerlin extends NoiseGenerator {
    public final int[] p = new int[512];
    public double xCoord, yCoord, zCoord;
    public NoiseGeneratorPerlin() { this(new Random()); }
    public NoiseGeneratorPerlin(Random r) {
        xCoord = r.nextDouble() * 256.0; yCoord = r.nextDouble() * 256.0; zCoord = r.nextDouble() * 256.0;
        shuffle(p, r);
    }
    static void shuffle(int[] p, Random r) {
        for (int i = 0; i < 256; i++) p[i] = i;
        for (int i = 0; i < 256; i++) { int j = r.nextInt(256 - i) + i, t = p[i]; p[i] = p[j]; p[j] = t; p[i + 256] = p[i]; }
    }
    private static int floor(double v) { int i = (int) v; return v < i ? i - 1 : i; }
    private static double fade(double t) { return t * t * t * (t * (t * 6.0 - 15.0) + 10.0); }
    public final double lerp(double t, double a, double b) { return a + t * (b - a); }
    public final double grad(int h, double x, double y, double z) {
        h &= 15;
        double u = h < 8 ? x : y, v = h < 4 ? y : h == 12 || h == 14 ? x : z;
        return ((h & 1) == 0 ? u : -u) + ((h & 2) == 0 ? v : -v);
    }

    public final double method_1200(int h, double x, double z) {
        h &= 15;
        double u = (1 - ((h & 8) >> 3)) * x, v = h < 4 ? 0.0 : h == 12 || h == 14 ? x : z;
        return ((h & 1) == 0 ? u : -u) + ((h & 2) == 0 ? v : -v);
    }
    public double method_1204(double x, double y) { return generateNoise(x, y, 0.0); }
    public double generateNoise(double x, double y, double z) {
        x += xCoord; y += yCoord; z += zCoord;
        int xi = floor(x), yi = floor(y), zi = floor(z);
        x -= xi; y -= yi; z -= zi;
        double[] c = corners(xi & 255, yi & 255, zi & 255, x, y, z, fade(x));
        return lerp(fade(z), lerp(fade(y), c[0], c[1]), lerp(fade(y), c[2], c[3]));
    }
    private double[] corners(int xi, int yi, int zi, double x, double y, double z, double fx) {
        int a = p[xi] + yi, aa = p[a] + zi, ab = p[a + 1] + zi, b = p[xi + 1] + yi, ba = p[b] + zi, bb = p[b + 1] + zi;
        return new double[]{
            lerp(fx, grad(p[aa], x, y, z), grad(p[ba], x - 1.0, y, z)), lerp(fx, grad(p[ab], x, y - 1.0, z), grad(p[bb], x - 1.0, y - 1.0, z)),
            lerp(fx, grad(p[aa + 1], x, y, z - 1.0), grad(p[ba + 1], x - 1.0, y, z - 1.0)), lerp(fx, grad(p[ab + 1], x, y - 1.0, z - 1.0), grad(p[bb + 1], x - 1.0, y - 1.0, z - 1.0)) };
    }
    public void method_1202(double[] out, double x0, double y0, double z0, int nx, int ny, int nz, double sx, double sy, double sz, double amp) {
        double k = 1.0 / amp;
        double[] c = null;
        int n = 0, last = -1;
        for (int i = 0; i < nx; i++) {
            double x = (x0 + i) * sx + xCoord;
            int xi = floor(x); x -= xi; xi &= 255;
            double fx = fade(x);
            for (int j = 0; j < nz; j++) {
                double z = (z0 + j) * sz + zCoord;
                int zi = floor(z); z -= zi; zi &= 255;
                double fz = fade(z);
                if (ny == 1) {
                    int a = p[p[xi]] + zi, b = p[p[xi + 1]] + zi;
                    out[n++] += lerp(fz, lerp(fx, method_1200(p[a], x, z), grad(p[b], x - 1.0, 0.0, z)), lerp(fx, grad(p[a + 1], x, 0.0, z - 1.0), grad(p[b + 1], x - 1.0, 0.0, z - 1.0))) * k;
                    continue;
                }
                for (int h = 0; h < ny; h++) {
                    double y = (y0 + h) * sy + yCoord;
                    int yi = floor(y); y -= yi; yi &= 255;

                    if (h == 0 || yi != last) { last = yi; c = corners(xi, yi, zi, x, y, z, fx); }
                    double fy = fade(y);
                    out[n++] += lerp(fz, lerp(fy, c[0], c[1]), lerp(fy, c[2], c[3])) * k;
                }
            }
        }
    }
}
