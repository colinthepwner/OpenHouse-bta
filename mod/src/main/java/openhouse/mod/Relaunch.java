package openhouse.mod;

import java.io.File;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

public final class Relaunch {
    private Relaunch() { }

    public static volatile File handoff;

    static volatile boolean extras, plain;

    static volatile boolean started;

    static volatile Process next;
    static boolean running() {
        Process p = next;
        if (p == null) return false;
        if (p.isAlive()) return true;
        try {
            long n = Long.parseLong(java.nio.file.Files.readString(waiter().toPath()).trim());
            return n != p.pid() && n != ProcessHandle.current().pid() && ProcessHandle.of(n).map(ProcessHandle::isAlive).orElse(false);
        }
        catch (IOException | NumberFormatException e) { return false; }
    }

    public static Process plain_again(Process dead, File packDir, String code, String name) {
        if (dead == null || dead.isAlive() || !extras || plain) return null;
        String said;
        try { said = new String(java.nio.file.Files.readAllBytes(new File(OpenHouseMod.dataDir(), "restart.log").toPath()), java.nio.charset.StandardCharsets.ISO_8859_1); }
        catch (IOException e) { said = ""; }
        if (said.contains("Loading Minecraft") || said.contains("[FabricLoader")) return null;
        plain = true;
        String first = said.trim().replaceAll("\\s+", " ");
        OpenHouseMod.LOG.warn("the restarted game stopped before it got going (exit {}: {}), trying it without OpenHouse's java options", dead.exitValue(), first.length() > 300 ? first.substring(0, 300) : first);
        openhouse.OhCrash.note("restart died at once (exit " + dead.exitValue() + "), again without our java options");
        try { return start(packDir, code, name); }
        catch (IOException e) { OpenHouseMod.LOG.warn("couldn't restart again: {}", e.toString()); return null; }
    }

    static File numbers;

    public static Process start(File packDir, String code) throws IOException { return start(packDir, code, null); }

    public static Process start(File packDir, String code, String name) throws IOException {

        PackRun.Run run = null;
        long t0 = System.nanoTime(), t1 = t0, t2 = t0;
        if (packDir != null) {
            try { PackRun.tidy_all(packDir); } catch (RuntimeException e) { OpenHouseMod.LOG.warn("couldn't tidy the old mod packs: {}", e.toString()); }
            t1 = System.nanoTime();
            run = PackRun.open(packDir);
            t2 = System.nanoTime();
        }
        List<String> cmd = command(run != null ? run.dir : packDir, code, name);
        long t3 = System.nanoTime();
        if (run != null) cmd.add(cmd.indexOf("-cp"), "-Dopenhouse.run=" + run.token);

        CrashReports.quiet_last();
        started = true;
        handoff = openhouse.gate.Speed.on("handoff") ? Handoff.make() : null;
        if (handoff != null) cmd.add(cmd.indexOf("-cp"), "-Dopenhouse.handoff=" + handoff.getAbsolutePath());
        cmd.add(cmd.indexOf("-cp"), "-Dopenhouse.waiter=" + waiter().getAbsolutePath());
        File log = new File(OpenHouseMod.dataDir(), "restart.log");
        log.getParentFile().mkdirs();
        Process p;
        try {
            p = new ProcessBuilder(cmd)
                    .directory(new File(System.getProperty("user.dir")))
                    .redirectErrorStream(true)
                    .redirectOutput(log)
                    .start();
        } catch (IOException e) {
            if (run != null) OpenHousePreLaunch.deleteTree(run.dir);
            throw e;
        }
        if (run != null) run.started(p.pid());
        next = p;
        OpenHouseMod.LOG.info("restart took {} ms here: old packs {}, run dir {}, command {}, start {}", (System.nanoTime() - t0) / 1_000_000, (t1 - t0) / 1_000_000, (t2 - t1) / 1_000_000, (t3 - t2) / 1_000_000, (System.nanoTime() - t3) / 1_000_000);
        stay_for(p);
        openhouse.OhCrash.note("restarting the game " + (name != null ? "into its " + name + " mods" : packDir == null ? "with its own mods for room " + code : "into room " + code + "'s mods"));
        if (name != null) OpenHouseMod.LOG.info("restarting with the {} mods from {}", name, packDir);
        else if (packDir == null) OpenHouseMod.LOG.info("restarting into room {} with this game's own mods", code);
        else OpenHouseMod.LOG.info("restarting with room {}'s mods from {}", code, packDir);
        return p;
    }

