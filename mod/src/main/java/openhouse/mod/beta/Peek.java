package openhouse.mod.beta;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

public final class Peek {
    private Peek() { }
    private static final sun.misc.Unsafe U;
    static {
        try { Field f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe"); f.setAccessible(true); U = (sun.misc.Unsafe) f.get(null); }
        catch (ReflectiveOperationException e) { throw new ExceptionInInitializerError(e); }
    }

    static boolean put(Field f, Object v) {
        if (f.getType().isPrimitive()) return false;
        U.putObjectVolatile(U.staticFieldBase(f), U.staticFieldOffset(f), v);
        return true;
    }
    public static <T> T blank(Class<? extends T> c, Object like) {
        try {
            T o = c.cast(U.allocateInstance(c));
            for (Class<?> k = like.getClass(); k != null && k != Object.class; k = k.getSuperclass()) {
                if (!k.isInstance(o)) continue;
                for (Field f : k.getDeclaredFields()) {
                    if (Modifier.isStatic(f.getModifiers())) continue;
                    f.setAccessible(true);
                    f.set(o, f.get(like));
                }
            }
            return o;
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }
}
