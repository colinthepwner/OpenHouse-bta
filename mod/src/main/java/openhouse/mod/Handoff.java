package openhouse.mod;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Map;
import net.minecraft.client.Minecraft;

public final class Handoff {
    private Handoff() { }

    static File make() {
        try {
            File d = new File(OpenHouseMod.dataDir(), "handoff");
            d.mkdirs();
            File[] old = d.listFiles();
            if (old != null) for (File f : old) if (System.currentTimeMillis() - f.lastModified() > 3600_000L) f.delete();
            File f = new File(d, Long.toString(System.nanoTime(), 36) + ".txt");
            Files.write(f.toPath(), (ProcessHandle.current().pid() + " " + state()).getBytes(StandardCharsets.UTF_8));
            return f;
        } catch (Exception e) {
            OpenHouseMod.LOG.info("restart handoff off ({}): the usual restart", e.toString());
            return null;
        }
    }

    static int[] geometry() {
        int[] g = { -1, -1, -1, -1, 0 };
        try {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc != null && mc.gameWindow instanceof net.minecraft.client.render.window.GameWindowGLFW) {
                long h = ((net.minecraft.client.render.window.GameWindowGLFW) mc.gameWindow).getHandle();
                int[] a = new int[1], b = new int[1];
                org.lwjgl.glfw.GLFW.glfwGetWindowPos(h, a, b); g[0] = a[0]; g[1] = b[0];
                org.lwjgl.glfw.GLFW.glfwGetWindowSize(h, a, b); g[2] = a[0]; g[3] = b[0];
                g[4] = org.lwjgl.glfw.GLFW.glfwGetWindowAttrib(h, org.lwjgl.glfw.GLFW.GLFW_MAXIMIZED);
            }
        } catch (Throwable ignored) { }

