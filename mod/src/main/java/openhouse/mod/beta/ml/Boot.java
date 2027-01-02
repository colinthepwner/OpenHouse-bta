package openhouse.mod.beta.ml;

import net.minecraft.core.data.registry.Registries;
import openhouse.mod.beta.Beta;
import openhouse.vt.BetaTex;
import openhouse.mod.beta.game.Block;
import openhouse.mod.beta.game.CraftingManager;
import openhouse.mod.beta.game.FurnaceRecipes;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class Boot {
    private Boot() { }

    static final List<Object[]> waiting = new ArrayList<>();
    static boolean ready;

    public static synchronized void mod(String id, String[] classes, ClassLoader cl) {

        try { Registries.NAMESPACES.register(BetaTex.ns(id), BetaTex.ns(id)); } catch (Throwable ignored) { }
        ids.add(id);
        if (ready) { start(id, classes, cl); ModLoader.loaded_all(); }
        else waiting.add(new Object[] { id, classes, cl });
    }

    public static synchronized boolean waiting() { return !waiting.isEmpty(); }

    public static synchronized void ready() {
        if (ready) return;
        ready = true;
        openhouse.mod.beta.jar.JarRun.up = true;
        try { openhouse.mod.beta.BetaNet.init(); } catch (Throwable t) { Beta.log("net entries: " + t); }
        if (Beta.server() && !waiting.isEmpty()) openhouse.mod.beta.server.Stubs.put();
        for (Object[] w : in_order()) start((String) w[0], (String[]) w[1], (ClassLoader) w[2]);
        waiting.clear();
        ModLoader.loaded_all();
        if (!Beta.server()) try { openhouse.mod.beta.client.BetaModels.late(); } catch (Throwable t) { Beta.log("late models: " + t); }
    }

    private static final Map<String, Set<String>> after = new HashMap<>();
    public static synchronized void after(String id, String lib) { after.computeIfAbsent(id, k -> new LinkedHashSet<>()).add(lib); }
    private static List<Object[]> in_order() {
        Map<String, Object[]> by = new LinkedHashMap<>();
        for (Object[] w : waiting) by.put((String) w[0], w);
        Map<String, Object[]> out = new LinkedHashMap<>();
        Set<String> seen = new HashSet<>();
        for (String id : by.keySet()) visit(id, by, seen, out);
        return new ArrayList<>(out.values());
    }
    private static void visit(String id, Map<String, Object[]> by, Set<String> seen, Map<String, Object[]> out) {
        if (!by.containsKey(id) || !seen.add(id)) return;
        for (String lib : after.getOrDefault(id, Collections.emptySet())) visit(lib, by, seen, out);
        out.put(id, by.get(id));
    }

    public static Class<?> find(String name) throws ClassNotFoundException {
        ClassLoader cl = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE).getCallerClass().getClassLoader();
        String in = name.replace('.', '/');
        for (String id : ids) try { return Class.forName("rubeb." + id + "." + in.replace('/', '.'), true, cl); } catch (ClassNotFoundException ignored) { }
        return Class.forName(name, true, cl);
    }
    private static final Set<String> ids = new LinkedHashSet<>();
    public static synchronized List<String> ids() { return new ArrayList<>(ids); }

    private static void games(String c, ClassLoader cl, String id) throws ReflectiveOperationException {
        Block.redo = true;
        try {
            for (java.lang.reflect.Method m : Class.forName(c, true, cl).getDeclaredMethods()) if (m.getName().equals("veins$") || m.getName().equals("nether$")) ModLoader.add(new openhouse.mod.beta.jar.JarVeins(m, id), id);
            else if (m.getName().equals("book$")) {
                Object[] a = new Object[m.getParameterCount()];
                for (int i = 0; i < a.length; i++) a[i] = m.getParameterTypes()[i] == CraftingManager.class ? CraftingManager.getInstance() : m.getParameterTypes()[i] == FurnaceRecipes.class ? FurnaceRecipes.smelting() : helper(m, m.getParameterTypes()[i]);
                m.invoke(null, a);
            }
        } finally { Block.redo = false; }
        Beta.log("ran " + c.substring(c.lastIndexOf('.') + 1));
    }

    private static Object helper(java.lang.reflect.Method book, Class<?> c) throws ReflectiveOperationException {
        for (java.lang.reflect.Method s : book.getDeclaringClass().getDeclaredMethods()) if (s.getName().equals("self$") && s.getParameterTypes()[0] == c && !java.lang.reflect.Modifier.isAbstract(c.getModifiers())) {
            Object o = c.getDeclaredConstructor().newInstance();
            s.invoke(null, o);
            return o;
        }
        return null;
    }

    public static final Map<String, Boolean> BROKE = Collections.synchronizedMap(new HashMap<>());

    public static final Map<String, String> NEEDS = Collections.synchronizedMap(new java.util.TreeMap<>());
    static void start(String id, String[] classes, ClassLoader cl) {
        int good = 0, bad = 0;
        String was = Beta.mod;
        Beta.mod = id;
        Beta.sounds_of(id, cl);
        Loose.out(id);
        try {
            openhouse.mod.beta.jar.JarRun.held(id);
            for (String c : classes) {
                try {
                    if (c.startsWith("!")) { games(c.substring(1), cl, id); continue; }
                    Class<?> k = Class.forName(c, false, cl);
                    ModLoader.props(k);
                    Object o = k.getDeclaredConstructor().newInstance();
                    if (o instanceof BaseMod) { ModLoader.add((BaseMod) o, id); Beta.log("loaded " + o); }
                    good++;
                } catch (Throwable t) {
                    bad++;
                    Throwable r = t;
                    while ((r instanceof java.lang.reflect.InvocationTargetException || r instanceof ExceptionInInitializerError) && r.getCause() != null) r = r.getCause();
                    StringBuilder at = new StringBuilder();
                    StackTraceElement[] st = r.getStackTrace();
                    for (int k = 0; k < st.length && k < 5; k++) at.append("\n    at ").append(st[k]);
                    if (r instanceof NoClassDefFoundError || r instanceof ClassNotFoundException) {
                        String gone = String.valueOf(r.getMessage()).replace('/', '.'), lib = openhouse.vt.BetaSet.whose(gone);
                        if (!lib.equals(gone)) { NEEDS.put(id, lib); Beta.log(c + " needs " + lib + ", which isn't there (or didn't load): it stays off"); continue; }
                    }
                    Beta.log("couldn't load " + c + " (" + id + "): " + r + at);
                    r.printStackTrace();
                }
            }
            if (bad > 0) BROKE.put(id, good > 0);
            openhouse.mod.beta.Turns.load(id, cl, ModLoader.mods());
            openhouse.mod.beta.Pops.load(id, cl);
            openhouse.mod.beta.jar.Drops.load(id, cl);
            openhouse.mod.beta.jar.JarRun.late(id);
            openhouse.mod.beta.Mobs.load(id, cl);
            openhouse.mod.beta.Seen.load(id, cl);
            try { Block.sync_all(); } catch (Throwable t) { Beta.log("couldn't finish " + id + "'s blocks: " + t); }
        } finally { Beta.mod = was; }
    }
}
