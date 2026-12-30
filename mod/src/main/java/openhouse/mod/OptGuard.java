package openhouse.mod;

import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.ConcurrentModificationException;
import java.util.List;
import java.util.Properties;

final class OptGuard {
    private OptGuard() { }

    static Properties st;
    static boolean started, marked, held_now, stall_said;
    static volatile long ran_at;

    static File file() { return new File(OpenHouseMod.dataDir(), "opt-guard.properties"); }

    static String set() {
        List<String> l = new ArrayList<>();
        String h = System.getProperty("openhouse.home", "");
        File mods = h.isEmpty() ? new File(CrashReports.game(), "mods") : new File(h);
        for (File d : new File[]{ mods, new File(mods, DropIn.FOLDER) }) {
            File[] fs = d.listFiles((x, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".jar"));
            if (fs != null) for (File f : fs) l.add(f.getName() + ":" + f.length());
        }
        java.util.Collections.sort(l);
        return hash(openhouse.Version.VERSION + l);
    }

    static String hash(String s) {
        try {
            byte[] b = MessageDigest.getInstance("SHA-1").digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder o = new StringBuilder();
            for (int i = 0; i < 6; i++) o.append(String.format("%02x", b[i]));
            return o.toString();
        } catch (Exception e) { return Integer.toHexString(s.hashCode()); }
    }

    static synchronized Properties st() {
        if (st != null) return st;
        Properties p = new Properties();
        File f = file();
        if (f.isFile()) try (InputStream in = Files.newInputStream(f.toPath())) { p.load(in); } catch (Exception e) { p.clear(); }
        st = p;
        String now = set();
        if (!now.equals(p.getProperty("set"))) {

            boolean ours = p.getProperty("held") != null;
            p.clear();
            p.setProperty("set", now);
            save();
            if (ours) { flip(true); OpenHouseMod.LOG.info("the mods changed (or OpenHouse did): optimizations get another go"); }
        }
        return p;
    }

    static synchronized void save() {
        try {
            file().getParentFile().mkdirs();
            try (OutputStream o = Files.newOutputStream(file().toPath())) { st.store(o, "openhouse optimizations switching themselves off, see OptGuard"); }
        } catch (Exception ignored) { }
    }

    static void flip(boolean on) {
        OpenHouseMod.set_opt(on);
        try { OptimizeOption.INSTANCE.value = on; } catch (Throwable ignored) { }
    }

    static synchronized void start() {
        if (started) return;
        started = true;
        Properties p = st();
        if (p.getProperty("run") == null) return;
        long since = 0;
        try { since = Long.parseLong(p.getProperty("run")); } catch (Exception ignored) { }
        String stall = p.getProperty("stall");
        p.remove("run"); p.remove("stall");
        if (p.getProperty("held") != null) { save(); return; }
        if (stall != null) hold("stall", null, "the world tick never came back last time and the game had to be closed", stall, true);
        else {
            String th = jvm_died(since);
            if (th == null) { save(); return; }

            if (th.contains("OpenHouse world")) { hold("jvm", null, "Java itself crashed on the world thread last time", null, true); return; }
            int bad = 1;
            try { bad += Integer.parseInt(p.getProperty("bad", "0")); } catch (Exception ignored) { }
            if (bad >= 2) hold("jvm", null, "Java itself crashed in a world twice in a row (thread " + th + ")", null, true);
            else { p.setProperty("bad", String.valueOf(bad)); save(); }
        }
    }

    static String jvm_died(long since) {
        File[] fs = CrashReports.game().listFiles((d, n) -> n.startsWith("hs_err_pid") && n.endsWith(".log"));
        if (fs != null) for (File f : fs) if (f.lastModified() >= since) {
            try (java.io.BufferedReader r = java.nio.file.Files.newBufferedReader(f.toPath(), java.nio.charset.StandardCharsets.ISO_8859_1)) {
                String l;
                for (int i = 0; i < 400 && (l = r.readLine()) != null; i++) {
                    if (!l.startsWith("Current thread")) continue;
                    int a = l.indexOf('"'), b = l.indexOf('"', a + 1);
                    return a >= 0 && b > a ? l.substring(a + 1, b) : "";
                }
            } catch (Exception ignored) { }
            return "";
        }
        return null;
    }

    static void running(boolean first) {
        long now = System.currentTimeMillis();
        ran_at = now;
        if (!first || marked) return;
        marked = true;
        synchronized (OptGuard.class) { st().setProperty("run", String.valueOf(now)); save(); }
    }

    static synchronized void left() {
        if (!marked) return;
        marked = false;
        Properties p = st();
        p.remove("run"); p.remove("stall"); p.remove("bad");
        save();
    }

    static void threw(Throwable t) {
        String s = sig(t);
        if (cleared(s)) { unmark(); return; }
        if (hold("error", s, "the world tick hit " + t + " on its own thread", CrashReports.blame(lines(t)), false)) new Thread(() -> CrashReports.problem("Optimizations switched themselves off", String.valueOf(t), lines(t)), "openhouse optimizations report").start();
    }

