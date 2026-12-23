package openhouse.gate;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfig;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class FarPlugin implements IMixinConfigPlugin {

    static final Map<String, String> WANT = new ConcurrentHashMap<>();

    static final String[] SHARED = { "java/", "javax/", "jdk/", "sun/", "org/spongepowered/", "org/objectweb/", "com/llamalad7/", "net/fabricmc/",
        "org/slf4j/", "org/apache/", "com/google/", "kotlin/", "kotlinx/", "org/lwjgl/", "org/joml/", "it/unimi/", "openhouse/gate/" };
    static final int MOST = 3000;

    IMixinConfigPlugin real, there;
    String name;

    public FarPlugin() { }
    FarPlugin(String name, IMixinConfigPlugin real) { this.name = name; this.real = real; }

    static boolean shared(String c) { for (String s : SHARED) if (c.startsWith(s)) return true; return false; }
    static boolean game(String c) { return c.startsWith("net/minecraft/") || c.startsWith("com/mojang/"); }

    static void look(IMixinConfig mc, String pkg) {
        try {
            String pn = (String) MixinPrecheck.field(mc, "pluginClassName");
            if (pn == null || pn.isEmpty() || pn.startsWith("openhouse.")) return;
            if (!reaches(MixinPrecheck.class.getClassLoader(), pn.replace('.', '/'))) return;
            Object h = MixinPrecheck.field(mc, "plugin");
            if (h == null) {
                WANT.put(trim(pkg), pn);
                Field f = mc.getClass().getDeclaredField("pluginClassName");
                f.setAccessible(true);
                f.set(mc, FarPlugin.class.getName());
            } else {
                Field f = h.getClass().getDeclaredField("plugin");
                f.setAccessible(true);
                Object was = f.get(h);
                if (was == null) return;
                FarPlugin p = new FarPlugin(pn, (IMixinConfigPlugin) was);
                if (!p.move()) return;
                p.there.onLoad(trim(pkg));
                f.set(h, p);
            }
            System.out.println("[openhouse] " + pn + " (" + mc.getName() + ") can load the game's classes early: asked on the side");
        } catch (Throwable t) { System.out.println("[openhouse] couldn't move " + mc.getName() + "'s plugin aside: " + t); }
    }
    static String trim(String pkg) { return pkg != null && pkg.endsWith(".") ? pkg.substring(0, pkg.length() - 1) : String.valueOf(pkg); }

    static boolean reaches(ClassLoader cl, String from) {
        ArrayDeque<String> q = new ArrayDeque<>(List.of(from));
        Set<String> seen = new HashSet<>(q);
        while (!q.isEmpty() && seen.size() < MOST) {
            String c = q.poll();
            byte[] b = MixinPrecheck.bytes(cl, c);
            if (b != null) for (String r : refs(b)) {
                if (game(r)) return true;
                if (!shared(r) && seen.add(r)) q.add(r);
            }
        }
        return !q.isEmpty();
    }

    static Set<String> refs(byte[] b) {
        Set<String> out = new HashSet<>();
        ClassReader cr = new ClassReader(b);
        char[] buf = new char[cr.getMaxStringLength()];
        for (int i = 1; i < cr.getItemCount(); i++) {
            int at = cr.getItem(i);
            if (at == 0) continue;
            int tag = b[at - 1];
            if (tag == 7) put(out, cr.readUTF8(at, buf));
            else if (tag == 12) put(out, cr.readUTF8(at + 2, buf));
        }
        return out;
    }
    static void put(Set<String> out, String s) {
        if (s == null || s.isEmpty()) return;
        if (s.charAt(0) != '[' && s.charAt(0) != '(' && s.charAt(s.length() - 1) != ';') { if (s.length() > 1) out.add(s); return; }
        for (int i = s.indexOf('L'); i >= 0; ) {
            int e = s.indexOf(';', i);
            if (e < 0) return;
            out.add(s.substring(i + 1, e));
            i = s.indexOf('L', e);
        }
    }

    static final class Side extends ClassLoader {
        Side(ClassLoader up) { super(up); }
        @Override protected Class<?> loadClass(String n, boolean res) throws ClassNotFoundException {
            synchronized (getClassLoadingLock(n)) {
                Class<?> c = findLoadedClass(n);
                if (c == null) {
                    String in = n.replace('.', '/');
                    byte[] b = shared(in) ? null : MixinPrecheck.bytes(getParent(), in);
                    c = b == null ? getParent().loadClass(n) : defineClass(n, b, 0, b.length);
                }
                if (res) resolveClass(c);
                return c;
            }
        }
    }

    boolean move() {
        try {
            java.lang.reflect.Constructor<?> k = new Side(MixinPrecheck.class.getClassLoader()).loadClass(name).getDeclaredConstructor();
            k.setAccessible(true);
            there = (IMixinConfigPlugin) k.newInstance();
            return true;
        } catch (Throwable t) { System.out.println("[openhouse] " + name + " won't run on the side: " + t); return false; }
    }

    interface Ask<T> { T of(IMixinConfigPlugin p) throws Throwable; }

    <T> T ask(Ask<T> a) {
        if (there != null) try { T r = a.of(there); share(); return r; }
        catch (Throwable t) { System.out.println("[openhouse] " + name + " on the side: " + t); there = null; }
        try { return a.of(real()); }
        catch (RuntimeException | Error e) { throw e; }
        catch (Throwable t) { throw new RuntimeException(t); }
    }
    IMixinConfigPlugin real() throws Exception {
        if (real == null) {
            java.lang.reflect.Constructor<?> k = Class.forName(name, true, MixinPrecheck.class.getClassLoader()).getDeclaredConstructor();
            k.setAccessible(true);
            real = (IMixinConfigPlugin) k.newInstance();
        }
        return real;
    }

    void share() {
        if (real == null) return;
        for (Field f : there.getClass().getDeclaredFields()) try {
            if (!Modifier.isStatic(f.getModifiers()) || Modifier.isFinal(f.getModifiers()) || !(f.getType().isPrimitive() || f.getType().getName().startsWith("java."))) continue;
            Field r = real.getClass().getDeclaredField(f.getName());
            f.setAccessible(true); r.setAccessible(true);
            r.set(null, f.get(null));
        } catch (Throwable ignored) { }
    }

    @Override public void onLoad(String pkg) {
        if (name == null) {
            name = WANT.get(trim(pkg));
            if (name == null) throw new IllegalStateException("no plugin known for " + pkg);
            try { real(); } catch (Throwable t) { System.out.println("[openhouse] " + name + ": " + t); }
            move();
        }
        ask(p -> { p.onLoad(pkg); return null; });
    }
    @Override public String getRefMapperConfig() { return ask(IMixinConfigPlugin::getRefMapperConfig); }
    @Override public boolean shouldApplyMixin(String target, String mixin) { return ask(p -> p.shouldApplyMixin(target, mixin)); }
    @Override public void acceptTargets(Set<String> mine, Set<String> others) { ask(p -> { p.acceptTargets(mine, others); return null; }); }
    @Override public List<String> getMixins() { return ask(IMixinConfigPlugin::getMixins); }
    @Override public void preApply(String t, ClassNode c, String m, IMixinInfo i) { ask(p -> { p.preApply(t, c, m, i); return null; }); }
    @Override public void postApply(String t, ClassNode c, String m, IMixinInfo i) { ask(p -> { p.postApply(t, c, m, i); return null; }); }
}
