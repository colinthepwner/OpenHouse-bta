package openhouse.mod;

public final class DirtyFast {
    private DirtyFast() { }
    public static final boolean OFF = !openhouse.gate.Speed.on("dirtyfast");
    public static int frame = 1;

    public static final boolean CHECK = Boolean.getBoolean("openhouse.dirtyfast.check");
    public static long checked, wrong;
    public static Object camera;

    public interface Cached {
        float openhouse$dist();
        void openhouse$dist(float d);
        int openhouse$frame();
        void openhouse$frame(int f);
    }

    public static boolean inside;
    public static double cx, cy, cz;
    public static int cam_frame;
    public static long cam_checked, cam_wrong;

    static double last_x = Double.NaN, last_y, last_z;
    static Object last_cam;

    public static int layout, last_layout;
    public static void begin(Object cam) {
        camera = cam;
        inside = true;
        double x, y, z;
        try {
            net.minecraft.client.render.camera.ICamera c = (net.minecraft.client.render.camera.ICamera) cam;
            x = c.getX(1.0F); y = c.getY(1.0F); z = c.getZ(1.0F);
        } catch (Throwable t) { x = Double.NaN; y = z = 0; }
        if (cam == last_cam && x == last_x && y == last_y && z == last_z && layout == last_layout) return;
        last_layout = layout;
        last_cam = cam; last_x = x; last_y = y; last_z = z;
        if (++frame == 0) frame = 1;
    }
    public static void end() { inside = false; }

    public static final boolean NOSPIN = openhouse.gate.Speed.on("nospin");
    public static int built, spin_frame;
    public static long spins_cut;
    static Thread main_thread;
    public static boolean main() {
        Thread t = Thread.currentThread();
        if (main_thread == null) main_thread = t;
        return t == main_thread;
    }
}
