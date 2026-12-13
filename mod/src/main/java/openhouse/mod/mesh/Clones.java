package openhouse.mod.mesh;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.RecordComponent;
import java.security.CodeSource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.render.LightingCache;
import net.minecraft.client.render.block.color.BlockColorDispatcher;
import net.minecraft.client.render.block.model.BlockModel;
import net.minecraft.client.render.block.model.BlockModelDispatcher;
import net.minecraft.client.render.block.model.RenderBlocks;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.BlockLogic;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.util.phys.Vec3;
import net.minecraft.core.world.pos.TilePos;
import org.joml.Vector2f;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.joml.primitives.AABBd;

final class Clones {
    private Clones() { }

    static final sun.misc.Unsafe U;
    static {
        sun.misc.Unsafe u = null;
        try { Field f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe"); f.setAccessible(true); u = (sun.misc.Unsafe) f.get(null); } catch (Throwable t) { }
        U = u;
    }

    static CodeSource game_src;
    static final Map<Class<?>, Boolean> clean = new java.util.concurrent.ConcurrentHashMap<>();

    static boolean clean(Class<?> c) {
        Boolean b = clean.get(c);
        if (b != null) return b;
        boolean ok = true;
        for (Class<?> k = c; k != null && k != Object.class && ok; k = k.getSuperclass()) {
            if (k.isArray()) { ok = clean(k.getComponentType()) || k.getComponentType().isPrimitive(); break; }
            String n = k.getName();
            if (n.startsWith("java.")) break;
            if (!(n.startsWith("net.minecraft.") || n.startsWith("org.useless.dragonfly."))) { ok = false; break; }
            CodeSource cs = k.getProtectionDomain() == null ? null : k.getProtectionDomain().getCodeSource();
            if (game_src != null && cs != null && !same(cs, game_src)) { ok = false; break; }
            String w = MeshPlugin.watched.get(n);
            if (w != null) { if (!w.isEmpty()) { last_foreign = n + ": " + w; ok = false; } }
            else if (foreign_mixin(k)) ok = false;

            if (MeshPlugin.TARGETS.contains(n) && !MeshPlugin.done.contains(n)) { last_foreign = "not rewritten " + n; ok = false; }
        }
        clean.put(c, ok);
        return ok;
    }
    static boolean same(CodeSource a, CodeSource b) {
        return a.getLocation() == null ? b.getLocation() == null : a.getLocation().equals(b.getLocation());
    }

    static String last_foreign;
    static boolean foreign_mixin(Class<?> k) {
        java.util.Set<String> own = null;
        try {
            for (java.lang.reflect.Method m : k.getDeclaredMethods())
                for (java.lang.annotation.Annotation a : m.getAnnotations())
                    if (a.annotationType().getName().equals("org.spongepowered.asm.mixin.transformer.meta.MixinMerged")) {
                        java.lang.reflect.Method g = a.annotationType().getMethod("mixin");
                        g.setAccessible(true);
                        String mix = (String) g.invoke(a);
                        if (mix != null && mix.startsWith("openhouse.")) continue;

                        if (m.getName().indexOf('$') < 0 || m.getName().contains("$md$")) {
                            if (own == null) own = own_methods(k);
                            if (own != null && !own.contains(m.getName() + org.objectweb.asm.Type.getMethodDescriptor(m))) continue;
                        }
                        last_foreign = mix + " in " + k.getName() + "." + m.getName();
                        return true;
                    }
        } catch (Throwable t) { last_foreign = t + " on " + k.getName(); return true; }
        return false;
    }

    static java.util.Set<String> own_methods(Class<?> k) {
        ClassLoader cl = k.getClassLoader();
        if (cl == null) return null;
        try (java.io.InputStream in = cl.getResourceAsStream(k.getName().replace('.', '/') + ".class")) {
            if (in == null) return null;
            java.util.Set<String> s = new java.util.HashSet<>();
            new org.objectweb.asm.ClassReader(in.readAllBytes()).accept(new org.objectweb.asm.ClassVisitor(org.objectweb.asm.Opcodes.ASM9) {
                @Override public org.objectweb.asm.MethodVisitor visitMethod(int acc, String name, String desc, String sig, String[] ex) { s.add(name + desc); return null; }
            }, org.objectweb.asm.ClassReader.SKIP_CODE);
            return s;
        } catch (Throwable t) { return null; }
    }

    static boolean model_ish(Class<?> c) {
        String n = c.getName();
        return n.startsWith("net.minecraft.client.render.block.model.") || n.startsWith("org.useless.dragonfly.models.");
    }

    static final class Set {
        final BlockModel<?>[] models;
        final Object[] orig;
        int epoch;
        final boolean[] tried;
        boolean[] safe;
        final IdentityHashMap<Object, Object> memo = new IdentityHashMap<>();
        Set(int n) { models = new BlockModel<?>[n]; orig = new Object[n]; tried = new boolean[n]; }
    }

    static boolean[] safe_ids(int n) {
        boolean[] s = new boolean[n];
        for (int id = 0; id < n; id++) s[id] = safe_block(Blocks.getBlock(id));
        return s;
    }
    static boolean safe_block(Block<?> b) {
        try {
            BlockLogic l = b.getLogic();
            if (l == null || !clean(l.getClass())) return false;
            Object m = BlockModelDispatcher.getInstance().getDispatch(b);
            if (m == null || !clean(m.getClass())) return false;
            Object col = BlockColorDispatcher.getInstance().getDispatch(b);
            return col == null || clean(col.getClass()) || col instanceof net.minecraft.client.render.block.color.BlockColor;
        } catch (Throwable t) { return false; }
    }

    static Object paint_of(Block<?> b) {
        try {
            Object col = BlockColorDispatcher.getInstance().getDispatch(b);
            return col instanceof net.minecraft.client.render.block.color.BlockColor && !clean(col.getClass()) ? col : null;
        } catch (Throwable t) { return null; }
    }

    static Object[] origs(int n) {
        Object[] o = new Object[n];
        for (int id = 0; id < n; id++) o[id] = BlockModelDispatcher.getInstance().getDispatch(Blocks.getBlock(id));
        return o;
    }

    static Set build(Object[] orig, boolean[] safe) {
        Set s = new Set(orig.length);
        System.arraycopy(orig, 0, s.orig, 0, orig.length);
        s.safe = safe;
        return s;
    }
    static BlockModel<?> model(Set s, int id) throws Exception {
        if (id >= s.models.length) return null;
        BlockModel<?> m = s.models[id];
        if (m != null || s.tried[id]) return m;
        s.tried[id] = true;
        Object o = s.orig[id];
        if (!s.safe[id] || o == null) return null;
        boolean[] dirty = { false };
        Object c = deep(o, s.memo, dirty);
        if (!dirty[0]) s.models[id] = m = (BlockModel<?>) c;
        return m;
    }

    static Object deep(Object o, IdentityHashMap<Object, Object> memo, boolean[] dirty) throws Exception {
        if (o == null) return null;
        Object got = memo.get(o);
        if (got != null) return got;
        Class<?> c = o.getClass();
        Object r = scratch(o);
        if (r != null) { memo.put(o, r); return r; }
        if (c.isArray()) {
            Class<?> ct = c.getComponentType();
            if (ct.isPrimitive()) { r = copy_prim(o); memo.put(o, r); return r; }
            Object[] a = (Object[]) o;
            boolean any = false;
            for (Object e : a) if (e != null && (model_ish(e.getClass()) || scratch_type(e.getClass()))) { any = true; break; }
            if (!any) return o;
            Object[] b = (Object[]) java.lang.reflect.Array.newInstance(ct, a.length);
            memo.put(o, b);
            for (int i = 0; i < a.length; i++) b[i] = deep(a[i], memo, dirty);
            return b;
        }
        if (!model_ish(c)) return o;
        if (!clean(c)) dirty[0] = true;
        if (c.isRecord()) {
            RecordComponent[] rc = c.getRecordComponents();
            Object[] args = new Object[rc.length];
            Class<?>[] types = new Class<?>[rc.length];
            for (int i = 0; i < rc.length; i++) {
                java.lang.reflect.Method acc = rc[i].getAccessor();
                acc.setAccessible(true);
                args[i] = deep(acc.invoke(o), memo, dirty);
                types[i] = rc[i].getType();
            }
            java.lang.reflect.Constructor<?> k = c.getDeclaredConstructor(types);
            k.setAccessible(true);
            r = k.newInstance(args);
            memo.put(o, r);
            return r;
        }
        r = U.allocateInstance(c);
        memo.put(o, r);
        for (Class<?> k = c; k != null && k != Object.class; k = k.getSuperclass())
            for (Field f : fields(k)) {
                Object v = f.get(o);
                if (!f.getType().isPrimitive()) v = deep(v, memo, dirty);
                f.set(r, v);
            }
        return r;
    }

    static final Map<Class<?>, List<Field>> field_cache = new java.util.concurrent.ConcurrentHashMap<>();
    static List<Field> fields(Class<?> k) {
        List<Field> l = field_cache.get(k);
        if (l != null) return l;
        l = new ArrayList<>();
        for (Field f : k.getDeclaredFields()) {
            if (Modifier.isStatic(f.getModifiers())) continue;
            f.setAccessible(true);
            l.add(f);
        }
        field_cache.put(k, l);
        return l;
    }

    static boolean scratch_type(Class<?> c) {
        return c == TilePos.class || c == Vector3d.class || c == Vector3f.class || c == Vector2f.class || c == AABBd.class
                || c == Random.class || c == LightingCache.class || c == RenderBlocks.class || c == Vec3.class;
    }

    static Object scratch(Object o) {
        Class<?> c = o.getClass();
        if (c == TilePos.class) { TilePos p = (TilePos) o; return new TilePos(p.x, p.y, p.z); }
        if (c == Vector3d.class) return new Vector3d((Vector3d) o);
        if (c == Vector3f.class) return new Vector3f((Vector3f) o);
        if (c == Vector2f.class) return new Vector2f((Vector2f) o);
        if (c == AABBd.class) return new AABBd((AABBd) o);
        if (c == Random.class) return new Random();
        if (c == LightingCache.class) return new LightingCache();
        if (c == RenderBlocks.class) return new RenderBlocks();
        if (c == Vec3.class) { Vec3 v = (Vec3) o; return Vec3.getPermanentVec3(v.x, v.y, v.z); }
        return null;
    }
    static Object copy_prim(Object a) {
        if (a instanceof int[] x) return x.clone();
        if (a instanceof float[] x) return x.clone();
        if (a instanceof double[] x) return x.clone();
        if (a instanceof byte[] x) return x.clone();
        if (a instanceof boolean[] x) return x.clone();
        if (a instanceof short[] x) return x.clone();
        if (a instanceof long[] x) return x.clone();
        if (a instanceof char[] x) return x.clone();
        return a;
    }
}