    static final String WAITER = System.getProperty("openhouse.waiter", "");
    private static volatile Process kid;
    private static volatile boolean hooked;

    static File waiter() {
        return !WAITER.isEmpty() ? new File(WAITER) : new File(relaunchDir(), "waiter-" + ProcessHandle.current().pid() + ".txt");
    }

    static void stay_for(Process p) {
        if (!WAITER.isEmpty()) {
            try { java.nio.file.Files.write(new File(WAITER).toPath(), Long.toString(p.pid()).getBytes(java.nio.charset.StandardCharsets.UTF_8)); } catch (IOException ignored) { }
            return;
        }
        if ("0".equals(System.getProperty("openhouse.stay"))) return;
        kid = p;
        waiter().getParentFile().mkdirs();
        try { java.nio.file.Files.write(waiter().toPath(), Long.toString(p.pid()).getBytes(java.nio.charset.StandardCharsets.UTF_8)); } catch (IOException ignored) { }
        if (hooked) return;
        hooked = true;
        Runtime.getRuntime().addShutdownHook(new Thread(Relaunch::stay, "openhouse waits for the restarted game"));
    }

    static void follow_waiter() {
        if (WAITER.isEmpty()) return;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("waiter-(\\d+)\\.txt$").matcher(WAITER);
        if (!m.find()) return;
        ProcessHandle.of(Long.parseLong(m.group(1))).ifPresent(h -> h.onExit().thenRun(() -> {
            if (!new File(WAITER).isFile()) return;
            OpenHouseMod.LOG.warn("the launcher stopped the game, closing this one too");
            Runtime.getRuntime().halt(1);
        }));
    }

    static void stay() {
        Process p = kid;
        File w = waiter();
        if (p == null || !p.isAlive()) { w.delete(); return; }
        File h = handoff;

        if (h != null && h.isFile()) try { new File(h.getPath() + ".closed").createNewFile(); } catch (IOException ignored) { }

        try { Thread.sleep(2000); } catch (InterruptedException ignored) { }
        try {
            com.sun.management.HotSpotDiagnosticMXBean hs = java.lang.management.ManagementFactory.getPlatformMXBean(com.sun.management.HotSpotDiagnosticMXBean.class);
            hs.setVMOption("MinHeapFreeRatio", "0");
            hs.setVMOption("MaxHeapFreeRatio", "1");
        } catch (Throwable ignored) { }
        System.gc();
        long pid = p.pid();
        ProcessHandle cur = p.toHandle();
        while (true) {

            while (cur.isAlive()) {
                if (pid == p.pid() && Handoff.stuck(h) && !Handoff.ready(h)) { cur.destroyForcibly(); break; }
                try { cur.onExit().get(2, java.util.concurrent.TimeUnit.SECONDS); } catch (Exception ignored) { }
            }
            long next = -1;
            try { next = Long.parseLong(new String(java.nio.file.Files.readAllBytes(w.toPath()), java.nio.charset.StandardCharsets.UTF_8).trim()); } catch (Exception ignored) { }
            java.util.Optional<ProcessHandle> nh = next > 0 && next != pid ? ProcessHandle.of(next) : java.util.Optional.empty();
            if (nh.isPresent() && nh.get().isAlive()) { pid = next; cur = nh.get(); continue; }
            break;
        }
        w.delete();

        for (int i = 0; i < 150 && openhouse.Update.busy; i++) try { Thread.sleep(100); } catch (InterruptedException ignored) { }
        Runtime.getRuntime().halt(pid == p.pid() ? p.exitValue() : 0);
    }

