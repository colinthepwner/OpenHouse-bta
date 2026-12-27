package openhouse.mod;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import openhouse.Rtc;
import openhouse.Update;
import openhouse.UpdateSwap;
import openhouse.Version;

public final class OpenHost {
    private OpenHost() { }

    static final String UPDATE_COPY = "OpenHost-update.jar";
    @SuppressWarnings("unused") private static Process swap;
    private static volatile Process server;
    private static volatile OutputStream serverIn;

    public static void main(String[] args) throws Exception {
        boolean noUpdate = false;
        List<String> pass = new ArrayList<>();
        for (String a : args) {
            if (a.equals("--no-update")) noUpdate = true;
            else pass.add(a);
        }
        File self = Rtc.self();
        File here = serverFolder(self, args);
        File data = new File(here, "openhouse");
        crashReports(here);
        say("OpenHost " + Version.VERSION + ": a Better than Adventure server that players join by room code");
        say("Server folder: " + here);
        removeUpdateCopy(self);
        if (!noUpdate && System.getenv("OPENHOUSE_UPDATED") == null && selfUpdate(self, data, here, args)) return;

        noDialogs = pass.contains("nogui") || pass.contains("--nogui");
        ver = version(here, self);
        say("BTA " + ver.name + " server");
        if (!safeToStart(here, pass)) System.exit(1);

        for (String n : new String[] { "banned-players.txt", "banned-ips.txt", "white-list.txt" }) {
            File f = new File(here, n);
            try { if (!f.exists()) f.createNewFile(); } catch (IOException ignored) { }
        }

        openhouse.OpenHostList.add(here);

        File lib = new File(data, "lib");
        File serverJar;
        List<File> loader;
        try {
            Consumer<String> status = progress();
            String own = Rtc.adoptBtaServer(lib, here, self);
            if (own != null) say("Using this folder's own BTA server (" + own + "), no download needed");
            serverJar = Rtc.btaServer(lib, ver.name, status);
            loader = ver.beta() ? Rtc.betaLoader(lib, status) : Rtc.babricLoader(lib, status);
            List<File> slf = Rtc.slf4jFor(serverJar, lib, status);
            loader.addAll(slf);
            old_log = !slf.isEmpty();
        } catch (IOException e) {
            report(here, new openhouse.OhCrash.Report("OpenHost", "Couldn't get the server ready").error(e), true);
            say("Can't get the server ready: " + e.getMessage());
            say("(It needs the internet the first time, to download BTA's server and the mod loader. Try again in a moment.)");
            System.exit(1);
            return;
        }
        if (!ver.is8()) old_args(here, pass, ver.beta());
        File mods = new File(here, "mods");
        if (!mods.isDirectory() && !mods.mkdirs()) say("(can't create " + mods + ", starting without a mods folder)");

        ClientCut.GAME = serverJar;
        if (!ver.beta()) set_aside_beta_fabric(mods);
        setAsideServerCrashers(mods, data);

        new File(here, "texturepacks").mkdirs();

        String ui = uiMode(here, pass);
        boolean console = hasTerminal() || System.getenv("OPENHOST_CONSOLE") != null;

        boolean askedNogui = pass.contains("nogui") || pass.contains("--nogui");
        if (ui.equals("console") && !console && !askedNogui && !java.awt.GraphicsEnvironment.isHeadless()) {
            if (relaunchInConsole(self, here, args)) return;

            say("Couldn't open a terminal for the console look, so using the OpenHost window this time");
            ui = "modern";
        }
        File flat = null;
        if (ui.equals("modern")) {
            try { flat = Rtc.flatLaf(lib, progress()); } catch (IOException e) { say("(the window will look plainer: " + e.getMessage() + ")"); }
        }

        if (!ui.equals("classic") && !pass.contains("nogui") && !pass.contains("--nogui")) pass.add(0, "nogui");

        int exit;
        boolean first = true, wasUp = System.getenv("OPENHOUSE_RESTARTED") != null;

        boolean can_update = !noUpdate && (!self.getName().equals(UPDATE_COPY) || System.getenv("OPENHOUSE_PARENT_UPDATES") != null);
        while (true) {
            applyModChanges(here);
            forget(data, mods, ServerHalp.ensure(mods, ver.name, ver.beta()));
            HERE = here;
            state("starting");
            List<String> cmd = new ArrayList<>();
            cmd.add(javaBinary());

            String mem = memorySetting(here);
            for (String o : jvmOptions()) if (mem == null || !(o.startsWith("-Xmx") || o.startsWith("-Xms"))) cmd.add(o);
            if (mem != null) {
                cmd.add("-Xmx" + mem);
                say("Server memory: " + mem.replace("G", " GB").replace("M", " MB") + " (" + MEMORY_KEY + " in server.properties)");
            }
            OpenHost.no_b64(cmd);
            server_jvm(cmd, data);
            sort_mods(self, mods, data, loader, serverJar);
            cmd.addAll(modOptions(self, mods, data));
            cmd.add("-Dopenhouse.openhost=" + Version.VERSION);
            if (can_update) cmd.add("-Dopenhouse.openhost.canUpdate=true");
            if (!ui.equals("console")) cmd.add("-Dopenhouse.openhost.gui=" + ui);
            if (console) cmd.add("-Dopenhouse.openhost.console=1");
            cmd.add("-Dopenhouse.parentPid=" + ProcessHandle.current().pid());

            if (wasUp) cmd.add("-Dopenhouse.openhost.restarted=true");
            cmd.add("-cp");
            StringBuilder cp = new StringBuilder();
            for (File f : loader) cp.append(f.getAbsolutePath()).append(File.pathSeparator);
            if (flat != null) cp.append(flat.getAbsolutePath()).append(File.pathSeparator);
            File sql = ServerHalp.driver(mods, lib, progress());
            if (sql != null) cp.append(sql.getAbsolutePath()).append(File.pathSeparator);
            cp.append(serverJar.getAbsolutePath());
            cmd.add(cp.toString());
            cmd.add("net.fabricmc.loader.impl.launch.knot.KnotServer");
            cmd.addAll(pass);

            ProcessBuilder pb = new ProcessBuilder(cmd).directory(here).redirectErrorStream(true)
                    .redirectInput(ProcessBuilder.Redirect.PIPE);
            Process p = pb.start();
            server = p;
            serverIn = p.getOutputStream();
            List<String> startLines = new ArrayList<>();
            boolean[] up = { false }, crashed = { false }, crashedRunning = { false };
            List<String> tail = new ArrayList<>();
            Thread echo = echoOutput(p, startLines, up, crashed, tail, crashedRunning);
            if (old_log) tailLog(new File(here, "logs/latest.log"), p, startLines, up, crashed, tail, crashedRunning);
            if (first) {
                forwardConsole();
                watchControl(here);
                Runtime.getRuntime().addShutdownHook(new Thread(OpenHost::stopServer, "OpenHost stop"));
                first = false;
            }
            exit = p.waitFor();
            state(null);
            echo.join(5000);
            server = null;
            synchronized (startLines) { wasUp |= up[0]; }
            if (exit == RESTART_EXIT) { say("Restarting the server..."); continue; }
            if (exit == UPDATE_EXIT) {

                if (System.getenv("OPENHOUSE_PARENT_UPDATES") != null) System.exit(UPDATE_EXIT);
                String[] nx = take_next(data, Version.VERSION);
                if (nx != null && self.isFile() && !self.getName().equals(UPDATE_COPY)) {
                    say("Updating OpenHost to " + nx[0] + " (nobody's on)...");
                    try { run_new(self, data, here, args, new File(nx[1]), nx[0], true); }
                    catch (Exception e) { say("(couldn't start OpenHost " + nx[0] + ": " + e + ", carrying on with " + Version.VERSION + ")"); }
                }
                say("Starting the server again...");
                continue;
            }
            boolean diedStarting;
            synchronized (startLines) { diedStarting = !up[0] && crashed[0]; }
            List<String> sl;
            synchronized (startLines) { sl = new ArrayList<>(startLines); }

            boolean no_halp = diedStarting && ServerHalp.missing(sl) && !ServerHalp.has_halp(ServerHalp.jars(mods));
            Set<String> no_sql = new java.util.LinkedHashSet<>();
            if (diedStarting && !no_halp && ServerHalp.after_sqlite(mods, sl, no_sql)) {
                report(here, new openhouse.OhCrash.Report("OpenHost", "The server couldn't start").bta(btaVer(serverJar)).mods(mods)
                        .trace(openhouse.OhCrash.story(sl, 200)).log(sl, 600), false);
                openhouse.OhCrash.settle();
                forget(data, mods, no_sql);
                if (++failedStarts <= 15) { say("Starting again..."); continue; }
            }
            if (diedStarting) {
                report(here, new openhouse.OhCrash.Report("OpenHost", "The server couldn't start").bta(btaVer(serverJar)).mods(mods)
                        .trace(openhouse.OhCrash.story(sl, 200)).blame(no_halp ? null : blameStart(mods, sl)).log(sl, 600), false);
                openhouse.OhCrash.settle();
            }
            if (no_halp && ++failedStarts <= 15) {
                Set<String> want = new java.util.LinkedHashSet<>();
                if (ServerHalp.after_crash(mods, ver.name, ver.beta(), sl, want)) { forget(data, mods, want); say("Starting again..."); continue; }
                break;
            }
            if (diedStarting && ++failedStarts <= 15 && setAsideCulprits(mods, startLines)) { say("Starting again..."); continue; }
            if (crashedRunning[0] && exit != RESTART_EXIT) {
                List<String> tl;
                synchronized (startLines) { tl = new ArrayList<>(tail); }
                report(here, new openhouse.OhCrash.Report("OpenHost", "The server crashed while running").bta(btaVer(serverJar)).mods(mods)
                        .trace(openhouse.OhCrash.story(tl, 200)).log(tl, 400), false);
                openhouse.OhCrash.settle();
                if (++runningCrashes <= 5 && setAsideRunningCrash(mods, tail)) { say("Starting again..."); continue; }
            }
            break;
        }
        System.exit(exit);
    }

