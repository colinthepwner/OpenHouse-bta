package openhouse.mod.lod;

public final class Lod {
    private Lod() { }

    public static final boolean ENABLED = false;

    static final boolean RUNTIME_OFF = !openhouse.gate.Speed.on("lod");
    public static boolean on() { return ENABLED && !RUNTIME_OFF && !dead; }

    public static volatile boolean dead;
    public static void broke(Throwable t) {
        if (dead) return;
        dead = true;
        in_use = false;
        org.slf4j.LoggerFactory.getLogger("OpenHouse").warn("far-detail switched off for this run: {}", t.toString(), t);
    }

    static final double PX_NEAR = 6.0, MIN_NEAR = 96.0, BAND_FRAC = 0.25;
    public static double near = 1e9, far = 1e9;
    public static boolean in_use;

    public static double cx, cy, cz;

    public static void frame(double x, double y, double z, int render_distance_chunks, boolean shader_ok, double proj_y, int height_px) {
        cx = x; cy = y; cz = z;
        double view = render_distance_chunks * 16.0;
        double px_near = proj_y > 0 && height_px > 0 ? proj_y * height_px * 0.5 / PX_NEAR : MIN_NEAR;
        near = Math.max(MIN_NEAR, px_near);
        far = near * (1.0 + BAND_FRAC);
        in_use = on() && shader_ok && near < view - 16.0;
    }

    public static double dmin(int x0, int y0, int z0) {
        double dx = Math.max(0, Math.max(x0 - cx, cx - (x0 + 16))), dy = Math.max(0, Math.max(y0 - cy, cy - (y0 + 16))), dz = Math.max(0, Math.max(z0 - cz, cz - (z0 + 16)));
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
    public static double dmax(int x0, int y0, int z0) {
        double dx = Math.max(Math.abs(x0 - cx), Math.abs(x0 + 16 - cx)), dy = Math.max(Math.abs(y0 - cy), Math.abs(y0 + 16 - cy)), dz = Math.max(Math.abs(z0 - cz), Math.abs(z0 + 16 - cz));
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    public static final int NORMAL = 0, DEEP = 1;
    public static int mode = NORMAL;

    public static long split_ns, split_calls;

    public static final String SHOW = System.getProperty("openhouse.lod.show", "");
}