    static List<String> command(File packDir, String autojoin) { return command(packDir, autojoin, null); }
    static List<String> command(File packDir, String autojoin, String name) {
        boolean inPack = !OpenHouseMod.PACK.isEmpty();
        List<String> cmd = new ArrayList<>();
        cmd.add(ProcessHandle.current().info().command().orElse(
                new File(new File(System.getProperty("java.home"), "bin"), "java").getAbsolutePath()));
        String home = System.getProperty("openhouse.home");
        for (String a : ManagementFactory.getRuntimeMXBean().getInputArguments()) {
            if (a.startsWith("-Dopenhouse.again=") || a.startsWith("-Dopenhouse.autojoin=") || a.startsWith("-Dopenhouse.pack=") || a.startsWith("-Dopenhouse.home=") || a.startsWith("-Dopenhouse.run=") || a.startsWith("-Dopenhouse.numbers=")
                    || a.startsWith("-Dopenhouse.window=") || a.startsWith("-Dopenhouse.modupdate=") || a.startsWith("-agentlib:jdwp") || a.startsWith("-Xrunjdwp")) continue;
            if (a.startsWith("-Dfabric.modsFolder=") && (packDir != null || inPack)) continue;
            if (a.startsWith("-Djava.library.path=")) a = "-Djava.library.path=" + stableNatives(a.substring("-Djava.library.path=".length()));
            else if (a.startsWith("-Dorg.lwjgl.librarypath=")) a = "-Dorg.lwjgl.librarypath=" + stableNatives(a.substring("-Dorg.lwjgl.librarypath=".length()));
            cmd.add(a);
        }

        for (String k : new String[] { "minecraft.applet.TargetDirectory", "multimc.instance.title", "multimc.instance.icon" }) {
            String v = System.getProperty(k);
            boolean there = false;
            for (String c : cmd) if (c.startsWith("-D" + k + "=")) there = true;
            if (v != null && !there) cmd.add("-D" + k + "=" + v);
        }
        if (packDir != null) {

            if (home == null || home.isEmpty()) home = LocalServer.modsFolder().getAbsolutePath();
            cmd.add("-Dfabric.modsFolder=" + packDir.getAbsolutePath());
            cmd.add("-Dopenhouse.pack=" + (name != null ? name : autojoin));
            cmd.add("-Dopenhouse.home=" + home);
        } else if (inPack && home != null && !home.isEmpty()) {

            File def = new File(FabricLoader.getInstance().getGameDir().toFile(), "mods");
            if (!new File(home).getAbsoluteFile().equals(def.getAbsoluteFile())) cmd.add("-Dfabric.modsFolder=" + home);
        }
        cmd.add("-Dopenhouse.again=1");
        if (autojoin != null) cmd.add("-Dopenhouse.autojoin=" + autojoin);
        if (numbers != null) cmd.add("-Dopenhouse.numbers=" + numbers.getAbsolutePath());

        if (FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT) try {
            String st = Handoff.state();
            if (!st.startsWith("-1 -1 -1 -1 0 0")) cmd.add("-Dopenhouse.window=" + st.replace(' ', ','));
        } catch (Throwable ignored) { }

        String extra = System.getProperty("openhouse.relaunchMods", "");
        if (!extra.isEmpty()) { cmd.removeIf(c -> c.startsWith("-Dfabric.addMods=")); cmd.add("-Dfabric.addMods=" + extra); }
        OpenHost.no_b64(cmd);
        List<String> before = new ArrayList<>(cmd);
        if (!plain) steady_gc(cmd);
        String cp = stableClasspath(System.getProperty("java.class.path"));
        class_archive(cmd, cp, !plain);
        extras = cmd.stream().anyMatch(a -> !before.contains(a));
        cmd.add("-cp");
        cmd.add(cp);
        cmd.add("net.fabricmc.loader.impl.launch.knot.KnotClient");
        cmd.addAll(Arrays.asList(FabricLoader.getInstance().getLaunchArguments(false)));
        return cmd;
    }

    static void steady_gc(List<String> cmd) {
        if (!openhouse.gate.Speed.on("steadygc")) return;
        try { if (Runtime.version().feature() < 21) return; } catch (Throwable e) { return; }
        for (String a : cmd) if ((a.startsWith("-XX:+Use") && a.endsWith("GC")) || a.startsWith("-XX:+ZGenerational")) return;
        cmd.addAll(1, Arrays.asList("-XX:+IgnoreUnrecognizedVMOptions", "-XX:+UseZGC", "-XX:+ZGenerational"));
    }