    static synchronized void stalled(Throwable where) {
        List<String> ls = lines(where);
        String who = CrashReports.blame(ls);
        st().setProperty("stall", who == null ? "" : who);
        save();
        if (stall_said) return;
        stall_said = true;
        new Thread(() -> CrashReports.problem("The world on its own thread stopped moving", where.getMessage(), ls), "openhouse optimizations report").start();
    }
    static synchronized void unstalled() { st().remove("stall"); save(); }

    static synchronized void crashed(Throwable t) {
        if (t == null) return;
        Properties p = st();
        String s = sig(t);

        if (p.getProperty("held") != null && !held_now && ran_at == 0 && s.equals(p.getProperty("sig"))) { clear(s); return; }
        boolean on = ran_at != 0 && (WorldThread.running() || System.currentTimeMillis() - ran_at < 3000);
        if (!on || p.getProperty("held") != null) return;
        unmark();
        if (cleared(s)) return;
        if (smells(t) || s.equals(p.getProperty("seen"))) hold("crash", s, "the game crashed with the world on its own thread: " + t, CrashReports.blame(lines(t)), false);
        else { p.setProperty("seen", s); save(); }
    }

    static synchronized void user_set() {
        Properties p = st();
        if (p.getProperty("held") == null) return;
        p.remove("held"); p.remove("sig");
        save();
    }

    static synchronized void unmark() {
        marked = false;
        Properties p = st();
        if (p.remove("run") != null) save();
    }

    static synchronized boolean hold(String kind, String sig, String say, String who, boolean report) {
        Properties p = st();
        if (p.getProperty("held") != null) return false;

        if (!OpenHouseMod.opt_on()) { p.remove("run"); p.remove("stall"); p.remove("bad"); marked = false; save(); return false; }
        boolean named = who != null && !who.isEmpty();
        p.setProperty("held", kind + (named ? "|" + who : ""));
        if (sig != null) p.setProperty("sig", sig); else p.remove("sig");
        p.remove("run"); p.remove("stall"); p.remove("bad");
        marked = false;
        held_now = true;
        save();
        flip(false);
        OpenHouseMod.LOG.warn("optimizations switched themselves off: {}{}. they come back by themselves when the mods or OpenHouse change (or flip OpenHouse Optimizations in Options > Video)", say, named ? " (" + who + ")" : "");
        openhouse.OhCrash.note("optimizations switched themselves off (" + kind + (named ? ", " + who : "") + "): " + say);
        String why = named ? "they clashed with " + who : kind.equals("stall") ? "the game froze with them on"
                : kind.equals("jvm") ? "Java crashed with them on" : "they clashed with one of your mods";
        synchronized (CrashReports.chat) { CrashReports.chat.add("Optimizations switched off: " + why + "."); }
        if (report) new Thread(() -> CrashReports.problem("Optimizations switched themselves off", say, null), "openhouse optimizations report").start();
        return true;
    }

    static synchronized void clear(String sig) {
        Properties p = st();
        String c = p.getProperty("cleared", "");
        if (!Arrays.asList(c.split(",")).contains(sig)) p.setProperty("cleared", c.isEmpty() ? sig : c + "," + sig);
        p.remove("held"); p.remove("sig"); p.remove("seen");
        save();
        flip(true);
        OpenHouseMod.LOG.info("the same crash came back with optimizations off, so it wasn't them: they're on again");
        openhouse.OhCrash.note("optimizations back on: the crash they were switched off over happens without them too");
    }

    static synchronized boolean cleared(String sig) { return Arrays.asList(st().getProperty("cleared", "").split(",")).contains(sig); }

    static Throwable root(Throwable t) {
        for (int i = 0; i < 20 && t.getCause() != null && t.getCause() != t; i++) t = t.getCause();
        return t;
    }

    static String sig(Throwable t) {
        Throwable r = root(t);
        StringBuilder b = new StringBuilder(r.getClass().getName());
        int n = 0;
        for (StackTraceElement e : r.getStackTrace()) {
            String c = e.getClassName();
            if (c.startsWith("java.") || c.startsWith("jdk.") || c.startsWith("sun.")) continue;
            b.append('|').append(c).append('#').append(e.getMethodName());
            if (++n == 4) break;
        }
        return hash(b.toString());
    }

    static boolean smells(Throwable t) {
        for (int i = 0; i < 20 && t != null; i++, t = t.getCause() == t ? null : t.getCause()) {
            if (t instanceof ConcurrentModificationException) return true;
            StackTraceElement[] st = t.getStackTrace();
            if (st.length > 0 && st[0].getClassName().startsWith("java.util.") && (t instanceof NullPointerException || t instanceof IndexOutOfBoundsException
                    || t instanceof java.util.NoSuchElementException || t instanceof IllegalStateException)) return true;
            for (int k = 0; k < Math.min(12, st.length); k++) {
                String c = st[k].getClassName();
                if (c.startsWith("openhouse.mod.WorldThread") || c.startsWith("openhouse.mod.SplitList")) return true;
            }
        }
        return false;
    }

    static List<String> lines(Throwable t) { return new ArrayList<>(Arrays.asList(CrashReports.stack(t).split("\r?\n"))); }
}
