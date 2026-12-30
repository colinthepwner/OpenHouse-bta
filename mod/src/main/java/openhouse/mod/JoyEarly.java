package openhouse.mod;

import org.lwjgl.glfw.GLFW;

public final class JoyEarly {
    private JoyEarly() { }

    static final boolean WIN = System.getProperty("os.name", "").toLowerCase().contains("win");
    static volatile int state;
    static Thread th;

    public static boolean hold() {
        if (!WIN || state == 2) return false;
        if (state == 0) start();
        return state != 2;
    }

    static synchronized void start() {
        if (state != 0) return;
        state = 1;
        th = new Thread(() -> {
            long t = System.nanoTime();
            try { GLFW.glfwJoystickPresent(0); } catch (Throwable ignored) { }
            state = 2;
            long ms = (System.nanoTime() - t) / 1_000_000;
            if (ms > 250) OpenHouseMod.LOG.info("gamepad lookup took " + ms + " ms, beside the loading instead of in it");
        }, "OpenHouse gamepads");
        th.setDaemon(true);
        th.start();
    }

    public static void finish() {
        Thread t = th;
        if (t == null || state != 1) return;
        try { t.join(15000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
}
