package openhouse.mod.beta.game;

import java.util.Random;

public class NoiseGenerator2 {
    public static final int[][] DIR = { { 1, 1 }, { -1, 1 }, { 1, -1 }, { -1, -1 }, { 1, 0 }, { -1, 0 }, { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 }, { 0, 1 }, { 0, -1 } };
    public static final double SK = 0.5 * (Math.sqrt(3.0) - 1.0), UN = (3.0 - Math.sqrt(3.0)) / 6.0;
    public final int[] p = new int[512];
    public double field_2166, field_2167, field_2168;
    public NoiseGenerator2() { this(new Random()); }
    public NoiseGenerator2(Random r) {
        field_2166 = r.nextDouble() * 256.0; field_2167 = r.nextDouble() * 256.0; field_2168 = r.nextDouble() * 256.0;
        NoiseGeneratorPerlin.shuffle(p, r);
    }
    private static int wrap(double v) { return v > 0.0 ? (int) v : (int) v - 1; }
    private static double corner(int g, double x, double y) {
        double t = 0.5 - x * x - y * y;
        if (t < 0.0) return 0.0;
        t *= t;
        return t * t * (DIR[g][0] * x + DIR[g][1] * y);
    }
    public void method_1759(double[] out, double x0, double y0, int nx, int ny, double sx, double sy, double amp) {
        int n = 0;
        for (int i = 0; i < nx; i++) {
            double x = (x0 + i) * sx + field_2166;
            for (int j = 0; j < ny; j++) {
                double y = (y0 + j) * sy + field_2167, s = (x + y) * SK;
                int a = wrap(x + s), b = wrap(y + s);
                double t = (a + b) * UN, x1 = x - (a - t), y1 = y - (b - t);
                int da = x1 > y1 ? 1 : 0, db = 1 - da;
                a &= 255; b &= 255;
                double v = corner(p[a + p[b]] % 12, x1, y1) + corner(p[a + da + p[b + db]] % 12, x1 - da + UN, y1 - db + UN) + corner(p[a + 1 + p[b + 1]] % 12, x1 - 1.0 + 2.0 * UN, y1 - 1.0 + 2.0 * UN);
                out[n++] += 70.0 * v * amp;
            }
        }
    }
}
