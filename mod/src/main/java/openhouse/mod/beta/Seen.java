package openhouse.mod.beta;

import net.minecraft.core.entity.Entity;

import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class Seen {
    private Seen() { }
    private static final class Do { Class<?> who; Method m; Object[] a; int at; }
    private static final List<Do> all = new ArrayList<>();
    private static final Map<Class<?>, Do[]> of = new HashMap<>();

    public static void load(String id, ClassLoader cl) {
        if (!Beta.server()) return;
        try (InputStream in = cl.getResourceAsStream("rubeb/" + id + "/seen.txt")) {
            if (in == null) return;
            for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                String[] t = l.trim().split(" ");
                try {
                    Do d = new Do();
                    d.who = Class.forName(t[2], false, cl);
                    for (Method m : Class.forName(t[0], true, cl).getMethods()) if (m.getName().equals(t[1])) d.m = m;
                    Class<?>[] p = d.m.getParameterTypes();
                    d.a = new Object[p.length];
                    for (int i = p.length - 1; i > 0; i--) if (p[i].isPrimitive()) d.a[i] = java.lang.reflect.Array.get(java.lang.reflect.Array.newInstance(p[i], 1), 0); else if (p[i].isAssignableFrom(d.who)) d.at = i;
                    if (d.at > 0) all.add(d);
                } catch (Throwable e) { Beta.log(id + "'s " + t[0] + ": " + e); }
            }
        } catch (java.io.IOException e) { Beta.log(id + " seen: " + e); }
        of.clear();
    }

    public static boolean far(Entity e) { return e.world != null && e.world.isClientSide; }
    static void tick(Entity e) {
        if (all.isEmpty() || e.removed) return;
        Do[] l = of.computeIfAbsent(e.getClass(), c -> all.stream().filter(d -> d.who.isAssignableFrom(c)).toArray(Do[]::new));
        if (l.length == 0 || e.world.getClosestPlayerToEntity(e, 64) == null) return;
        for (Do d : l) {
            if (d.m == null) continue;
            Object[] a = d.a.clone();
            a[d.at] = e;
            try { d.m.invoke(null, a); }
            catch (Throwable t) { Beta.log(d.m + " is off: " + (t.getCause() != null ? t.getCause() : t)); d.m = null; }
        }
    }
}
