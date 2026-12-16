package openhouse.mod.beta;

import openhouse.vt.BetaIn;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

public final class Look {

    public static java.security.ProtectionDomain getProtectionDomain(Class<?> c) {
        java.security.ProtectionDomain d = c.getProtectionDomain();
        try {
            java.nio.file.Path game = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().toAbsolutePath().normalize();
            java.net.URL u = d == null || d.getCodeSource() == null ? null : d.getCodeSource().getLocation();
            java.nio.file.Path jar = u == null ? null : java.nio.file.Path.of(u.toURI()).toAbsolutePath().normalize();
            if (jar != null && jar.getParent().equals(game.resolve("mods"))) return d;
            u = game.resolve("mods").resolve(jar == null ? "mod.jar" : jar.getFileName().toString()).toUri().toURL();
            return new java.security.ProtectionDomain(new java.security.CodeSource(u, (java.security.cert.Certificate[]) null), null);
        } catch (Exception e) { return d; }
    }
    public static Method getDeclaredMethod(Class<?> c, String n, Class<?>... a) throws NoSuchMethodException { return method(c, n, a, true); }
    public static Method getMethod(Class<?> c, String n, Class<?>... a) throws NoSuchMethodException { return method(c, n, a, false); }
    public static Field getDeclaredField(Class<?> c, String n) throws NoSuchFieldException {

        if (c == Field.class && n.equals("modifiers")) return Look.class.getDeclaredField("gone_bits");
        return field(c, n, true);
    }
    public static Field getField(Class<?> c, String n) throws NoSuchFieldException { return field(c, n, false); }

    public static int gone_bits;
    public static Object gone;
    public static Field[] getDeclaredFields(Class<?> c) {
        Field[] all = c.getDeclaredFields();
        if (!games(c) || Names.nth(c, 0) == null) return all;
        java.util.LinkedHashSet<Field> l = new java.util.LinkedHashSet<>();
        List<Field> r = new ArrayList<>();
        for (int i = 0; Names.nth(c, i) != null; i++) {
            Field f;
            try { f = beta(c, i); l.add(f); } catch (NoSuchFieldException e) { try { f = Look.class.getDeclaredField("gone"); } catch (NoSuchFieldException no) { throw new IllegalStateException(no); } }
            r.add(f);
        }
        for (Field f : all) if (!l.contains(f)) r.add(f);
        return r.toArray(new Field[0]);
    }

    public static Field beta(Class<?> c, int i) throws NoSuchFieldException {
        String n = Names.nth(c, i), here = n == null ? null : Names.field(c, n);
        if (here == null) throw new NoSuchFieldException(c.getName() + "#" + i);
        for (Class<?> k = c; k != null && k != Object.class; k = k.getSuperclass()) try { return k.getDeclaredField(here); } catch (NoSuchFieldException ignored) { }
        throw new NoSuchFieldException(c.getName() + "." + here);
    }
    public static Object get(Field f, Object o) throws IllegalAccessException { open(f); return f.get(whose(f, o)); }
    public static void set(Field f, Object o, Object v) throws IllegalAccessException {
        open(f);
        Class<?> t = f.getType();
        if (v != null && !t.isPrimitive() && !t.isInstance(v)) v = other(t, v);
        try { f.set(whose(f, o), v); }
        catch (IllegalAccessException e) { if (!java.lang.reflect.Modifier.isStatic(f.getModifiers()) || !Peek.put(f, v)) throw e; }
    }

    private static void open(Field f) { try { f.setAccessible(true); } catch (RuntimeException ignored) { } }

    private static Object whose(Field f, Object o) { return o == null || f.getDeclaringClass().isInstance(o) ? o : other(f.getDeclaringClass(), o); }
    private static Object other(Class<?> t, Object o) {
        Object v = o instanceof net.minecraft.core.item.Item && openhouse.mod.beta.game.Item.class.isAssignableFrom(t) ? SItem.view((net.minecraft.core.item.Item) o) : openhouse.mod.beta.jar.JarRun.beta(o);
        if (!t.isInstance(v)) v = openhouse.mod.beta.jar.JarRun.bta(o);
        return t.isInstance(v) ? v : o;
    }