    static final String ARCHIVE = "client-classes";
    static void class_archive(List<String> cmd, String cp, boolean add_ours) {
        if (!openhouse.gate.Speed.on("classarchive")) return;

        cmd.removeIf(a -> (a.startsWith("-XX:SharedArchiveFile=") || a.startsWith("-XX:ArchiveClassesAtExit=")) && a.contains(ARCHIVE)
                || a.equals("-XX:+AutoCreateSharedArchive") || a.equals("-Xlog:cds*=off"));
        if (!add_ours) return;
        for (String a : cmd) if (a.startsWith("-XX:SharedArchiveFile") || a.startsWith("-XX:ArchiveClassesAtExit") || a.startsWith("-Xshare")) return;

        if (!System.getProperty("java.vm.info", "").contains("sharing")) return;

        boolean agent = false;
        for (String a : cmd) if (a.startsWith("-javaagent") || a.startsWith("-agentpath") || a.startsWith("-agentlib")) { if (!Boolean.getBoolean("openhouse.archiveagent")) return; agent = true; }

        if (cp != null) for (String e : cp.split(java.util.regex.Pattern.quote(File.pathSeparator))) {
            File f = new File(e);
            String[] in = f.isDirectory() ? f.list() : null;
            if (in != null && in.length > 0) return;
        }
        int v;
        try { v = Runtime.version().feature(); } catch (Throwable e) { return; }
        File dir = OpenHouseMod.dataDir();
        dir.mkdirs();
        List<String> add = new ArrayList<>(Arrays.asList("-XX:+IgnoreUnrecognizedVMOptions", "-Xlog:cds*=off"));
        if (agent) add.addAll(Arrays.asList("-XX:+UnlockDiagnosticVMOptions", "-XX:+AllowArchivingWithJavaAgent"));
        if (v >= 19) {
            add.add("-XX:+AutoCreateSharedArchive");

            String name = ARCHIVE + "@" + Integer.toHexString(dir.getAbsolutePath().hashCode()) + ".jsa";
            File[] old = dir.listFiles((d, n) -> n.startsWith(ARCHIVE) && n.endsWith(".jsa") && !n.equals(name) && !n.startsWith(ARCHIVE + "-"));
            if (old != null) for (File o : old) { o.setWritable(true); o.delete(); }
            File f = new File(dir, name);
            if (!fresh(f, cp)) return;
            add.add("-XX:SharedArchiveFile=" + f.getAbsolutePath());
        } else if (v >= 13) {

            StringBuilder k = new StringBuilder(System.getProperty("java.home", "")).append('|').append(System.getProperty("java.vm.version", "")).append('|').append(cp);
            for (String a : cmd) if (a.startsWith("-XX:") || a.startsWith("-Xmx") || a.startsWith("-Xms")) k.append('|').append(a);
            String name = ARCHIVE + "-" + Integer.toHexString(k.toString().hashCode()) + ".jsa";
            File f = new File(dir, name);
            File[] old = dir.listFiles((d, n) -> n.startsWith(ARCHIVE + "-") && n.endsWith(".jsa") && !n.equals(name));
            if (old != null) for (File o : old) o.delete();
            if (!fresh(f, cp)) return;
            add.add((f.isFile() ? "-XX:SharedArchiveFile=" : "-XX:ArchiveClassesAtExit=") + f.getAbsolutePath());
        } else return;
        add.removeIf(cmd::contains);
        cmd.addAll(1, add);
    }

