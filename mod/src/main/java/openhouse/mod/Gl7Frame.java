package openhouse.mod;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

public final class Gl7Frame {
    private Gl7Frame() { }
    private static MethodHandle mh;
    private static boolean looked;

    public static void frame() {
        if (!looked) {
            looked = true;
            try { mh = MethodHandles.publicLookup().findStatic(Class.forName("openhouse.v8.Gl"), "frame", MethodType.methodType(void.class)); }
            catch (ReflectiveOperationException | LinkageError e) { mh = null; }
        }
        if (mh == null) return;
        try { mh.invoke(); } catch (Throwable t) { mh = null; }
    }
}