    static boolean games(Class<?> c) { return c.getName().startsWith("net.minecraft.") || c.getName().startsWith(Beta.GAME); }

    static final String HUB = "openhouse/mod/beta";
    static String asked(Class<?> c) { return c.getName().replace(Beta.HERE, HUB).replace('.', '/'); }
    static Method method(Class<?> c, String n, Class<?>[] a, boolean own) throws NoSuchMethodException {
        try { return own ? c.getDeclaredMethod(n, a) : c.getMethod(n, a); } catch (NoSuchMethodException e) { if (!games(c)) throw e; }
        for (String[] t : BetaIn.called(asked(c), n, true))
            for (Class<?> k : places(c, t[0])) try { return k.getDeclaredMethod(t[1], a); } catch (NoSuchMethodException ignored) { }
        for (Class<?> k = c; k != null && k != Object.class; k = k.getSuperclass()) for (String[] t : BetaIn.stand_ins(k.getName().replace('.', '/'), n)) {
            Class<?>[] with = new Class<?>[a.length + 1];
            with[0] = k; System.arraycopy(a, 0, with, 1, a.length);
            try { return Class.forName(t[0].replace('/', '.'), false, Look.class.getClassLoader()).getMethod(t[1], with); } catch (ReflectiveOperationException | LinkageError ignored) { }
        }
        throw new NoSuchMethodException(c.getName() + "." + n);
    }

    public static Object invoke(Method m, Object o, Object... a) throws IllegalAccessException, java.lang.reflect.InvocationTargetException {
        Class<?>[] p = m.getParameterTypes();
        int n = a == null ? 0 : a.length;
        boolean in = o != null && java.lang.reflect.Modifier.isStatic(m.getModifiers()) && m.getDeclaringClass().getName().startsWith(Beta.HERE + ".") && p.length == n + 1 && p[0].isInstance(o);
        if (!in) { try { m.setAccessible(true); } catch (RuntimeException ignored) { } return m.invoke(o, a); }
        Class<?>[] own = java.util.Arrays.copyOfRange(p, 1, p.length);
        for (Class<?> k = o.getClass(); k != null && k != Object.class; k = k.getSuperclass()) {
            Method v;
            try { v = k.getDeclaredMethod(m.getName(), own); } catch (NoSuchMethodException e) { continue; }
            v.setAccessible(true);
            return v.invoke(o, a);
        }
        Object[] with = new Object[n + 1];
        with[0] = o;
        if (n > 0) System.arraycopy(a, 0, with, 1, n);
        return m.invoke(null, with);
    }
    static Field field(Class<?> c, String n, boolean own) throws NoSuchFieldException {
        try { return own ? c.getDeclaredField(n) : c.getField(n); } catch (NoSuchFieldException e) { if (!games(c)) throw e; }
        for (String[] t : BetaIn.called(asked(c), n, false))
            for (Class<?> k : places(c, t[0])) try { return k.getDeclaredField(t[1]); } catch (NoSuchFieldException ignored) { }
        throw new NoSuchFieldException(c.getName() + "." + n);
    }

    static List<Class<?>> places(Class<?> c, String more) {
        List<Class<?>> l = new ArrayList<>();
        for (Class<?> k = c; k != null && k != Object.class; k = k.getSuperclass()) l.add(k);
        if (more != null) try { Class<?> k = Class.forName(more.replace(HUB, Beta.HERE.replace('.', '/')).replace('/', '.'), false, c.getClassLoader()); if (c.isAssignableFrom(k)) l.add(k); } catch (ClassNotFoundException | LinkageError ignored) { }
        return l;
    }
    private Look() { }
}
