package openhouse.mod;

public final class FrameCache {
    private FrameCache() { }
    public static final boolean FRUSTUM_OFF = !openhouse.gate.Speed.on("frustumfast");
    public static final boolean RAIN_OFF = !openhouse.gate.Speed.on("rainfast");

    public static boolean in_cull;
    public static Object cull_cam;
    public static float cull_pt;
    public static boolean cam_read;
    public static double cx, cy, cz;
    public static long checked, wrong;

    public static Object[] renderers;
    public static boolean cols_ready;
    public static int col_x0, col_z0, col_w, col_d, col_s, col_ybase, col_ytop;
    public static volatile boolean grid_stale = true;
    public static Object[] grid_of;
    public static byte[] col_res = new byte[0];
    public static long col_checked, col_wrong, cols_ns, cols_builds, vis_calls, n_out, n_in, n_x;

    public static boolean visible(net.minecraft.client.render.culling.CameraFrustum f, org.joml.primitives.AABBdc bb, float pt, java.util.function.BooleanSupplier real) {
        if (FRUSTUM_OFF || !in_cull || pt != cull_pt || !DirtyFast.main() || !(cull_cam instanceof net.minecraft.client.render.camera.ICamera))
            return real.getAsBoolean();
        vis_calls++;
        if (!(Boolean) net.minecraft.client.option.GameSettings.FRUSTUM_CULLING.value) return true;
        if (!cam_read) {
            net.minecraft.client.render.camera.ICamera c = (net.minecraft.client.render.camera.ICamera) cull_cam;
            cx = c.getX(pt); cy = c.getY(pt); cz = c.getZ(pt); cam_read = true;
        }
        if (!cols_ready) columns();
        boolean v;
        int r = 0;
        int ix = ((int) Math.floor(bb.minX() + 6.0) >> 4) - col_x0, iz = ((int) Math.floor(bb.minZ() + 6.0) >> 4) - col_z0;
        int sl = ((int) Math.floor(bb.minY() + 6.0) - col_ybase) >> 6;
        if (ix >= 0 && iz >= 0 && ix < col_w && iz < col_d && sl >= 0 && sl < col_s) r = col_res[(sl * col_d + iz) * col_w + ix];
        if (r != 0) v = r == 2;
        else v = net.minecraft.client.render.culling.CameraFrustum.getFrustum().testAab(
                (float) (bb.minX() - cx), (float) (bb.minY() - cy), (float) (bb.minZ() - cz),
                (float) (bb.maxX() - cx), (float) (bb.maxY() - cy), (float) (bb.maxZ() - cz));
        if (DirtyFast.CHECK) {
            boolean b = real.getAsBoolean();
            if (r != 0) { col_checked++; if (b != v) col_wrong++; } else { checked++; if (b != v) wrong++; }
            return b;
        }
        return v;
    }

    static void columns() {
        long t0 = System.nanoTime();
        cols_ready = true;
        try {
            if (grid_stale || renderers != grid_of) {
                grid_stale = false;
                grid_of = renderers;
                int x0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, z1 = Integer.MIN_VALUE, y0 = Integer.MAX_VALUE, y1 = Integer.MIN_VALUE;
                for (Object o : renderers) {
                    net.minecraft.core.world.pos.TilePos p = ((CaveCull.Node) o).openhouse$pos();
                    int a = p.x >> 4, b = p.z >> 4;
                    if (a < x0) x0 = a; if (a > x1) x1 = a; if (b < z0) z0 = b; if (b > z1) z1 = b;
                    if (p.y < y0) y0 = p.y; if (p.y > y1) y1 = p.y;
                }
                col_x0 = x0; col_z0 = z0; col_w = x1 - x0 + 1; col_d = z1 - z0 + 1;
                col_ybase = y0; col_ytop = y1; col_s = ((y1 - y0) >> 6) + 1;
            }
            int x0 = col_x0, z0 = col_z0, w = col_w, d = col_d, sn = col_s, y0 = col_ybase, y1 = col_ytop;
            if (w <= 0 || d <= 0 || (long) w * d * sn > 2_000_000) { col_w = 0; grid_stale = true; return; }
            if (col_res.length < w * d * sn) col_res = new byte[w * d * sn];
            org.joml.FrustumIntersection f = net.minecraft.client.render.culling.CameraFrustum.getFrustum();
            for (int sl = 0; sl < sn; sl++) {
                int sy0 = y0 + (sl << 6), sy1 = Math.min(y1, sy0 + 48);
                for (int gz = 0; gz < d; gz += 4) for (int gx = 0; gx < w; gx += 4) {
                    int gx1 = Math.min(w - 1, gx + 3), gz1 = Math.min(d - 1, gz + 3);
                    int r = box(f, x0 + gx, x0 + gx1, sy0, sy1, z0 + gz, z0 + gz1);
                    for (int iz = gz; iz <= gz1; iz++) for (int ix = gx; ix <= gx1; ix++) {
                        int rr = r != org.joml.FrustumIntersection.INTERSECT ? r : box(f, x0 + ix, x0 + ix, sy0, sy1, z0 + iz, z0 + iz);

                        col_res[(sl * d + iz) * w + ix] = (byte) (rr >= 0 ? 1 : rr == org.joml.FrustumIntersection.INSIDE ? 2 : 0);
                        if (rr >= 0) n_out++; else if (rr == org.joml.FrustumIntersection.INSIDE) n_in++; else n_x++;
                    }
                }
            }
        } finally { cols_ns += System.nanoTime() - t0; cols_builds++; }
    }

    static int box(org.joml.FrustumIntersection f, int ca, int cb, int ya, int yb, int za, int zb) {
        double bx0 = (double) ((float) (ca << 4) - 6.0F), bx1 = (double) ((float) ((cb << 4) + 16) + 6.0F);
        double by0 = (double) ((float) ya - 6.0F), by1 = (double) ((float) (yb + 16) + 6.0F);
        double bz0 = (double) ((float) (za << 4) - 6.0F), bz1 = (double) ((float) ((zb << 4) + 16) + 6.0F);
        return f.intersectAab((float) (bx0 - cx), (float) (by0 - cy), (float) (bz0 - cz), (float) (bx1 - cx), (float) (by1 - cy), (float) (bz1 - cz));
    }

    static final int[] col_x = new int[4096], col_z = new int[4096], col_y = new int[4096], col_tick = new int[4096];
    static final Object[] col_world = new Object[4096];
    static { java.util.Arrays.fill(col_tick, Integer.MIN_VALUE); }

    public static int top(Object world, int tick, int x, int z) {
        int i = (x & 63) | (z & 63) << 6;
        if (col_tick[i] == tick && col_x[i] == x && col_z[i] == z && col_world[i] == world) return col_y[i];
        return Integer.MIN_VALUE;
    }
    public static void put(Object world, int tick, int x, int z, int y) {
        int i = (x & 63) | (z & 63) << 6;
        col_world[i] = world; col_tick[i] = tick; col_x[i] = x; col_z[i] = z; col_y[i] = y;
    }
}