    static boolean fresh(File f, String cp) {
        StringBuilder b = new StringBuilder();
        if (cp != null) for (String e : cp.split(java.util.regex.Pattern.quote(File.pathSeparator))) {
            File x = new File(e);
            b.append(e).append(':').append(x.length()).append(':').append(x.lastModified()).append('\n');
        }
        File side = new File(f.getPath() + ".cp");
        String now = b.toString();
        try {
            String was = side.isFile() ? new String(java.nio.file.Files.readAllBytes(side.toPath()), java.nio.charset.StandardCharsets.UTF_8) : null;
            if (f.isFile() && !now.equals(was)) {
                f.setWritable(true);
                if (!f.delete()) { OpenHouseMod.LOG.info("class archive {} is stale and won't go: none this time", f.getName()); return false; }
                OpenHouseMod.LOG.info("class archive was for another classpath: a new one is made when this game closes");
            }
            if (!now.equals(was)) java.nio.file.Files.write(side.toPath(), now.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch (IOException e) { return !f.isFile(); }
        return true;
    }

    static File relaunchDir() {
        return new File(OpenHouseMod.dataDir(), "relaunch");
    }

    static String stableClasspath(String cp) {
        File bin = new File(FabricLoader.getInstance().getGameDir().toFile().getAbsoluteFile(), "bin");
        StringBuilder out = new StringBuilder();
        for (String e : cp.split(java.util.regex.Pattern.quote(File.pathSeparator))) {
            String use = e;
            File f = new File(e).getAbsoluteFile();
            if (f.isFile() && inside(f, bin) && !inside(f, relaunchDir())) {
                try {
                    use = keep(f, new File(relaunchDir(), "bin")).getAbsolutePath();
                } catch (IOException ex) {
                    OpenHouseMod.LOG.warn("couldn't keep a copy of {} for the restart: {}", f, ex.toString());
                }
            }
            if (out.length() > 0) out.append(File.pathSeparator);
            out.append(use);
        }
        return out.toString();
    }

    static String stableNatives(String libPath) {
        File instance = FabricLoader.getInstance().getGameDir().toFile().getAbsoluteFile().getParentFile();
        StringBuilder out = new StringBuilder();
        int n = 0;
        for (String e : libPath.split(java.util.regex.Pattern.quote(File.pathSeparator))) {
            String use = e;
            File d = new File(e).getAbsoluteFile();
            if (instance != null && d.isDirectory() && inside(d, instance) && !inside(d, relaunchDir())) {
                try {
                    File to = new File(relaunchDir(), "natives" + (n++ == 0 ? "" : "-" + n));
                    copyTree(d, to);
                    use = to.getAbsolutePath();
                } catch (IOException ex) {
                    OpenHouseMod.LOG.warn("couldn't keep a copy of {} for the restart: {}", d, ex.toString());
                }
            }
            if (out.length() > 0) out.append(File.pathSeparator);
            out.append(use);
        }
        return out.toString();
    }

    static boolean inside(File f, File dir) {
        return f.toPath().toAbsolutePath().normalize().startsWith(dir.toPath().toAbsolutePath().normalize());
    }

    static File keep(File f, File dir) throws IOException {
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("can't create " + dir);
        File to = new File(dir, f.getName());
        if (to.isFile() && to.length() == f.length() && to.lastModified() == f.lastModified()) return to;

        if (to.isFile() && to.length() == f.length() && f.getName().endsWith(".jar") && same_entries(f, to)) return to;
        java.nio.file.Files.copy(f.toPath(), to.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.COPY_ATTRIBUTES);
        return to;
    }

    static boolean same_entries(File a, File b) {
        try (java.util.zip.ZipFile x = new java.util.zip.ZipFile(a); java.util.zip.ZipFile y = new java.util.zip.ZipFile(b)) {
            if (x.size() != y.size()) return false;
            for (java.util.Enumeration<? extends java.util.zip.ZipEntry> en = x.entries(); en.hasMoreElements(); ) {
                java.util.zip.ZipEntry p = en.nextElement(), q = y.getEntry(p.getName());
                if (q == null || p.getCrc() != q.getCrc() || p.getSize() != q.getSize()) return false;
            }
            return true;
        } catch (IOException e) { return false; }
    }

    static void copyTree(File from, File to) throws IOException {
        File[] kids = from.listFiles();
        if (kids == null) return;
        for (File k : kids) {
            if (k.isDirectory()) copyTree(k, new File(to, k.getName()));
            else keep(k, to);
        }
    }
}
