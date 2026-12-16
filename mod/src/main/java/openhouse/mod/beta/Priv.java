package openhouse.mod.beta;

import java.lang.invoke.CallSite;
import java.lang.invoke.ConstantCallSite;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

public final class Priv {
    private Priv() { }
    public static final int GET = 0, SET = 1, CALL = 2;

    public static CallSite bsm(MethodHandles.Lookup l, String name, MethodType t, String owner, int kind) throws ReflectiveOperationException {
        Class<?> c = Class.forName(owner, false, Priv.class.getClassLoader());
        MethodHandle h = kind == CALL ? method(c, name, t) : field(c, name, kind == SET);
        return new ConstantCallSite(h.asType(t));
    }
    public static void put(Class<?> c, String n, Object o, Object v) {
        try { java.lang.reflect.Field f = c.getDeclaredField(n); f.setAccessible(true); f.set(o, v); } catch (ReflectiveOperationException e) { Beta.log_once("can't set " + c.getSimpleName() + "." + n + ": " + e); }
    }

    static void in_bed(net.minecraft.core.entity.player.Player p, boolean on) { if (on && p.bedTilePos == null) p.bedTilePos = new net.minecraft.core.world.pos.TilePos(p); }
    public static MethodHandle field(Class<?> c, String n, boolean set) throws ReflectiveOperationException {
        for (Class<?> k = c; k != null; k = k.getSuperclass()) {
            Field f;
            try { f = k.getDeclaredField(n); } catch (NoSuchFieldException e) { continue; }
            MethodHandles.Lookup in = MethodHandles.privateLookupIn(k, MethodHandles.lookup());
            if (set && n.equals("sleeping")) return MethodHandles.foldArguments(in.unreflectSetter(f), MethodHandles.lookup().findStatic(Priv.class, "in_bed", MethodType.methodType(void.class, net.minecraft.core.entity.player.Player.class, boolean.class)));
            return set ? in.unreflectSetter(f) : in.unreflectGetter(f);
        }
        throw new NoSuchFieldException(c.getName() + "." + n);
    }

    static MethodHandle method(Class<?> c, String n, MethodType t) throws ReflectiveOperationException {
        for (Class<?> k = c; k != null; k = k.getSuperclass()) for (Method m : k.getDeclaredMethods()) {
            if (!m.getName().equals(n)) continue;
            boolean st = Modifier.isStatic(m.getModifiers());
            MethodType w = st ? t : t.dropParameterTypes(0, 1);
            if (!java.util.Arrays.equals(m.getParameterTypes(), w.parameterArray())) continue;
            return MethodHandles.privateLookupIn(k, MethodHandles.lookup()).unreflect(m);
        }
        throw new NoSuchMethodException(c.getName() + "." + n + t);
    }
}
