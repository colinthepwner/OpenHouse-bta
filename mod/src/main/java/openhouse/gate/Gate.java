package openhouse.gate;

import net.fabricmc.loader.api.FabricLoader;

public final class Gate {

    public static volatile boolean client_started;
    private Gate() { }

    static Boolean v7;
    static String copy;

    public static boolean v7() {
        Boolean b = v7;
        if (b == null) v7 = b = !copy().isEmpty();
        return b;
    }

    public static boolean glfw() { String c = copy(); return c.isEmpty() || c.equals("7") || c.equals("731") || c.equals("730"); }

    public static String copy() {
        String c = copy;
        if (c == null) {
            String v = FabricLoader.getInstance().getModContainer("minecraft").map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("");
            openhouse.Bta.V b = openhouse.Bta.byName(v);
            String n = b == null ? v : b.name;

            if (v.startsWith("1.0.0-beta.7.3") || v.equals("b1.7.3")) c = "173";
            else if (n.startsWith("8.") || !n.startsWith("7.")) c = "";
            else if (n.equals("7.3_01")) c = "731";
            else if (n.equals("7.3")) c = "730";
            else if (n.startsWith("7.2")) c = "72";
            else if (n.startsWith("7.1")) c = "71";
            else c = "7";

            if (!c.isEmpty() && !c.equals("7") && Gate.class.getResource("/openhouse/mod" + c + "/OpenHouseMod.class") == null) c = "7";
            copy = c;
        }
        return c;
    }

    public static String cls(String name) { String c = copy(); return c.isEmpty() ? name : name.replace("openhouse.mod.", "openhouse.mod" + c + "."); }
    static String shim_pkg() { return "openhouse.v" + copy() + "."; }

    static boolean lang_done;

    static Object make(String cls) {

        if (v7() && !lang_done && !cls.endsWith("PreLaunch")) {
            lang_done = true;
            try { Class.forName(shim_pkg() + "Lang").getMethod("load", String.class).invoke(null, "openhouse"); }
            catch (ReflectiveOperationException e) { System.out.println("[openhouse] no lang on 7.3: " + e); }
        }
        String name = cls(cls);
        try {
            return Class.forName(name).getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("OpenHouse couldn't start " + name, e);
        }
    }

    public static boolean rube() { return Gate.class.getName().startsWith("rube."); }

    public static boolean ours(String id) { return "openhouse".equals(id) || "rube".equals(id); }

    static void tellus(Throwable t) {
        try {

            long end;
            try (java.io.InputStream in = Gate.class.getResourceAsStream("/rube-end.txt")) {
                if (in == null) return;
                java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
                for (int c; (c = in.read()) >= 0; ) o.write(c);
                end = Long.parseLong(o.toString("US-ASCII").trim());
            }
            if (System.currentTimeMillis() / 1000 >= end) return;
            if (t instanceof java.lang.reflect.InvocationTargetException && t.getCause() != null) t = t.getCause();
            java.io.File g = FabricLoader.getInstance().getGameDir().toFile();
            openhouse.OhCrash.Report r = new openhouse.OhCrash.Report("Game", "RUBE failed to start: its trial check broke").error(t).mine();
            Thread th = new Thread(() -> openhouse.OhCrash.send(g, r, true), "rube report");
            th.setDaemon(true); th.start(); th.join(6000);
        } catch (Throwable ignored) { }
    }

    static volatile Boolean off;

    public static boolean off() {
        if (!rube()) return false;
        Boolean o = off;
        if (o != null) return o;
        synchronized (Gate.class) {
            if (off != null) return off;
            boolean v;

            try { v = FabricLoader.getInstance().isModLoaded("OPENHOUSE".toLowerCase(java.util.Locale.ROOT)) | !(Boolean) Class.forName("rube.trial.Lock").getMethod("ok").invoke(null); }
            catch (Throwable t) { System.out.println("[rube] trial check failed, staying off: " + t); v = true; tellus(t); }
            off = v;
            return v;
        }
    }
}