        if (g[2] <= 0 || g[3] <= 0) { int[] l = lwjgl2_geometry(); if (l != null) g = l; else g = new int[] { -1, -1, -1, -1, 0 }; }
        return g;
    }

    static String stage(File f) {
        try { File s = new File(f.getPath() + ".stage"); return s.isFile() ? new String(Files.readAllBytes(s.toPath()), StandardCharsets.UTF_8).trim() : ""; }
        catch (Exception e) { return ""; }
    }
    static boolean ready(File f) { return f != null && new File(f.getPath() + ".ready").isFile(); }

    private static long crash_at;
    static boolean crashed(File log) {
        long now = System.currentTimeMillis();
        if (now - crash_at < 2000) return false;
        crash_at = now;
        try (java.io.RandomAccessFile r = new java.io.RandomAccessFile(log, "r")) {
            long n = r.length(), from = Math.max(0, n - 65536);
            byte[] b = new byte[(int) (n - from)];
            r.seek(from); r.readFully(b);
            String s = new String(b, StandardCharsets.ISO_8859_1);
            for (String d : CrashReports.DIED) if (s.contains(d)) return true;
            return s.contains("A fatal error has been detected");
        } catch (Exception e) { return false; }
    }

    static final String FILE = file_prop();
    private static String file_prop() { String p = System.getProperty("openhouse.handoff", ""); return p.equals("0") || p.equals("1") ? "" : p; }
    private static volatile boolean held = !FILE.isEmpty(), said_ready;
    private static long parent_gone_at = -1, ready_at;
    static volatile long window;

    public static boolean hold(long w) {
        if (!held) return false;
        window = w;
        park(w);
        return true;
    }

    static int[] held_at;
    static boolean told_shown;
    static void park(long w) {
        try {
            int[] x = { 0 }, y = { 0 };
            org.lwjgl.glfw.GLFW.glfwGetWindowPos(w, x, y);
            if (held_at == null) held_at = new int[] { x[0], y[0] };
            org.lwjgl.glfw.GLFW.glfwSetWindowPos(w, OFF, OFF);
        } catch (Throwable ignored) { }
    }
    public static boolean waiting() { return held && window != 0; }
    public static void keep_hidden() {
        long w = window;
        if (!held || w == 0) return;
        try {
            if (org.lwjgl.glfw.GLFW.glfwGetWindowAttrib(w, org.lwjgl.glfw.GLFW.GLFW_VISIBLE) == 0) return;
            org.lwjgl.glfw.GLFW.glfwHideWindow(w);
            park(w);
            if (!told_shown) { told_shown = true; OpenHouseMod.LOG.info("something else showed the game window while it loads hidden: hidden again till the handoff"); }
        } catch (Throwable ignored) { }
    }

    public static void say(String what) {
        if (FILE.isEmpty() || said_ready) return;
        try { Files.write(new File(FILE + ".stage").toPath(), what.getBytes(StandardCharsets.UTF_8)); } catch (Exception ignored) { }
    }

    static volatile boolean ticked;
    static final String STUCK_MARK = "[openhouse] the game looks stuck starting";
    public static void watch_start() {
        Thread t = new Thread(() -> {
            Map<String, String> last = new java.util.HashMap<>();
            Map<String, Integer> same = new java.util.HashMap<>();
            boolean told = false;
            while (!ticked) {
                try { Thread.sleep(5000); } catch (InterruptedException e) { return; }
                if (ticked) return;
                for (Map.Entry<Thread, StackTraceElement[]> e : Thread.getAllStackTraces().entrySet()) {
                    String n = e.getKey().getName();
                    if (!(n.equals("main") || n.equals("Client-Main") || n.equals("Render thread"))) continue;
                    StackTraceElement[] st = e.getValue();
                    StringBuilder k = new StringBuilder();
                    for (int i = 0; i < Math.min(6, st.length); i++) k.append(st[i]).append('|');

                    String top = st.length > 0 ? st[0].getClassName() : "";
                    if (k.toString().equals(last.get(n)) && !top.startsWith("jdk.internal.misc.Unsafe") && !top.equals("java.lang.Thread")) same.merge(n, 1, Integer::sum);
                    else same.put(n, 0);
                    last.put(n, k.toString());
                    if (!told && same.getOrDefault(n, 0) >= 8) {
                        told = true;
                        StringBuilder d = new StringBuilder(STUCK_MARK + " (" + n + " on the same spot 40 s):\n");
                        for (Map.Entry<Thread, StackTraceElement[]> a : Thread.getAllStackTraces().entrySet()) {
                            d.append("\"").append(a.getKey().getName()).append("\" ").append(a.getKey().getState()).append('\n');
                            for (StackTraceElement s : a.getValue()) d.append("    at ").append(s).append('\n');
                        }
                        System.out.println(d);
                        if (!FILE.isEmpty()) try { Files.write(new File(FILE + ".stuck").toPath(), new byte[0]); } catch (Exception ignored) { }
                    }
                }
            }
        }, "openhouse start watchdog");
        t.setDaemon(true);
        t.start();
    }
    static boolean stuck(File f) { return f != null && new File(f.getPath() + ".stuck").isFile(); }

    public static void tick(Minecraft mc) {
        Sampler.ticks++;
        if (!ticked) { ticked = true; carry(); Relaunch.follow_waiter(); }
        if (!held) return;
        keep_hidden();
        if (!said_ready) {
            said_ready = true;
            ready_at = System.currentTimeMillis();
            try { Files.write(new File(FILE + ".ready").toPath(), new byte[0]); } catch (Exception e) { show(); return; }
            return;
        }
        long now = System.currentTimeMillis();
        boolean gone = true;
        try {
            String[] p = new String(Files.readAllBytes(new File(FILE).toPath()), StandardCharsets.UTF_8).trim().split(" ");

            gone = new File(FILE + ".closed").isFile() || !ProcessHandle.of(Long.parseLong(p[0])).map(ProcessHandle::isAlive).orElse(false);
        } catch (Exception ignored) { }

        if (gone || now - ready_at > 15_000) show();
    }

    static void show() {
        held = false;
        long w = window;
        int x = -1, y = -1, ww = -1, hh = -1;
        boolean max = false, fs = false;
        try {
            String[] p = new String(Files.readAllBytes(new File(FILE).toPath()), StandardCharsets.UTF_8).trim().split(" ");
            x = Integer.parseInt(p[1]); y = Integer.parseInt(p[2]); ww = Integer.parseInt(p[3]); hh = Integer.parseInt(p[4]);
            max = p.length > 5 && Integer.parseInt(p[5]) == 1;
            fs = p.length > 6 && Integer.parseInt(p[6]) == 1;
        } catch (Exception ignored) { }
        if (w != 0) {
            try {

                if (ww > 0 && hh > 0) { if (!max) org.lwjgl.glfw.GLFW.glfwSetWindowSize(w, ww, hh); org.lwjgl.glfw.GLFW.glfwSetWindowPos(w, x, y); }
                else if (held_at != null) org.lwjgl.glfw.GLFW.glfwSetWindowPos(w, held_at[0], held_at[1]);

                if (fs || wants_fullscreen()) go_fullscreen();
                else {
                    org.lwjgl.glfw.GLFW.glfwShowWindow(w);
                    if (max) org.lwjgl.glfw.GLFW.glfwMaximizeWindow(w);
                }
                org.lwjgl.glfw.GLFW.glfwFocusWindow(w);
            } catch (Throwable t) {
                try { org.lwjgl.glfw.GLFW.glfwShowWindow(w); } catch (Throwable ignored) { }
            }
        } else {

            try { lwjgl2_show(x, y, ww, hh, max); } catch (Throwable ignored) { }
        }
        if (fs) go_fullscreen();
        try { new File(FILE).delete(); new File(FILE + ".ready").delete(); new File(FILE + ".stage").delete(); new File(FILE + ".stuck").delete(); new File(FILE + ".closed").delete(); new File(FILE + ".splash").delete(); } catch (Exception ignored) { }
    }

    static boolean window_up() {
        try { return net.fabricmc.loader.impl.launch.FabricLauncherBase.getLauncher().isClassLoaded("net.minecraft.client.Minecraft"); }
        catch (Throwable t) { return true; }
    }
    static String state() {
        if (!window_up()) return "-1 -1 -1 -1 0 0";
        int[] g = geometry();
        boolean fs = fullscreen();
        if (fs) { int[] w = windowed(); if (w != null) { g[0] = w[0]; g[1] = w[1]; g[2] = w[2]; g[3] = w[3]; } else { g[2] = -1; g[3] = -1; } g[4] = 0; }
        return g[0] + " " + g[1] + " " + g[2] + " " + g[3] + " " + g[4] + " " + (fs ? 1 : 0);
    }

    static boolean fullscreen() {
        try {
            Object w = Minecraft.getMinecraft().gameWindow;
            Object f = field(w, "isFullscreen");
            if (f instanceof Boolean) return (Boolean) f;
            Object h = field(w, "fullscreenHelper");
            return h != null && Boolean.TRUE.equals(field(h, "isFullscreen"));
        } catch (Throwable t) { return false; }
    }

    static int[] windowed() {
        try {
            Object w = Minecraft.getMinecraft().gameWindow;
            Object x = field(w, "windowPosX");
            if (x instanceof Integer) return new int[] { (Integer) x, (Integer) field(w, "windowPosY"), (Integer) field(w, "windowWidth"), (Integer) field(w, "windowHeight") };
            Object h = field(w, "fullscreenHelper");
            if (h != null) return new int[] { (Integer) field(h, "previousX"), (Integer) field(h, "previousY"), (Integer) field(h, "previousWidth"), (Integer) field(h, "previousHeight") };
        } catch (Throwable ignored) { }
        return null;
    }
    static Object field(Object o, String n) {
        for (Class<?> k = o == null ? null : o.getClass(); k != null; k = k.getSuperclass()) {
            try { java.lang.reflect.Field f = k.getDeclaredField(n); f.setAccessible(true); return f.get(o); }
            catch (NoSuchFieldException ignored) { } catch (Throwable t) { return null; }
        }
        return null;
    }
    static void set(Object o, String n, int v) throws Exception {
        java.lang.reflect.Field f = o.getClass().getDeclaredField(n);
        f.setAccessible(true);
        f.setInt(o, v);
    }

    static boolean wants_fullscreen() {
        try {
            Object o = Class.forName("net.minecraft.client.option.GameSettings").getField("FULLSCREEN").get(null);
            return Boolean.TRUE.equals(field(o, "value"));
        } catch (Throwable t) { return false; }
    }
    static void go_fullscreen() {
        try {
            if (fullscreen()) return;
            Object w = Minecraft.getMinecraft().gameWindow;
            w.getClass().getMethod(wants_fullscreen() ? "updateWindowState" : "toggleFullscreen").invoke(w);
        } catch (Throwable t) { OpenHouseMod.LOG.info("couldn't put the window back in fullscreen: {}", t.toString()); }
    }

    static void carry() {
        String v = System.getProperty("openhouse.window", "");
        if (!FILE.isEmpty() || v.isEmpty()) return;
        try {
            String[] p = v.split(",");
            int x = Integer.parseInt(p[0]), y = Integer.parseInt(p[1]), ww = Integer.parseInt(p[2]), hh = Integer.parseInt(p[3]);
            boolean max = Integer.parseInt(p[4]) == 1, fs = p.length > 5 && Integer.parseInt(p[5]) == 1;
            Object gw = Minecraft.getMinecraft().gameWindow;

            if (gw != null && gw.getClass().getName().endsWith("GLFW") && ww > 0) {
                long w = (Long) gw.getClass().getMethod("getHandle").invoke(gw);
                if (w != 0 && fullscreen()) {

                    set(gw, "windowPosX", x); set(gw, "windowPosY", y); set(gw, "windowWidth", ww); set(gw, "windowHeight", hh);
                    int[] a = new int[1], b = new int[1], c = new int[1], d = new int[1];
                    org.lwjgl.glfw.GLFW.glfwGetWindowPos(w, a, b); org.lwjgl.glfw.GLFW.glfwGetWindowSize(w, c, d);
                    int mx = x + ww / 2, my = y + hh / 2;
                    if (mx < a[0] || my < b[0] || mx >= a[0] + c[0] || my >= b[0] + d[0]) gw.getClass().getMethod("updateWindowState").invoke(gw);
                } else if (w != 0) {
                    if (!max) { org.lwjgl.glfw.GLFW.glfwSetWindowSize(w, ww, hh); org.lwjgl.glfw.GLFW.glfwSetWindowPos(w, x, y); }
                    else org.lwjgl.glfw.GLFW.glfwMaximizeWindow(w);
                }
            } else lwjgl2_show(x, y, ww, hh, max);
            if (fs) go_fullscreen();
        } catch (Throwable t) { OpenHouseMod.LOG.info("couldn't put the window back: {}", t.toString()); }
    }

    static final int OFF = -30000;
    private static volatile boolean lwjgl2;

    private static Class<?> disp() throws ClassNotFoundException { return Class.forName("org.lwjgl.opengl.Display"); }
    private static Object call(Class<?> c, String m) throws Exception { return c.getMethod(m).invoke(null); }
    static java.awt.Window win_of(java.awt.Component c) { while (c != null && !(c instanceof java.awt.Window)) c = c.getParent(); return (java.awt.Window) c; }

    static int[] lwjgl2_geometry() {
        try {
            Class<?> d = disp();
            if (!(Boolean) call(d, "isCreated") || (Boolean) call(d, "isFullscreen")) return null;
            Object p = call(d, "getParent");
            if (p instanceof java.awt.Component) {
                java.awt.Component c = (java.awt.Component) p;
                java.awt.Window f = win_of(c);
                if (f == null || !f.isShowing()) return null;
                boolean max = f instanceof java.awt.Frame && (((java.awt.Frame) f).getExtendedState() & java.awt.Frame.MAXIMIZED_BOTH) == java.awt.Frame.MAXIMIZED_BOTH;
                return new int[] { f.getX(), f.getY(), c.getWidth(), c.getHeight(), max ? 1 : 0 };
            }

            return new int[] { (Integer) call(d, "getX"), (Integer) call(d, "getY"), (Integer) call(d, "getWidth"), (Integer) call(d, "getHeight"), 0 };
        } catch (Throwable t) {
            return null;
        }
    }

    private static boolean is_lwjgl2(Object win) { return win != null && win.getClass().getName().endsWith("LWJGL2"); }
    public static void lwjgl2_hold(Object win) {
        if (!held || !is_lwjgl2(win)) return;
        try { disp().getMethod("setLocation", int.class, int.class).invoke(null, OFF, OFF); lwjgl2 = true; } catch (Throwable ignored) { }
    }

    public static void lwjgl2_check(Object win) {
        if (!held || !lwjgl2 || !is_lwjgl2(win)) return;
        try {
            Class<?> d = disp();
            if (!(Boolean) call(d, "isCreated") || (Boolean) call(d, "isFullscreen") || call(d, "getParent") != null) return;
            if ((Integer) call(d, "getX") > OFF / 2) d.getMethod("setLocation", int.class, int.class).invoke(null, OFF, OFF);
        } catch (Throwable ignored) { }
    }

    public static void awt_hold(java.awt.Component c) {
        java.awt.Window f = win_of(c);
        if (!held || f == null) return;
        lwjgl2 = true;
        f.setAutoRequestFocus(false);
        if (f.getX() > OFF / 2) f.setLocation(OFF, OFF);
    }

    static void lwjgl2_show(int x, int y, int w, int h, boolean max) throws Exception {
        Class<?> d = disp();
        if (!(Boolean) call(d, "isCreated")) return;
        Object p = call(d, "getParent");
        if (p instanceof java.awt.Component) { awt_show((java.awt.Component) p, x, y, w, h, max); return; }
        if ((Boolean) call(d, "isFullscreen")) return;
        java.lang.reflect.Method loc = d.getMethod("setLocation", int.class, int.class);
        if (w <= 0 || h <= 0) {

            if (lwjgl2) loc.invoke(null, -1, -1);
            return;
        }

        Class<?> dm = Class.forName("org.lwjgl.opengl.DisplayMode");
        d.getMethod("setDisplayMode", dm).invoke(null, dm.getConstructor(int.class, int.class).newInstance(w, h));
        loc.invoke(null, x, y);
    }

    static void awt_show(java.awt.Component c, int x, int y, int w, int h, boolean max) {
        java.awt.Window f = win_of(c);
        if (f == null) return;
        java.awt.EventQueue.invokeLater(() -> {
            try {
                if (w > 0 && h > 0) f.setBounds(x, y, f.getWidth() - c.getWidth() + w, f.getHeight() - c.getHeight() + h);
                else if (f.getX() <= OFF / 2) f.setLocationRelativeTo(null);
                if (max && f instanceof java.awt.Frame) ((java.awt.Frame) f).setExtendedState(java.awt.Frame.MAXIMIZED_BOTH);
                f.setAutoRequestFocus(true);
                f.toFront();
                c.requestFocus();
            } catch (Throwable ignored) { }
        });
    }
}