    private static int failedStarts, runningCrashes;

    static void crashReports(File here) {
        openhouse.OhCrash.journalDir(here);
        openhouse.OhCrash.enabled(here);
        openhouse.OhCrash.sendPending(here);
        openhouse.OhCrash.section("OpenHost", () -> {
            StringBuilder b = new StringBuilder();
            b.append("Folder: ").append(here.getName()).append(", ui ").append(uiMode(here, new ArrayList<>())).append(", memory setting ").append(memorySetting(here)).append('\n');
            b.append("Starts that failed: ").append(failedStarts).append(", crashes while running: ").append(runningCrashes).append('\n');
            File[] off = new File(here, "mods").listFiles((d, n) -> n.endsWith(".disabled"));
            if (off != null && off.length > 0) { b.append("Set aside:"); for (File f : off) b.append(' ').append(f.getName()); b.append('\n'); }
            return b.toString();
        });
        openhouse.OhCrash.section("Players who joined (their own games)", () -> {
            File d = new File(here, "openhouse/players-diag.txt");
            return openhouse.OhCrash.readText(d);
        });
        openhouse.OhCrash.section("Malware check", () -> openhouse.ModScan.text(new File(here, "mods")));

        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            report(here, new openhouse.OhCrash.Report("OpenHost", "OpenHost itself crashed (" + t.getName() + ")").error(e).mods(new File(here, "mods")), true);
            e.printStackTrace();
            if (t.getName().equals("main")) System.exit(1);
        });
        openhouse.ModScan.warnAsync(new File(here, "mods"), OpenHost::say);

        Runnable quiet = () -> openhouse.OhCrash.flushSoft(here, new openhouse.OhCrash.Report("OpenHost", "Things went wrong quietly").mods(new File(here, "mods")), true);
        openhouse.OhCrash.softTimer(quiet);
        Runtime.getRuntime().addShutdownHook(new Thread(quiet, "OpenHost quiet problems"));
    }

    static String btaVer(File jar) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\d+(?:\\.\\d+)+(?:_\\d+)?").matcher(jar.getName());
        return m.find() ? m.group() : jar.getName();
    }

    static void report(File here, openhouse.OhCrash.Report r, boolean wait) {
        try { openhouse.OhCrash.send(here, r, wait); } catch (Throwable ignored) { }
    }

    static String blameStart(File mods, List<String> lines) {
        try {
            File[] jars = mods.listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".jar"));
            if (jars == null) return null;
            Map<String, String> why = new java.util.LinkedHashMap<>();
            Set<String> bad = ModCrash.culprits(lines, ModCrash.idsOf(java.util.Arrays.asList(jars)), new java.util.HashSet<>(left_out().keySet()), why);
            List<String> out = new ArrayList<>();
            for (String id : bad) out.add(why.containsKey(id) ? id + " (breaks " + why.get(id) + ")" : id);
            return out.isEmpty() ? null : String.join(", ", out);
        } catch (Throwable t) { return null; }
    }

    static Thread echoOutput(Process p, List<String> startLines, boolean[] up, boolean[] crashed, List<String> tail, boolean[] crashedRunning) {
        Thread t = new Thread(() -> {
            try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                String l;
                while ((l = r.readLine()) != null) take(l, p, startLines, up, crashed, tail, crashedRunning);
            } catch (IOException ignored) { }
            System.out.flush();
        }, "OpenHost server output");
        t.setDaemon(true);
        t.start();
        return t;
    }

    static void take(String l, Process p, List<String> startLines, boolean[] up, boolean[] crashed, List<String> tail, boolean[] crashedRunning) {
        System.out.println(l);
        openhouse.OhCrash.soft(l);
        synchronized (startLines) {
            if (up[0]) {
                tail.add(l);
                if (tail.size() > 400) tail.remove(0);
                if (l.contains(openhouse.mod.server.ServerRoom.CRASH_MARKER)) crashedRunning[0] = true;
                return;
            }
            if (l.contains("Done (") && l.contains("For help")) { up[0] = true; startLines.clear(); state("up"); return; }
            startLines.add(l);
            if (startLines.size() > 4000) startLines.remove(0);
            if (!crashed[0] && ModCrash.failedStartLine(l)) {
                crashed[0] = true;
                Thread k = new Thread(() -> {
                    try { Thread.sleep(5000); } catch (InterruptedException ignored) { }
                    if (p.isAlive()) p.destroyForcibly();
                }, "OpenHost end failed start");
                k.setDaemon(true);
                k.start();
            }
        }
    }

    static volatile boolean old_log;
    static void tailLog(File f, Process p, List<String> startLines, boolean[] up, boolean[] crashed, List<String> tail, boolean[] crashedRunning) {
        long from = f.length();
        Thread t = new Thread(() -> {
            long at = from;
            StringBuilder part = new StringBuilder();
            while (p.isAlive()) {
                try {
                    long n = f.length();
                    if (n < at) at = 0;
                    if (n > at) {
                        try (java.io.RandomAccessFile r = new java.io.RandomAccessFile(f, "r")) {
                            r.seek(at);
                            byte[] b = new byte[(int) Math.min(n - at, 1 << 20)];
                            r.readFully(b);
                            at += b.length;
                            part.append(new String(b, StandardCharsets.UTF_8));
                        }
                        int nl;
                        while ((nl = part.indexOf("\n")) >= 0) {
                            String l = part.substring(0, nl).replace("\r", "");
                            part.delete(0, nl + 1);
                            take(l, p, startLines, up, crashed, tail, crashedRunning);
                        }
                    }
                    Thread.sleep(250);
                } catch (InterruptedException e) { return; } catch (IOException ignored) { }
            }
        }, "OpenHost server log");
        t.setDaemon(true);
        t.start();
    }

    static boolean setAsideRunningCrash(File mods, List<String> tail) {
        List<String> t;
        synchronized (tail) { t = new ArrayList<>(tail); }

        int end = t.size();
        for (int k = 0; k < t.size(); k++) if (t.get(k).contains(openhouse.mod.server.ServerRoom.CRASH_MARKER)) { end = k; break; }
        int from = 0;
        for (int k = end - 1; k >= 0; k--) if (t.get(k).contains("/ERROR]")) { from = k; break; }
        List<String> story = t.subList(from, end);
        File[] jars = mods.listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".jar"));
        Map<String, List<File>> byId = ModCrash.idsOf(jars == null ? java.util.Collections.<File>emptyList() : java.util.Arrays.asList(jars));
        String id = ModCrash.crashMod(story, byId);
        if (id == null) { say("The server crashed. The error is above. (No mod in mods/ to blame for it.)"); return false; }
        if (relearn(byId, id, story)) return true;
        if (!ModCrash.clientOnlyCrash(story)) {
            say("The server crashed in the mod " + id + ". The error is above. It may hold blocks or items of your world, so it's left in: update or remove it yourself.");
            return false;
        }
        boolean any = false;
        for (File j : byId.getOrDefault(id, java.util.Collections.emptyList())) {

            String[] iv = ServerCopy.id_version(j);
            if (iv != null && DATA != null) {
                leave_out(iv);
                PLANS.remove(j.getAbsoluteFile());
                any = true;
                say("mods/" + j.getName() + " (" + id + ") crashed the server reaching for a part of the game only players have. It's for players' own games: left out of the server, players still get it.");
                continue;
            }
            File off = new File(mods, j.getName() + ".disabled");
            if (off.exists()) off.delete();
            if (j.renameTo(off)) {
                any = true;
                say("mods/" + j.getName() + " (" + id + ") crashed the server reaching for a part of the game only players have. It's for players' own games. Set it aside as " + off.getName() + ".");
            }
        }
        return any;
    }

    static final Map<File, ServerCopy.Plan> PLANS = new java.util.LinkedHashMap<>();
    static File DATA;

    static File learnFile() { return new File(DATA, "server-copies.properties"); }
    static File leftOutFile() { return new File(DATA, "server-left-out.properties"); }

    static void set_aside_unreadable(File mods) {
        File[] jars = mods.listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".jar"));
        if (jars == null) return;
        for (File j : jars) {
            boolean src = openhouse.vt.Twice.no_code(j);
            if (!src) try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(j)) { continue; } catch (IOException bad) { }
            File off = new File(mods, j.getName() + ".disabled");
            if (off.exists()) off.delete();
            if (src) {
                if (j.renameTo(off)) say("mods/" + j.getName() + " is only a mod's source code, it can't run. Set it aside as " + off.getName() + ". Put the mod's other jar in if it isn't there.");
                else say("mods/" + j.getName() + " is only a mod's source code, and it can't be renamed. Take it out of mods/.");
                continue;
            }
            if (j.renameTo(off)) say("mods/" + j.getName() + " isn't a mod file the game can open (a download that didn't finish?). Set it aside as " + off.getName() + ".");
            else say("mods/" + j.getName() + " isn't a mod file the game can open, and it can't be renamed. Take it out of mods/.");
        }
    }

    static void set_aside_beta_fabric(File mods) {
        File[] jars = mods.listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".jar"));
        if (jars != null) for (File j : jars) {
            if (!BetaFab.look(j)) continue;
            File off = new File(mods, j.getName() + ".disabled");
            if (off.exists()) off.delete();
            if (j.renameTo(off)) say("mods/" + j.getName() + " is a Fabric mod for plain Beta 1.7.3, it can't run in BTA. Set it aside as " + off.getName() + ".");
            else say("mods/" + j.getName() + " is a Fabric mod for plain Beta 1.7.3 and can't be renamed. Take it out of mods/.");
        }
    }

    static void setAsideServerCrashers(File mods, File data) {
        DATA = data;
        ServerCopy.CACHE = new File(data, "server-copies-cache.txt");
        set_aside_unreadable(mods);
        if (Boolean.getBoolean("openhouse.allServerMods")) return;
        File[] jars = mods.listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".jar"));
        if (jars == null) return;
        Arrays.sort(jars);
        boolean trim = !"false".equals(System.getProperty("openhouse.trimMods"));
        Map<String, Set<String>> learned = ServerCopy.learned(learnFile());
        for (File j : jars) {
            if (UpdateSwap.isOpenHouseMod(j)) continue;
            String why = ClientCode.serverCrasher(j);
            String[] iv = ServerCopy.id_version(j);
            ServerCopy.Plan p = trim ? ServerCopy.plan(j, iv == null ? null : learned.get(iv[0] + "@" + iv[1])) : null;
            if (p != null && (why == null || !p.mixins.isEmpty())) {
                PLANS.put(j.getAbsoluteFile(), p);
                say("mods/" + j.getName() + ": the server runs it without what only players' games can run (" + p.describe() + "). Players still get the whole mod.");
                continue;
            }
            if (why == null) continue;
            if (iv != null) { leave_out(iv); say("mods/" + j.getName() + " is for players' own games: " + why + ", which a server hasn't got. Left out of the server; players still get it."); continue; }
            File off = new File(mods, j.getName() + ".disabled");
            if (off.exists()) off.delete();
            if (j.renameTo(off))
                say("mods/" + j.getName() + " is for players' own games: " + why + ", which a server hasn't got, so it would crash the server as soon as it ran. Set it aside as " + off.getName() + ".");
            else
                say("mods/" + j.getName() + " can't run on a server (" + why + "), and it can't be renamed. Take it out of mods/.");
        }
    }

    static Map<String, String> left_out() {
        java.util.Properties p = new java.util.Properties();
        File f = leftOutFile();
        if (DATA != null && f.isFile()) try (java.io.Reader r = new java.io.InputStreamReader(new java.io.FileInputStream(f), StandardCharsets.UTF_8)) { p.load(r); } catch (IOException ignored) { }
        Map<String, String> out = new java.util.LinkedHashMap<>();
        for (String k : p.stringPropertyNames()) out.put(k, p.getProperty(k));
        return out;
    }

    static void leave_out(String[] iv) {
        if (DATA == null) return;
        Map<String, String> all = left_out();
        all.put(iv[0], iv[1]);
        write_left_out(all);
    }

    static void forget(File data, File mods, Set<String> ids) {
        if (ids.isEmpty()) return;
        DATA = data;
        Map<String, String> all = left_out();
        if (all.keySet().removeAll(ids)) write_left_out(all);
        ServerCopy.forget(learnFile(), ids);
        for (java.util.Iterator<File> it = PLANS.keySet().iterator(); it.hasNext(); ) {
            String[] iv = ServerCopy.id_version(it.next());
            if (iv != null && ids.contains(iv[0])) it.remove();
        }
    }

    static void write_left_out(Map<String, String> all) {
        StringBuilder b = new StringBuilder("# Mods in mods/ for players' own games only: players still get them, the server runs without them.\n"
                + "# mod id = version (a newer version gets tried again). Delete a line (or this file) to try one on the server.\n");
        for (Map.Entry<String, String> e : all.entrySet()) b.append(e.getKey()).append('=').append(e.getValue()).append('\n');
        try { DATA.mkdirs(); java.nio.file.Files.write(leftOutFile().toPath(), b.toString().getBytes(StandardCharsets.UTF_8)); } catch (IOException ignored) { }
    }

    static boolean is_left_out(File j, Map<String, String> lo) {
        if (lo.isEmpty()) return false;
        String[] iv = ServerCopy.id_version(j);
        return iv != null && iv[1].equals(lo.get(iv[0]));
    }

    static boolean relearn(Map<String, List<File>> byId, String id, List<String> story) {
        Set<String> f = ServerCopy.client_frames(story, ModCrash.classIndex(byId)).get(id);
        boolean any = false;
        if (f != null) for (File j : byId.getOrDefault(id, java.util.Collections.emptyList())) any |= relearn(j, id, f);
        return any;
    }

    static boolean relearn(File j, String id, Set<String> what) {
        String[] iv = ServerCopy.id_version(j);
        if (DATA == null || iv == null || "false".equals(System.getProperty("openhouse.trimMods")) || !ServerCopy.learn(learnFile(), iv[0], iv[1], what)) return false;
        ServerCopy.Plan p = ServerCopy.plan(j, ServerCopy.learned(learnFile()).get(iv[0] + "@" + iv[1]));
        if (p == null) return false;
        PLANS.put(j.getAbsoluteFile(), p);
        say("mods/" + j.getName() + " (" + id + "): part of it is for players' own games, so the server runs it without that (" + p.describe() + "). Players still get the whole mod.");
        return true;
    }

    static boolean setAsideCulprits(File mods, List<String> lines) {
        File[] jars = mods.listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".jar"));
        if (jars == null || jars.length == 0) return false;
        Map<String, List<File>> byId = ModCrash.idsOf(java.util.Arrays.asList(jars));
        Set<String> bad;
        Map<String, String> why = new java.util.LinkedHashMap<>();
        Map<String, Set<String>> lf;

        Set<String> gone = new java.util.HashSet<>(left_out().keySet());
        synchronized (lines) { bad = ModCrash.culprits(new ArrayList<>(lines), byId, gone, why); lf = ServerCopy.load_failures(new ArrayList<>(lines));
            for (Map.Entry<String, Set<String>> e : ServerCopy.client_frames(new ArrayList<>(lines), ModCrash.classIndex(byId)).entrySet()) lf.computeIfAbsent(e.getKey(), k -> new java.util.LinkedHashSet<>()).addAll(e.getValue()); }
        boolean any = false;
        for (String id : bad) {
            for (File j : byId.getOrDefault(id, java.util.Collections.emptyList())) {
                String[] iv = ServerCopy.id_version(j);

                if (lf.containsKey(id) && relearn(j, id, lf.get(id))) { any = true; continue; }

                if (why.get(id) == null && iv != null && DATA != null) {
                    leave_out(iv);
                    PLANS.remove(j.getAbsoluteFile());
                    any = true;
                    String r;
                    synchronized (lines) { r = ModCrash.refused(new ArrayList<>(lines), id); }
                    if (r != null && r.startsWith("made")) say("mods/" + j.getName() + " (" + id + ") is " + r + ", not this game. Left out of the server; players still get it, and their games leave it out too if it doesn't fit them.");
                    else if (r != null) say("mods/" + j.getName() + " (" + id + ") " + r + ", which this server runs without. Left out of the server; players still get it.");
                    else say("mods/" + j.getName() + " (" + id + ") stops the server from starting (what it hit is above). Left out of the server, players still get it.");
                    continue;
                }
                File off = new File(mods, j.getName() + ".disabled");
                if (off.exists()) off.delete();
                if (j.renameTo(off)) {
                    any = true;
                    String v = why.get(id);
                    if (v != null) say("mods/" + j.getName() + " (" + id + ") breaks " + v + ": both change the same part of the game. Set it aside as " + off.getName() + ". Put it back once one of them updates.");
                    else say("mods/" + j.getName() + " (" + id + ") stops the server from starting (what it hit is above). Set it aside as " + off.getName() + ".");
                } else {
                    say("mods/" + j.getName() + " (" + id + ") stops the server from starting, and it can't be renamed. Take it out of mods/.");
                }
            }
        }
        return any;
    }

    public static final int RESTART_EXIT = 75;

    public static final int UPDATE_EXIT = 76;

    public static final String MEMORY_KEY = "openhost-memory";

    static String memorySetting(File here) {
        File f = new File(here, "server.properties");
        if (!f.isFile()) return null;
        java.util.Properties p = new java.util.Properties();
        try (java.io.FileInputStream in = new java.io.FileInputStream(f)) { p.load(in); } catch (IOException e) { return null; }
        return memoryValue(p.getProperty(MEMORY_KEY, ""));
    }

    public static String memoryValue(String v) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?i)^\\s*(\\d{1,6})\\s*([gm])b?\\s*$").matcher(v == null ? "" : v);
        if (!m.matches()) return null;
        long n = Long.parseLong(m.group(1));
        boolean g = m.group(2).equalsIgnoreCase("g");
        if ((g ? n * 1024 : n) < 512) return null;
        return n + (g ? "G" : "M");
    }

    static String uiMode(File here, List<String> pass) {
        if (pass.contains("nogui") || pass.contains("--nogui") || java.awt.GraphicsEnvironment.isHeadless()) return "console";
        String v = "modern";
        File f = new File(here, "server.properties");
        if (f.isFile()) {
            java.util.Properties p = new java.util.Properties();
            try (java.io.FileInputStream in = new java.io.FileInputStream(f)) { p.load(in); v = p.getProperty("openhost-ui", v); } catch (IOException ignored) { }
        }
        v = v.trim().toLowerCase(java.util.Locale.ROOT);
        return v.equals("classic") || v.equals("console") ? v : "modern";
    }

    static boolean relaunchInConsole(File self, File here, String[] args) {
        if (!System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("win")) return relaunchInTerminal(self, here, args);
        try {
            List<String> cmd = new ArrayList<>(Arrays.asList("cmd", "/c", "start", "\"OpenHost\""));
            cmd.add(new File(new File(System.getProperty("java.home"), "bin"), "java.exe").getPath());
            cmd.addAll(jvmOptions());
            cmd.add("-jar");
            cmd.add(self.getAbsolutePath());
            cmd.addAll(Arrays.asList(args));
            ProcessBuilder pb = new ProcessBuilder(cmd).directory(here);
            pb.environment().put("OPENHOST_CONSOLE", "1");
            pb.environment().put("OPENHOUSE_UPDATED", "1");
            pb.start();
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private static final String[][] TERMINALS = {
        { "x-terminal-emulator", "-e" },
        { "gnome-terminal", "--" },
        { "kgx", "--" },
        { "ptyxis", "--" },
        { "konsole", "-e" },
        { "xfce4-terminal", "-x" },
        { "mate-terminal", "-x" },
        { "lxterminal", "-e" },
        { "tilix", "-e" },
        { "kitty" },
        { "alacritty", "-e" },
        { "foot" },
        { "wezterm", "start", "--" },
        { "xterm", "-e" },
    };
    private static final Set<String> ONE_STRING = new java.util.HashSet<>(Arrays.asList("lxterminal", "tilix"));

    static boolean relaunchInTerminal(File self, File here, String[] args) {
        boolean mac = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("mac");
        File script = new File(new File(here, "openhouse"), mac ? "OpenHost.command" : "console.sh");
        try {
            StringBuilder run = new StringBuilder(shq(new File(new File(System.getProperty("java.home"), "bin"), "java").getPath()));
            for (String o : jvmOptions()) run.append(' ').append(shq(o));
            run.append(" -jar ").append(shq(self.getAbsolutePath()));
            for (String a : args) run.append(' ').append(shq(a));
            String text = "#!/bin/sh\n"
                    + "cd " + shq(here.getAbsolutePath()) + " || exit 1\n"
                    + "OPENHOST_CONSOLE=1; OPENHOUSE_UPDATED=1; export OPENHOST_CONSOLE OPENHOUSE_UPDATED\n"
                    + run + "\n"
                    + "code=$?\n"
                    + "if [ \"$code\" -ne 0 ]; then echo; echo \"OpenHost stopped (exit code $code). Press Enter to close this window.\"; read reply; fi\n";
            script.getParentFile().mkdirs();
            java.nio.file.Files.write(script.toPath(), text.getBytes(StandardCharsets.UTF_8));
            script.setExecutable(true, false);
        } catch (IOException e) {
            say("(couldn't write " + script + ": " + e.getMessage() + ")");
            return false;
        }
        if (mac) return startTerminal(Arrays.asList("open", "-a", "Terminal", script.getAbsolutePath()));
        List<String[]> order = new ArrayList<>();
        String mine = System.getenv("TERMINAL");
        if (mine != null && !mine.trim().isEmpty()) {
            String name = new File(mine.trim()).getName();
            String[] known = null;
            for (String[] t : TERMINALS) if (t[0].equals(name)) known = t;
            String[] t = known == null ? new String[] { mine.trim(), "-e" } : known.clone();
            t[0] = mine.trim();
            order.add(t);
        }
        order.addAll(Arrays.asList(TERMINALS));
        for (String[] t : order) {
            List<String> cmd = new ArrayList<>(Arrays.asList(t));
            if (ONE_STRING.contains(new File(t[0]).getName())) cmd.add("sh " + shq(script.getAbsolutePath()));
            else { cmd.add("sh"); cmd.add(script.getAbsolutePath()); }
            if (startTerminal(cmd)) {
                say("Opened " + new File(t[0]).getName() + " for the console look");
                return true;
            }
        }
        return false;
    }

    private static boolean startTerminal(List<String> cmd) {
        try {
            Process p = new ProcessBuilder(cmd)
                    .redirectInput(ProcessBuilder.Redirect.INHERIT)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start();
            if (!p.waitFor(1500, java.util.concurrent.TimeUnit.MILLISECONDS)) return true;
            return p.exitValue() == 0;
        } catch (IOException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    static String shq(String s) {
        return "'" + s.replace("'", "'\\''") + "'";
    }

    static void say(String s) {
        openhouse.OhCrash.note(s);
        System.out.println("[OpenHost] " + s);
        System.out.flush();
    }

    private static Consumer<String> progress() {
        return s -> { if (Rtc.coarseProgress(s)) say(s); };
    }

    private static String javaBinary() {
        File bin = new File(System.getProperty("java.home"), "bin");
        File javaw = new File(bin, "javaw.exe");
        return !hasTerminal() && javaw.isFile() ? javaw.getPath() : new File(bin, "java").getPath();
    }

    static boolean hasTerminal() {
        java.io.Console c = System.console();
        if (c == null) return false;
        try {
            return (Boolean) java.io.Console.class.getMethod("isTerminal").invoke(c);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return true;
        }
    }

    static File serverFolder(File self, String[] args) {
        File cwd = new File(System.getProperty("user.dir")).getAbsoluteFile();
        File jarDir = self.getAbsoluteFile().getParentFile();
        if (jarDir == null || same(cwd, jarDir)) return cwd;
        if (args.length > 0 || hasTerminal() || System.getenv("OPENHOST_CONSOLE") != null) return cwd;
        boolean desktopPlace = cwd.getParentFile() == null || same(cwd, new File(System.getProperty("user.home", "")));
        if (!desktopPlace && new File(cwd, "server.properties").isFile()) return cwd;
        if (!java.nio.file.Files.isWritable(jarDir.toPath()) || under(jarDir, new File(System.getProperty("java.io.tmpdir", "")))) return cwd;
        return jarDir;
    }

    private static boolean same(File a, File b) {
        try { return a.getCanonicalFile().equals(b.getCanonicalFile()); } catch (IOException e) { return a.getAbsoluteFile().equals(b.getAbsoluteFile()); }
    }

    private static boolean under(File f, File dir) {
        if (dir.getPath().isEmpty()) return false;
        try {
            File d = dir.getCanonicalFile();
            for (File p = f.getCanonicalFile(); p != null; p = p.getParentFile()) if (p.equals(d)) return true;
        } catch (IOException ignored) { }
        return false;
    }

    static final String NO_B64 = "-XX:-UseBASE64Intrinsics";
    static void no_b64(List<String> cmd) {
        if (!cmd.contains(NO_B64)) cmd.add(1, NO_B64);
    }

    static final String[] SERVER_GC = {
            "-XX:+IgnoreUnrecognizedVMOptions", "-XX:+UseG1GC", "-XX:+ParallelRefProcEnabled", "-XX:MaxGCPauseMillis=200",
            "-XX:+UnlockExperimentalVMOptions", "-XX:+DisableExplicitGC", "-XX:G1NewSizePercent=30", "-XX:G1MaxNewSizePercent=40",
            "-XX:G1HeapRegionSize=8M", "-XX:G1ReservePercent=20", "-XX:G1HeapWastePercent=5", "-XX:G1MixedGCCountTarget=4",
            "-XX:InitiatingHeapOccupancyPercent=15", "-XX:G1MixedGCLiveThresholdPercent=90", "-XX:G1RSetUpdatingPauseTimePercent=5",
            "-XX:SurvivorRatio=32", "-XX:+PerfDisableSharedMem", "-XX:MaxTenuringThreshold=1" };

    static void server_jvm(List<String> cmd, File data) {
        boolean own_gc = false;
        for (String a : cmd) if (a.startsWith("-XX:+Use") && a.endsWith("GC")) own_gc = true;
        List<String> add = new ArrayList<>();
        if (!own_gc) java.util.Collections.addAll(add, SERVER_GC);
        try {
            if (Runtime.version().feature() >= 19 && data != null) {
                data.mkdirs();

                String name = "server-classes-" + Integer.toHexString(data.getAbsolutePath().hashCode()) + ".jsa";
                File[] old = data.listFiles((d, n) -> n.startsWith("server-classes") && n.endsWith(".jsa") && !n.equals(name));
                if (old != null) for (File f : old) { f.setWritable(true); f.delete(); }
                add.add("-XX:+AutoCreateSharedArchive");
                add.add("-XX:SharedArchiveFile=" + new File(data, name).getAbsolutePath());
                add.add("-Xlog:cds*=off");
            }
        } catch (Throwable ignored) { }

        add.removeIf(cmd::contains);
        cmd.addAll(1, add);
    }

    static List<String> jvmOptions() {
        List<String> out = new ArrayList<>();
        try {
            for (String a : java.lang.management.ManagementFactory.getRuntimeMXBean().getInputArguments()) {
                if (a.startsWith("-agentlib") || a.startsWith("-javaagent") || a.startsWith("-agentpath") || a.startsWith("-Xrunjdwp") || a.startsWith("-Xdebug")) continue;
                if (a.startsWith("-X") || a.startsWith("-D")) out.add(a);
            }
        } catch (Throwable ignored) { }
        return out;
    }

    static final Map<File, File> SWAP = new java.util.LinkedHashMap<>();
    static final Set<File> DROP = new java.util.LinkedHashSet<>();
    static final Set<String> BENCH = new java.util.LinkedHashSet<>();
    static final List<File> ALSO = new ArrayList<>();

    static HostRun host_run;
    static void sort_mods(File self, File mods, File data, List<File> loader, File serverJar) {
        SWAP.clear(); DROP.clear(); ALSO.clear(); BENCH.clear();
        close_run();
        HostRun.sweep(data);

        File[] plain = new File(data, "mods-for-this-bta").listFiles((d, n) -> n.endsWith(".jar") || n.endsWith(".part"));
        if (plain != null) for (File f : plain) f.delete();
        boolean seven = ver != null && ver.name.startsWith("7.3_0") && !ver.name.equals("7.3_01");
        if (ver == null || !ver.name.startsWith("8") && !seven || "false".equals(System.getProperty("openhouse.sortMods"))) return;
        beta_zips(mods);
        File[] jars = mods.listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".jar"));
        if (jars == null || jars.length == 0) return;
        Arrays.sort(jars);
        File out = new File(data, "mods-for-this-bta");
        List<String> cmd = new ArrayList<>();
        cmd.add(javaBinary());

        long big = 0;
        for (File f : jars) big = Math.max(big, f.length());
        cmd.add("-Xmx" + Math.max(1024, Math.min(4096, 1024 + (big >> 20) * 4)) + "M");
        cmd.add("-cp");
        StringBuilder cp = new StringBuilder(self.getAbsolutePath());
        for (File f : loader) if (f.getName().startsWith("asm")) cp.append(File.pathSeparator).append(f.getAbsolutePath());
        cmd.add(cp.toString());
        cmd.add("-Dopenhouse.dataDir=" + data.getAbsolutePath());
        cmd.add("openhouse.mod.HostRun");
        cmd.add(out.getAbsolutePath());
        cmd.add(new File(data, "lib").getAbsolutePath());
        cmd.add(Version.VERSION + " " + self.length() + " " + self.lastModified());
        cmd.add(serverJar.getAbsolutePath());
        int n = 0;

        List<Set<String>> keys = openhouse.ModShare.bridge_keys(Arrays.asList(jars));
        for (File j : jars) if (!UpdateSwap.isOpenHouseMod(j) && !openhouse.ModShare.original_of(j, keys)) { cmd.add(j.getAbsolutePath()); n++; }
        if (n == 0) return;

        if (seven) {
            boolean any = false;
            for (File j : jars) any |= openhouse.ModShare.beta_mod(j);
            if (!any) return;
            try { cmd.add(1, "-Dopenhouse.game8=" + Rtc.btaServer(new File(data, "lib"), s -> { }).getAbsolutePath()); }
            catch (IOException e) { say("(couldn't get BTA 8.0.1, the Beta 1.7.3 mods in mods/ need it: " + e.getMessage() + ". They're left out.)"); return; }
        }
        out.mkdirs();
        File log = new File(out, "translate.log");
        File from = null;
        try (java.io.PrintWriter w = new java.io.PrintWriter(log, "UTF-8")) {
            Process p = new ProcessBuilder(cmd).directory(HERE).redirectErrorStream(true).start();
            try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                for (String l; (l = r.readLine()) != null; ) {
                    if (l.startsWith("@from ")) from = new File(l.substring(6));
                    else if (l.startsWith("@use ")) {
                        File u = new File(l.substring(5));
                        if (from != null) { SWAP.put(from.getAbsoluteFile(), u); from = null; } else ALSO.add(u);
                    }
                    else if (l.startsWith("@drop ")) DROP.add(new File(l.substring(6)).getAbsoluteFile());
                    else if (l.startsWith("@bench ")) BENCH.add(new File(l.substring(7)).getName());
                    else if (l.startsWith("@say ")) say(l.substring(5));
                    else if (l.startsWith("@fail ")) { say("(couldn't sort the mods by BTA version: " + l.substring(6) + ". They're loaded as they are.)"); w.println(l); }
                    else w.println(l);
                }
            }
            if (p.waitFor() != 0) { SWAP.clear(); DROP.clear(); ALSO.clear(); BENCH.clear(); }
            else open_run(data);
        } catch (IOException e) {
            SWAP.clear(); DROP.clear(); ALSO.clear(); BENCH.clear();
            say("(couldn't sort the mods by BTA version: " + e.getMessage() + ". They're loaded as they are.)");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    static void beta_zips(File mods) {
        File[] zs = mods.listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".zip"));
        if (zs == null || zs.length == 0) return;
        File[] jars = mods.listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".jar"));
        List<Set<String>> keys = openhouse.ModShare.bridge_keys(jars == null ? new ArrayList<>() : Arrays.asList(jars));
        List<File> betas = new ArrayList<>(), odd = new ArrayList<>();
        for (File z : zs) if (openhouse.ModShare.beta_mod(z)) betas.add(z); else odd.add(z);
        if (!odd.isEmpty() && jars != null) for (File j : jars) if (openhouse.ModShare.beta_mod(j)) betas.add(j);
        odd.removeIf(z -> !openhouse.ModShare.beta_lib(z, betas));
        for (File z : zs) {
            if (!betas.contains(z) && !odd.contains(z) || openhouse.ModShare.original_of(z, keys)) continue;
            File to = new File(mods, z.getName().substring(0, z.getName().length() - 4) + ".jar");
            if (to.exists()) say("mods/" + z.getName() + " is left out: there's a " + to.getName() + " in mods/ already.");
            else if (z.renameTo(to)) say("mods/" + z.getName() + " is a Beta 1.7.3 mod: renamed to " + to.getName() + " so the server and your players can use it.");
            else say("mods/" + z.getName() + " is a Beta 1.7.3 mod and couldn't be renamed to " + to.getName() + ". Rename it yourself to use it.");
        }
    }

    static void open_run(File data) throws IOException {
        if (SWAP.isEmpty() && ALSO.isEmpty()) return;
        List<File> sealed = new ArrayList<>(SWAP.values());
        sealed.addAll(ALSO);
        Map<File, File> got = new java.util.LinkedHashMap<>();
        try { host_run = HostRun.open(data, sealed, got); }
        catch (IOException e) { throw new IOException("the translated mods couldn't be opened (" + e.getMessage() + ")", e); }
        SWAP.replaceAll((k, v) -> got.get(v));
        ALSO.replaceAll(got::get);
        if (!run_hook) {
            run_hook = true;
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {

                Process s = server;
                try { if (s != null) s.waitFor(60, java.util.concurrent.TimeUnit.SECONDS); } catch (InterruptedException ignored) { }
                close_run();
            }, "OpenHost run dir"));
        }
    }
    static boolean run_hook;

    static void close_run() {
        HostRun r = host_run;
        host_run = null;
        if (r != null) r.close();
    }

    static List<String> modOptions(File self, File mods, File data) {
        List<String> out = new ArrayList<>();
        File[] jars = mods.listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".jar"));
        List<File> others = new ArrayList<>();
        boolean ours = false;
        if (jars != null) {
            Arrays.sort(jars);
            for (File j : jars) {
                if (!UpdateSwap.isOpenHouseMod(j)) { others.add(j); continue; }
                ours = true;
                say("mods/" + j.getName() + " is OpenHouse, and OpenHost brings its own, so it's left out of this run (the file stays as it is)");
            }
        }

        File trim_dir = new File(data, "server-trimmed");
        File[] old_trim = trim_dir.listFiles();
        if (old_trim != null) for (File f : old_trim) f.delete();
        boolean trimmed = false;
        Map<String, String> lo = left_out();
        for (int i = 0; i < others.size(); i++) {
            if (is_left_out(others.get(i), lo)) { others.remove(i--); trimmed = true; continue; }

            File mine = others.get(i).getAbsoluteFile();
            if (DROP.contains(mine)) { others.remove(i--); trimmed = true; continue; }
            File swap = SWAP.get(mine);
            ServerCopy.Plan t = PLANS.get(mine);
            if (swap != null) {
                others.set(i, swap);
                trimmed = true;

                t = "false".equals(System.getProperty("openhouse.trimMods")) ? null : ServerCopy.plan(swap, null);
            }
            if (t == null) continue;

            File to = swap != null && host_run != null ? new File(new File(host_run.dir, "trimmed"), swap.getName()) : new File(trim_dir, others.get(i).getName());
            try { ServerCopy.write(others.get(i), t, to); others.set(i, to); }
            catch (IOException x) {
                say("mods/" + others.get(i).getName() + " couldn't be readied for the server (" + x.getMessage() + "), so it's left out of this run. The file stays as it is.");
                others.remove(i--);
            }
            trimmed = true;
        }
        if (!ALSO.isEmpty()) { others.addAll(ALSO); trimmed = true; }
        if (!ours && !trimmed) {
            out.add("-Dfabric.addMods=" + self.getAbsolutePath());
            return out;
        }
        File empty = new File(data, "no-mods");
        File[] stray = empty.listFiles();
        if (stray != null) for (File f : stray) f.delete();
        empty.mkdirs();
        StringBuilder add = new StringBuilder(self.getAbsolutePath());
        for (File j : others) add.append(File.pathSeparator).append(j.getAbsolutePath());
        out.add("-Dfabric.modsFolder=" + empty.getAbsolutePath());
        out.add("-Dfabric.addMods=" + add);
        out.add("-Dopenhouse.openhost.mods=" + mods.getAbsolutePath());

        if (!BENCH.isEmpty()) out.add("-Dopenhouse.openhost.benched=" + String.join("/", BENCH));
        return out;
    }

    static int worldFormatOf(openhouse.Bta.V v) { return v.beta() ? 19132 : v.is8() ? 19135 : 19134; }

    static openhouse.Bta.V ver = openhouse.Bta.ALL[0];
    static final String VERSION_KEY = "openhost-bta";

    static openhouse.Bta.V version(File here, File self) {
        java.util.Properties props = new java.util.Properties();
        File sp = new File(here, "server.properties");
        if (sp.isFile()) try (java.io.FileInputStream in = new java.io.FileInputStream(sp)) { props.load(in); } catch (IOException ignored) { }
        openhouse.Bta.V v = openhouse.Bta.byName(props.getProperty(VERSION_KEY, ""));
        if (v != null) return v;
        String found = props.getProperty(VERSION_KEY, "").trim();
        if (!found.isEmpty()) say("server.properties asks for BTA " + found + ", which OpenHost doesn't know. Using " + openhouse.Bta.ALL[0].name);
        v = Rtc.officialServerIn(here, self);

        if (v == null && worldFormat(new File(world_of(here, props), "level.dat")) == 19132) v = openhouse.Bta.byName("b1.7.3");
        if (v == null) v = fetched_before(new File(here, "openhouse/lib"));
        if (v == null) v = pick(here, props);
        if (v == null) v = openhouse.Bta.ALL[0];

        try (java.io.FileWriter w = new java.io.FileWriter(sp, true)) { w.write("\n" + VERSION_KEY + "=" + v.name + "\n"); } catch (IOException ignored) { }
        return v;
    }

    static void old_args(File here, List<String> pass, boolean strip) {
        List<String> keep = new ArrayList<>();
        for (int k = 0; k < pass.size(); k++) {
            String a = pass.get(k);
            if (a.equals("--port") && k + 1 < pass.size()) set_prop(here, "server-port", pass.get(++k));
            else if (a.equals("--world") && k + 1 < pass.size()) set_prop(here, "level-name", pass.get(++k));
            else if (a.equals("--offline")) set_prop(here, "online-mode", "false");
            else if (a.equals("nogui") || a.equals("--nogui")) keep.add("nogui");
            else if (strip && a.startsWith("--")) say("(Beta 1.7.3's server has no " + a + ", left out)");
            else keep.add(a);
        }
        if (strip) { pass.clear(); pass.addAll(keep); }
    }
    static File world_of(File here, java.util.Properties props) {
        String wn = props.getProperty("level-name", "world").trim();
        File w = new File(wn.isEmpty() ? "world" : wn);
        return w.isAbsolute() ? w : new File(here, w.getPath());
    }

    static final String[] PICK = { "8.0.1", "7.3_04", "7.2_01", "7.1_01", "b1.7.3" };
    static openhouse.Bta.V pick(File here, java.util.Properties props) {
        if (new File(world_of(here, props), "level.dat").isFile()) return null;

        String[] pk = picks(true);
        openhouse.Bta.V top = openhouse.Bta.byName(pk[0]);
        if (!canAsk()) { say("New server: BTA " + top.name + ". For another, put " + VERSION_KEY + "=<version> in server.properties before the first start (" + String.join(", ", pk) + ")"); return top; }
        try {
            String[] shown = new String[pk.length];
            for (int i = 0; i < pk.length; i++) shown[i] = pk[i].equals("b1.7.3") ? "Beta 1.7.3 (vanilla)" : "BTA " + pk[i] + (i == 0 ? " (newest)" : "");
            javax.swing.JComboBox<String> box = new javax.swing.JComboBox<>(shown);
            javax.swing.JPanel pn = new javax.swing.JPanel(new java.awt.BorderLayout(0, 8));
            pn.add(new javax.swing.JLabel("<html>Which game should this server run?<br>Every one gets room codes, voice, mod sharing and the rest.<br>The world is made for it and stays on it.</html>"), java.awt.BorderLayout.NORTH);
            pn.add(box, java.awt.BorderLayout.CENTER);
            int r = javax.swing.JOptionPane.showConfirmDialog(null, pn, "OpenHost: new server", javax.swing.JOptionPane.OK_CANCEL_OPTION, javax.swing.JOptionPane.QUESTION_MESSAGE);
            if (r != javax.swing.JOptionPane.OK_OPTION) return top;
            return openhouse.Bta.byName(pk[box.getSelectedIndex()]);
        } catch (Throwable t) { return top; }
    }

    static openhouse.Bta.V fetched_before(File lib) {
        File[] fs = lib.listFiles((d, n) -> n.startsWith("bta-server-") && n.endsWith(".jar"));
        if (fs == null) return null;
        openhouse.Bta.V best = null;
        for (File f : fs) {
            openhouse.Bta.V v = openhouse.Bta.byName(f.getName().substring(11, f.getName().length() - 4));
            if (v != null && (best == null || rank(v) < rank(best))) best = v;
        }
        return best;
    }

    static int rank(openhouse.Bta.V v) { return java.util.Arrays.asList(openhouse.Bta.ALL).indexOf(v); }
    static final String CONVERT_KEY = "openhost-convert-world";

    static boolean safeToStart(File here, List<String> pass) {
        java.util.Properties props = new java.util.Properties();
        File sp = new File(here, "server.properties");
        if (sp.isFile()) {
            try (java.io.FileInputStream in = new java.io.FileInputStream(sp)) { props.load(in); } catch (IOException ignored) { }
        }
        int port = 25565;
        try { port = Integer.parseInt(props.getProperty("server-port", "25565").trim()); } catch (NumberFormatException ignored) { }
        String worldName = props.getProperty("level-name", "world").trim();
        if (worldName.isEmpty()) worldName = "world";
        for (int k = 0; k + 1 < pass.size(); k++) {
            if (pass.get(k).equals("--port")) try { port = Integer.parseInt(pass.get(k + 1)); } catch (NumberFormatException ignored) { }
            if (pass.get(k).equals("--world")) worldName = pass.get(k + 1);
        }
        File world = new File(worldName);
        if (!world.isAbsolute()) world = new File(here, worldName);

        String ip = props.getProperty("server-ip", "").trim();
        boolean busy = false;
        try (java.net.ServerSocket s = new java.net.ServerSocket()) {
            s.bind(new java.net.InetSocketAddress(ip.isEmpty() ? null : java.net.InetAddress.getByName(ip), port));
        } catch (IOException e) {

            busy = String.valueOf(e.getMessage()).toLowerCase(java.util.Locale.ROOT).contains("in use");
        }
        if (busy) {
            tell("Port " + port + " is already in use. Most likely the server this folder belongs to (or another) is running right now.\n\n"
                    + "Stop it first. Two servers can't share one world, and the world would be damaged.");
            return false;
        }

        String last = props.getProperty(WORLD_VER_KEY, "").trim();
        boolean has_world = new File(world, "level.dat").isFile();
        if (has_world && !last.isEmpty() && !last.equals(ver.name)) {
            if (!migrate(here, world, worldName, last, props)) return false;
            set_prop(here, WORLD_VER_KEY, ver.name);
            set_prop(here, SWITCH_OK_KEY, null);
            return true;
        }
        set_prop(here, WORLD_VER_KEY, ver.name);

        int format = worldFormat(new File(world, "level.dat"));
        if (format > worldFormatOf(ver)) {
            tell("The world \"" + worldName + "\" was made by a newer Better than Adventure than OpenHost runs"
                    + " (save format " + format + "), so it can't open it.\n\nUse a newer OpenHost, or another world (level-name in server.properties).");
            return false;
        }
        if (format > 0 && format < worldFormatOf(ver)) return convertOlderWorld(here, world, worldName, format, props);
        return true;
    }

    static final String WORLD_VER_KEY = "openhost-world-bta", SWITCH_OK_KEY = "openhost-switch-ok";
    public static final String SWITCH_WARNING = "Switching the game a server runs (upgrading, downgrading, or moving a world between versions in general) can cause lots of issues: "
            + "blocks, items or mobs going missing or changing, broken builds, mods that stop working, or a world that won't open at all.\n\n"
            + "Back everything up first (the world folder and your mods). You switch at your own risk.";

    public static String[] versions() { return picks(false); }

    static String[] picks(boolean wait) {
        openhouse.Bta.V n = wait ? openhouse.Bta.latest_release() : openhouse.Bta.latest_known();
        if (n == null) return PICK.clone();
        String[] r = new String[PICK.length + 1];
        r[0] = n.name;
        System.arraycopy(PICK, 0, r, 1, PICK.length);
        return r;
    }

    static boolean migrate(File here, File world, String worldName, String last, java.util.Properties props) {
        File copy = new File(world.getParentFile(), world.getName() + "-before-" + ver.name);
        say("This server's world last ran on " + label(last) + " and now starts on " + label(ver.name) + ".");
        say(SWITCH_WARNING.replace("\n\n", " "));
        boolean ok = ver.name.equals(props.getProperty(SWITCH_OK_KEY, "").trim());
        if (!ok && canAsk()) {
            try {
                Object[] options = { "Switch anyway", "Don't start" };
                int r = javax.swing.JOptionPane.showOptionDialog(null,
                        "<html><body style='width:380px'>This server's world last ran on " + label(last) + ". It's about to start on " + label(ver.name) + ".<br><br>"
                                + SWITCH_WARNING.replace("\n\n", "<br><br>") + "<br><br>OpenHost keeps a copy of the world as it is now, in \"" + copy.getName() + "\".</body></html>",
                        "OpenHost: switching games", javax.swing.JOptionPane.DEFAULT_OPTION, javax.swing.JOptionPane.WARNING_MESSAGE, null, options, options[1]);
                if (r != 0) { say("Not starting. To go back, set " + VERSION_KEY + "=" + last + " in server.properties."); return false; }
            } catch (Throwable headless) { }
        }
        if (!copy.exists()) {
            say("Keeping a copy of the world as it was: " + copy.getName());
            try { copyTree(world.toPath(), copy.toPath()); }
            catch (IOException e) { tell("Couldn't copy the world before switching (" + e.getMessage() + "). Not starting, nothing was changed."); return false; }
        }
        return true;
    }
    static String label(String v) { return "b1.7.3".equals(v) ? "Beta 1.7.3" : "BTA " + v; }

    static void set_prop(File here, String key, String val) {
        File f = new File(here, "server.properties");
        List<String> ls = new ArrayList<>();
        try { if (f.isFile()) ls.addAll(java.nio.file.Files.readAllLines(f.toPath(), java.nio.charset.StandardCharsets.ISO_8859_1)); } catch (IOException e) { return; }
        boolean done = false;
        for (int i = 0; i < ls.size(); i++) {
            String t = ls.get(i).trim();
            if (!t.startsWith(key + "=") && !t.startsWith(key + " =")) continue;
            if (done || val == null) { ls.remove(i--); continue; }
            ls.set(i, key + "=" + val); done = true;
        }
        if (!done && val != null) ls.add(key + "=" + val);
        try { java.nio.file.Files.write(f.toPath(), ls, java.nio.charset.StandardCharsets.ISO_8859_1); } catch (IOException ignored) { }
    }

    static boolean convertOlderWorld(File here, File world, String worldName, int format, java.util.Properties props) {
        File copy = new File(world.getParentFile(), world.getName() + "-before-bta-" + ver.name);
        String what = "The world \"" + worldName + "\" was made by an older Better than Adventure (save format " + format + ").\n\n"
                + "OpenHost converts the world when it opens it. After that, the older\n"
                + "server can't open it any more. OpenHost keeps a copy of it as it is now, in \"" + copy.getName() + "\".";

        boolean go = "true".equalsIgnoreCase(props.getProperty(CONVERT_KEY, "").trim()) || copy.exists();
        if (!go && canAsk()) {
            try {
                Object[] options = { "Convert it (keep a copy)", "Don't start" };
                int pick = javax.swing.JOptionPane.showOptionDialog(null, what, "OpenHost", javax.swing.JOptionPane.DEFAULT_OPTION,
                        javax.swing.JOptionPane.WARNING_MESSAGE, null, options, options[1]);
                go = pick == 0;
            } catch (Throwable ignored) { }
        }
        if (!go) {
            say(what.replace("\n", " "));
            say("To go ahead: add " + CONVERT_KEY + "=true to server.properties and start OpenHost again. Not starting.");
            return false;
        }
        if (!copy.exists()) {
            say("Copying the world as it is to " + copy.getName() + " before converting it...");
            try {
                copyTree(world.toPath(), copy.toPath());
            } catch (IOException e) {
                tell("Couldn't copy the world before converting it (" + e.getMessage() + "). Not starting, nothing was changed.");
                return false;
            }
        }
        return true;
    }

    static void copyTree(java.nio.file.Path from, java.nio.file.Path to) throws IOException {
        try (java.util.stream.Stream<java.nio.file.Path> all = java.nio.file.Files.walk(from)) {
            for (java.nio.file.Path p : (Iterable<java.nio.file.Path>) all::iterator) {
                java.nio.file.Path t = to.resolve(from.relativize(p).toString());

                if (p.getFileName() != null && p.getFileName().toString().equals("session.lock")) continue;
                if (java.nio.file.Files.isDirectory(p)) java.nio.file.Files.createDirectories(t);
                else java.nio.file.Files.copy(p, t, java.nio.file.StandardCopyOption.COPY_ATTRIBUTES);
            }
        }
    }

    static int worldFormat(File levelDat) {
        if (!levelDat.isFile()) return 0;
        try (java.io.DataInputStream in = new java.io.DataInputStream(new java.io.BufferedInputStream(new java.util.zip.GZIPInputStream(new java.io.FileInputStream(levelDat))))) {
            if (in.readByte() != 10) return 0;
            in.readUTF();
            Integer v = findDataVersion(in, 0);
            return v == null ? 0 : v;
        } catch (IOException | RuntimeException e) {
            return 0;
        }
    }

    private static Integer findDataVersion(java.io.DataInputStream in, int depth) throws IOException {
        while (true) {
            byte t = in.readByte();
            if (t == 0) return null;
            String name = in.readUTF();
            if (depth == 0 && t == 10 && name.equals("Data")) return findDataVersion(in, 1);
            if (depth == 1 && t == 3 && name.equals("version")) return in.readInt();
            skipTag(in, t);
        }
    }

    private static void skipTag(java.io.DataInputStream in, byte t) throws IOException {
        switch (t) {
            case 1: in.skipBytes(1); break;
            case 2: in.skipBytes(2); break;
            case 3: case 5: in.skipBytes(4); break;
            case 4: case 6: in.skipBytes(8); break;
            case 7: in.skipBytes(in.readInt()); break;
            case 8: in.skipBytes(in.readUnsignedShort()); break;
            case 9: { byte et = in.readByte(); int n = in.readInt(); for (int k = 0; k < n; k++) skipTag(in, et); break; }
            case 10: { byte c; while ((c = in.readByte()) != 0) { in.readUTF(); skipTag(in, c); } break; }
            case 11: in.skipBytes(4 * in.readInt()); break;
            case 12: in.skipBytes(8 * in.readInt()); break;
            default: throw new IOException("NBT tag " + t);
        }
    }

    static boolean noDialogs;

    static boolean canAsk() {
        return !noDialogs && !java.awt.GraphicsEnvironment.isHeadless() && !hasTerminal() && System.getenv("OPENHOST_CONSOLE") == null;
    }

    static void tell(String msg) {
        say(msg.replace("\n\n", " ").replace("\n", " "));
        if (!canAsk()) return;
        try {
            javax.swing.JOptionPane.showMessageDialog(null, msg, "OpenHost", javax.swing.JOptionPane.WARNING_MESSAGE);
        } catch (Throwable ignored) { }
    }

    static volatile File HERE;
    static void state(String what) {
        File h = HERE;
        if (h == null) return;
        File f = new File(h, "openhouse/running.txt");
        try {
            if (what == null) { f.delete(); return; }
            f.getParentFile().mkdirs();
            java.nio.file.Files.write(f.toPath(), (what + " " + ProcessHandle.current().pid() + "\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch (IOException ignored) { }
    }

    static void applyModChanges(File here) {
        File f = new File(here, "openhouse/mod-changes.txt");
        if (!f.isFile()) return;
        try {
            for (String l : java.nio.file.Files.readAllLines(f.toPath(), java.nio.charset.StandardCharsets.UTF_8)) {
                String[] w = l.trim().split(" ", 2);
                if (w.length < 2 || w[1].contains("/") || w[1].contains("\\") || w[1].contains("..")) continue;
                File jar = new File(here, "mods/" + w[1]);
                if (w[0].equals("rm")) { if (jar.delete()) say("Took " + w[1] + " out of mods/ (the game no longer has it)"); }
                else if (w[0].equals("off")) { if (jar.renameTo(new File(jar.getPath() + ".disabled"))) say("Turned off " + w[1]); }
                else if (w[0].equals("away") && jar.isFile()) {
                    File bin = new File(here, "openhouse/removed-mods");
                    bin.mkdirs();
                    java.nio.file.Files.move(jar.toPath(), new File(bin, w[1]).toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    say("Removed " + w[1] + " (kept in openhouse/removed-mods)");
                }
                else if (w[0].equals("put")) {
                    File staged = new File(here, "openhouse/mod-staged/" + w[1]);
                    if (staged.isFile()) {
                        java.nio.file.Files.move(staged.toPath(), jar.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                        say("Updated mods/" + w[1] + " from the game");
                    }
                }
            }
        } catch (IOException e) {
            say("(couldn't finish the game's mod changes: " + e.getMessage() + ")");
        }
        f.delete();
    }

    private static void watchControl(File here) {
        File f = new File(here, "openhouse/control.txt");
        Thread t = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(1000);
                    if (!f.isFile()) continue;
                    String what = new String(java.nio.file.Files.readAllBytes(f.toPath()), java.nio.charset.StandardCharsets.UTF_8).trim();
                    f.delete();
                    OutputStream o = serverIn;
                    if (what.equals("restart") && o != null) {
                        say("Restarting for new mods from the game...");
                        o.write("oh restart\n".getBytes(java.nio.charset.StandardCharsets.UTF_8));
                        o.flush();
                    } else if (what.equals("stop") && o != null) {
                        say("Stopping (asked by the game)...");
                        o.write("stop\n".getBytes(java.nio.charset.StandardCharsets.UTF_8));
                        o.flush();
                    }
                } catch (InterruptedException e) { return; } catch (Exception ignored) { }
            }
        }, "OpenHost control");
        t.setDaemon(true);
        t.start();
    }

    private static volatile boolean forwarding;
    private static void forwardConsole() {
        forwarding = true;
        Thread t = new Thread(() -> {
            byte[] buf = new byte[4096];
            try {
                InputStream in = System.in;
                int n;
                while ((n = in.read(buf)) > 0) {
                    OutputStream o = serverIn;
                    if (o == null) continue;

                    try { o.write(buf, 0, n); o.flush(); } catch (IOException gone) { }
                }
            } catch (IOException ignored) { }
        }, "OpenHost console");
        t.setDaemon(true);
        t.start();
    }

    private static void stopServer() {
        Process p = server;
        if (p == null || !p.isAlive()) return;
        try {
            OutputStream o = serverIn;
            if (o != null) { o.write("stop\n".getBytes(StandardCharsets.UTF_8)); o.flush(); }
        } catch (IOException ignored) { }
        try {
            if (!p.waitFor(60, java.util.concurrent.TimeUnit.SECONDS)) p.destroyForcibly();
        } catch (InterruptedException ignored) { }
    }

    static boolean selfUpdate(File self, File data, File here, String[] args) {
        try {
            if (!self.isFile() || self.getName().equals(UPDATE_COPY)) return false;
            Update.state_dir = data;
            Update.Release r = Update.openhost_newest();
            if (r == null) r = Update.openhost_to_offer();
            if (r == null || !r.newer()) return false;
            say("OpenHost " + r.version + " is out (this is " + Version.VERSION + "), updating...");
            File jar = Update.download(r, new File(data, "update"), null);
            run_new(self, data, here, args, jar, r.version, false);
            return true;
        } catch (Exception e) {
            say("(couldn't check for or get a newer OpenHost: " + (e.getMessage() == null ? e.toString() : e.getMessage()) + ", carrying on with " + Version.VERSION + ")");
            return false;
        }
    }

    static void run_new(File self, File data, File here, String[] args, File jar, String v, boolean restarted) throws Exception {
        File run = new File(self.getParentFile(), UPDATE_COPY);
        while (true) {

            for (int i = 0; ; i++) {
                try { java.nio.file.Files.copy(jar.toPath(), run.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING); break; }
                catch (java.nio.file.FileSystemException e) { if (i >= 40) throw e; Thread.sleep(250); }
            }

            Process old = swap;
            if (old != null && old.isAlive()) { old.destroy(); old.waitFor(5, java.util.concurrent.TimeUnit.SECONDS); }
            swap = Update.startSwap(self, jar, data, Collections.singletonList(self.getAbsolutePath()), Collections.<String>emptyList(), here);
            List<String> cmd = new ArrayList<>();
            cmd.add(javaBinary());
            cmd.addAll(jvmOptions());
            cmd.add("-jar");
            cmd.add(run.getAbsolutePath());
            cmd.addAll(Arrays.asList(args));
            int code;
            do {

                ProcessBuilder pb = new ProcessBuilder(cmd).directory(here).inheritIO();
                if (forwarding) pb.redirectInput(ProcessBuilder.Redirect.PIPE);
                pb.environment().put("OPENHOUSE_UPDATED", "1");
                pb.environment().put("OPENHOUSE_PARENT_UPDATES", "1");
                if (restarted) pb.environment().put("OPENHOUSE_RESTARTED", "1");
                Process cp = pb.start();
                if (forwarding) { server = cp; serverIn = cp.getOutputStream(); }
                code = cp.waitFor();
                restarted = true;
                if (code != UPDATE_EXIT) System.exit(code);
                String[] nx = take_next(data, v);
                if (nx != null) { jar = new File(nx[1]); v = nx[0]; say("Updating OpenHost to " + v + " (nobody's on)..."); break; }
                say("Starting the server again...");
            } while (true);
        }
    }

    public static void write_next(File data, String v, File jar, String sha) throws IOException {
        java.util.Properties p = new java.util.Properties();
        p.setProperty("version", v);
        p.setProperty("jar", jar.getAbsolutePath());
        p.setProperty("sha256", sha);
        File f = new File(data, "update/openhost-next.properties"), part = new File(f.getPath() + ".part");
        try (OutputStream o = new java.io.FileOutputStream(part)) { p.store(o, "OpenHost to start on next"); }
        java.nio.file.Files.move(part.toPath(), f.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    static String[] take_next(File data, String have) {
        File f = new File(data, "update/openhost-next.properties");
        if (!f.isFile()) return null;
        java.util.Properties p = new java.util.Properties();
        try (java.io.InputStream in = new java.io.FileInputStream(f)) { p.load(in); } catch (IOException e) { return null; }
        finally { f.delete(); }
        String v = p.getProperty("version"), jar = p.getProperty("jar"), sha = p.getProperty("sha256");
        if (v == null || jar == null || sha == null || Version.compare(v, have) <= 0 || !new File(jar).isFile()) return null;
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            md.update(java.nio.file.Files.readAllBytes(new File(jar).toPath()));
            StringBuilder hex = new StringBuilder();
            for (byte b : md.digest()) hex.append(String.format("%02x", b & 0xff));
            if (!hex.toString().equals(sha)) return null;
        } catch (Exception e) { return null; }
        return new String[] { v, jar };
    }

    static void removeUpdateCopy(File self) {
        try {
            if (self.isFile() && !self.getName().equals(UPDATE_COPY)) new File(self.getParentFile(), UPDATE_COPY).delete();
        } catch (Exception ignored) { }
    }
}
