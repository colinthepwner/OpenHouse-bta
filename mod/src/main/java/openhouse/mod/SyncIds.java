package openhouse.mod;

import org.spongepowered.asm.mixin.transformer.meta.MixinMerged;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class SyncIds {
    private SyncIds() { }
    private static final StackWalker WALK = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE);
    private static final ConcurrentHashMap<String, String> OWN = new ConcurrentHashMap<>();
    private static final Set<String> TOLD = ConcurrentHashMap.newKeySet();
    private static final String DATA = "net.minecraft.core.world.data.SynchedEntityData";

    public static String who() {
        try {
            return WALK.walk(s -> s.filter(f -> !pass(f.getClassName())).findFirst().map(SyncIds::own).orElse(""));
        } catch (Throwable t) { return ""; }
    }

    private static boolean pass(String n) { return n.equals(DATA) || n.startsWith("openhouse.v") || n.endsWith(".SyncIds"); }

    private static String own(StackWalker.StackFrame f) {
        Class<?> c = f.getDeclaringClass();
        String n = c.getName();
        if (n.startsWith("openhouse.")) return "";
        String k = n + "#" + f.getMethodName(), o = OWN.get(k);
        if (o == null) OWN.put(k, o = find(c, f.getMethodName()));
        return o;
    }

    private static String find(Class<?> c, String meth) {
        String from = c.getName();
        try {
            for (Method m : c.getDeclaredMethods()) {
                if (!m.getName().equals(meth)) continue;
                MixinMerged mm = m.getAnnotation(MixinMerged.class);
                if (mm != null) { from = mm.mixin(); break; }
            }
        } catch (Throwable t) { }
        String file = from.replace('.', '/') + ".class";
        try {
            java.net.URL u = c.getClassLoader().getResource(file);
            if (u != null) {
                String s = u.toString();
                return s.endsWith(file) ? s.substring(0, s.length() - file.length()) : s;
            }
        } catch (Throwable t) { }

        String[] p = from.split("\\.");
        return "pkg:" + String.join(".", Arrays.copyOf(p, Math.max(1, Math.min(p.length - 1, 3))));
    }

    public static int spare(int used) {
        for (int n = 31; n > 2; n--) if ((used & 1 << n) == 0) return n;
        return -1;
    }

    public static void told(String who, int id, int n) {
        String w = who.endsWith("!/") ? who.substring(0, who.length() - 2) : who;
        w = w.substring(Math.max(w.lastIndexOf('/'), w.lastIndexOf(':')) + 1);
        if (TOLD.add(w + id)) System.out.println("[openhouse] synced data " + id + " was taken on a mob, " + w + " keeps its own under " + n);
    }
}
