package openhouse.mod;

import java.util.function.BooleanSupplier;

public final class QuickWait {
    private QuickWait() { }
    static final boolean OFF = !openhouse.gate.Speed.on("quickwait");

    public static boolean wait(long ms, BooleanSupplier done) {
        if (OFF) return false;
        long end = System.nanoTime() + ms * 1_000_000L;
        try {
            while (!done.getAsBoolean()) {
                long left = end - System.nanoTime();
                if (left <= 0) break;
                Thread.sleep(Math.min(5, Math.max(1, left / 1_000_000L)));
            }
        } catch (InterruptedException e) {

        } catch (Throwable e) {
            return false;
        }
        return true;
    }

    static java.lang.reflect.Field cmd_thread;
    static java.lang.reflect.Method inited, alive;
    public static Thread sound_thread(Object ss) {
        try {
            if (cmd_thread == null) { cmd_thread = Class.forName("paulscode.sound.SoundSystem", false, ss.getClass().getClassLoader()).getDeclaredField("commandThread"); cmd_thread.setAccessible(true); }
            return (Thread) cmd_thread.get(ss);
        } catch (Throwable e) { return null; }
    }
    public static boolean sound_up(Object ss) {
        try {
            if (inited == null) inited = Class.forName("paulscode.sound.SoundSystem", false, ss.getClass().getClassLoader()).getMethod("initialized");
            return (Boolean) inited.invoke(null);
        } catch (Throwable e) { return true; }
    }
    public static boolean sound_alive(Thread t) {
        try {
            if (alive == null) alive = Class.forName("paulscode.sound.SimpleThread", false, t.getClass().getClassLoader()).getMethod("alive");
            return (Boolean) alive.invoke(t);
        } catch (Throwable e) { return t.isAlive(); }
    }
}
