package openhouse.mod.beta.game;

import net.minecraft.core.world.World;
import openhouse.mod.beta.SWorld;

import java.util.Random;

public class WorldGenBigTree extends WorldGenerator {
    public Random rnd = new Random();
    public World worldObj;
    public int[] basePos = { 0, 0, 0 };

    public int full, max = 12, ball = 4, trunk;
    public double wide = 1.0, dense = 1.0;

    @Override public void method_1143(double h, double spread, double leaves) {
        max = (int) (h * 12.0);
        if (h > 0.5) ball = 5;
        wide = spread; dense = leaves;
    }
    @Override public boolean generate(World w, Random r, int x, int y, int z) {
        worldObj = w;
        rnd.setSeed(r.nextLong());
        basePos = new int[]{ x, y, z };
        if (full == 0) full = 5 + rnd.nextInt(max);
        int under = SWorld.getBlockId(w, x, y - 1, z);
        if (under != Block.grass.blockID && under != Block.dirt.blockID) return false;
        int free = hit(basePos, new int[]{ x, y + full - 1, z });
        if (free != -1) { if (free < 6) return false; full = free; }
        trunk = Math.min((int) (full * 0.618), full - 1);
        java.util.List<int[]> balls = balls(x, y, z);
        for (int[] b : balls) for (int i = 0; i < ball; i++) disc(b[0], b[1] + i, b[2], i == 0 || i == ball - 1 ? 2.0F : 3.0F);
        line(basePos, new int[]{ x, y + trunk, z });
        for (int[] b : balls) if (b[3] - y >= full * 0.2) line(new int[]{ x, b[3], z }, b);
        return true;
    }

    private java.util.List<int[]> balls(int x, int y, int z) {
        java.util.List<int[]> out = new java.util.ArrayList<>();
        int n = Math.max((int) (1.382 + Math.pow(dense * full / 13.0, 2.0)), 1), top = y + trunk;
        out.add(new int[]{ x, y + full - ball, z, top });
        for (int up = full - ball - 1, by = y + full - ball - 1; up + 1 >= 0; up--, by--) {
            float rad = spread(up + 1);
            if (rad < 0.0F) continue;
            for (int i = 0; i < n; i++) {
                double d = wide * rad * (rnd.nextFloat() + 0.328), a = rnd.nextFloat() * 2.0 * 3.14159;
                int bx = (int) Math.floor(d * Math.sin(a) + x + 0.5), bz = (int) Math.floor(d * Math.cos(a) + z + 0.5);
                if (hit(new int[]{ bx, by, bz }, new int[]{ bx, by + ball, bz }) != -1) continue;
                double drop = Math.sqrt((x - bx) * (double) (x - bx) + (z - bz) * (double) (z - bz)) * 0.381;
                int from = by - drop > top ? top : (int) (by - drop);
                if (hit(new int[]{ x, from, z }, new int[]{ bx, by, bz }) == -1) out.add(new int[]{ bx, by, bz, from });
            }
        }
        return out;
    }
    private float spread(int up) {
        if (up < (float) full * 0.3) return -1.618F;
        float half = full / 2.0F, d = half - up;
        return d == 0.0F ? half * 0.5F : Math.abs(d) >= half ? 0.0F : (float) Math.sqrt(half * half - d * d) * 0.5F;
    }
    private void disc(int x, int y, int z, float rad) {
        int n = (int) (rad + 0.618);
        for (int a = -n; a <= n; a++) for (int c = -n; c <= n; c++) {
            if (Math.sqrt(Math.pow(Math.abs(a) + 0.5, 2.0) + Math.pow(Math.abs(c) + 0.5, 2.0)) > rad) continue;
            if (Trunks.air(worldObj, x + a, y, z + c)) SWorld.setBlock(worldObj, x + a, y, z + c, Block.leaves.blockID);
        }
    }
    private static int long_axis(int[] a, int[] b) {
        int m = 0;
        for (int i = 1; i < 3; i++) if (Math.abs(b[i] - a[i]) > Math.abs(b[m] - a[m])) m = i;
        return m;
    }
    private static int[] step(int[] a, int[] b, int m, int i, double off) {
        int[] p = new int[3];
        for (int k = 0; k < 3; k++) p[k] = k == m ? a[k] + i : (int) Math.floor(a[k] + i * ((b[k] - a[k]) / (double) (b[m] - a[m])) + off);
        return p;
    }
    private void line(int[] a, int[] b) {
        int m = long_axis(a, b), n = b[m] - a[m], s = n > 0 ? 1 : -1;
        if (n == 0) return;
        for (int i = 0; i != n + s; i += s) { int[] p = step(a, b, m, i, 0.5); SWorld.setBlock(worldObj, p[0], p[1], p[2], Block.wood.blockID); }
    }

    private int hit(int[] a, int[] b) {
        int m = long_axis(a, b), n = b[m] - a[m], s = n > 0 ? 1 : -1;
        if (n == 0) return -1;
        for (int i = 0; i != n + s; i += s) { int[] p = step(a, b, m, i, 0.0); if (!Trunks.air(worldObj, p[0], p[1], p[2])) return Math.abs(i); }
        return -1;
    }
}
