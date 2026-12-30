package openhouse.mod;

import openhouse.Rtc;
import openhouse.mod.server.ServerRoom;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.io.Writer;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.option.GameSettings;
import net.minecraft.core.enums.Difficulty;

public final class LocalServer {
    public enum State { STARTING, READY, STOPPING, STOPPED, FAILED }

    private static volatile LocalServer current;

    public final String worldDir;
    public volatile State state = State.STARTING;
    public volatile String detail = "";
    public volatile int port;
    public volatile String roomProblem;
    public static volatile String pendingChat;
    public volatile String code;

    public volatile String steam;

    public volatile List<String> leftOut = new ArrayList<>();

    public volatile boolean solo;

    public volatile String no_solo;
    private volatile Runnable share_files;
    private volatile boolean dying;
    volatile boolean announced;

    public volatile String crash;
    public volatile String crashMod;

    public volatile String crashLeftOut;
    public volatile boolean crash_learned;
    volatile boolean crashShown;

    volatile boolean hostIn;
    volatile boolean hostLeft;
    volatile boolean hostTried;
    int host_gone;
    private volatile List<ServerMods.Entry> serverMods = new ArrayList<>();

    private final java.util.ArrayDeque<String> recent = new java.util.ArrayDeque<>();
    private int forwarded;
    private boolean inError;
    private volatile Process proc;
    private volatile OutputStream stdin;

    private final Object gate_lock = new Object();
    private boolean gated, called_off;
    private final boolean online;
    private final String username;
    private final java.util.UUID uuid;

    final String hostToken = newHostToken();

    private LocalServer(String worldDir, String username, java.util.UUID uuid, boolean online) {
        this.worldDir = worldDir;
        this.username = username;
        this.uuid = uuid;
        this.online = online;
    }

    public static LocalServer current() { return current; }

    public static String hostToken(String host, int port) {
        LocalServer s = current;
        if (s == null || s.port <= 0 || port != s.port || !hosting()) return null;
        String h = host == null ? "" : host.trim().toLowerCase(java.util.Locale.ROOT);
        boolean loopback = h.equals("127.0.0.1") || h.equals("localhost") || h.equals("::1") || h.equals("[::1]");
        return loopback ? s.hostToken : null;
    }

    private static String newHostToken() {
        String abc = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        java.security.SecureRandom r = new java.security.SecureRandom();
        StringBuilder b = new StringBuilder(ServerRoom.HOST_TOKEN_LENGTH);
        for (int i = 0; i < ServerRoom.HOST_TOKEN_LENGTH; i++) b.append(abc.charAt(r.nextInt(abc.length())));
        return b.toString();
    }

    public static boolean hosting() {
        LocalServer s = current;
        return s != null && !s.solo && s.up();
    }

    public static boolean ours() { LocalServer s = current; return s != null && s.up(); }
    public static boolean solo_on() { LocalServer s = current; return s != null && s.solo && s.up(); }
    boolean up() { return state == State.STARTING || state == State.READY; }

    public static boolean supported() {
        return Rtc.hasServer(gameVersion());
    }

    public static String gameVersion() {
        try {
            return String.valueOf(Class.forName("net.minecraft.core.Version").getField("VERSION").get(null));
        } catch (Throwable t) {
            return FabricLoader.getInstance().getModContainer("minecraft").map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?");
        }
    }

    public static synchronized LocalServer start(Minecraft mc, String worldDir) { return start(mc, worldDir, false); }

    public static synchronized LocalServer start(Minecraft mc, String worldDir, boolean solo) {
        if (ours()) return current;
        String sid = mc.session.sessionId;
        boolean online = sid != null && !sid.isEmpty() && !sid.equals("-");
        LocalServer s = new LocalServer(worldDir, mc.session.username, mc.session.uuid, online);
        s.solo = solo;
        current = s;
        OpenHouseDiscord.shareCode = false;
        Thread t = new Thread(s::run, "openhouse local server");
        t.setDaemon(true);
        t.start();
        return s;
    }

    File serverDir() { return new File(OpenHouseMod.dataDir(), "server"); }
    List<String> consoleTail(int n) {
        File f = new File(serverDir(), "console.log");
        try {
            List<String> l = java.nio.file.Files.readAllLines(f.toPath(), StandardCharsets.UTF_8);
            return new ArrayList<>(l.subList(Math.max(0, l.size() - n), l.size()));
        } catch (Exception e) {
            synchronized (recent) { return new ArrayList<>(recent); }
        }
    }
    String serverModText() {
        StringBuilder b = new StringBuilder("Server's mods (" + serverMods.size() + "):\n");
        for (ServerMods.Entry e : serverMods) b.append(String.format(java.util.Locale.ROOT, "  %-24s %-20s %s%s%n", e.id, e.version, e.jar == null ? "" : e.jar.getName(), e.clientOnly ? " (client only)" : ""));
        return b.toString();
    }

    private void set(State s, String d) {
        state = s;
        detail = d == null ? "" : d;
        if ((s == State.STOPPED || s == State.FAILED) && solo) Solo.port = 0;
    }

    private final java.util.concurrent.CountDownLatch closed = new java.util.concurrent.CountDownLatch(1);

    public void worldClosed() {
        closed.countDown();
    }

    private static volatile Thread prefetch;

    static synchronized void prefetch() {
        if (prefetch != null || !supported()) return;
        File lib = new File(OpenHouseMod.dataDir(), "lib");
        Thread t = new Thread(() -> {
            java.util.function.Consumer<String> status = s -> {
                LocalServer c = current;
                if (c != null && c.state == State.STARTING) c.detail = s;
            };
            try {
                Rtc.btaServer(lib, gameVersion(), status);
                Rtc.libraries(lib, status);
            } catch (Exception e) {

                OpenHouseMod.LOG.info("couldn't fetch the server ahead of time: {}", e.getMessage());
            }
        }, "openhouse prefetch");
        t.setDaemon(true);
        prefetch = t;
        t.start();
    }

    private static void awaitPrefetch() {
        Thread t = prefetch;
        if (t == null) return;
        try { t.join(); } catch (InterruptedException ignored) { }
    }

    private void run() {
        File base = OpenHouseMod.dataDir();
        File dir = new File(base, "server");
        try {
            set(State.STARTING, "Getting the server ready...");
            awaitPrefetch();
            File serverJar = Rtc.btaServer(new File(base, "lib"), gameVersion(), s -> detail = s);
            if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("can't create " + dir);
            File world = new File(FabricLoader.getInstance().getGameDir().toFile(), "saves" + File.separator + worldDir);

            for (int i = 0; i < 50 && !new File(world, "level.dat").isFile(); i++) Thread.sleep(100);
            if (!new File(world, "level.dat").isFile()) throw new IOException("can't find the world's save (" + world + ")");
            List<ServerMods.Entry> mods = ServerMods.loaded();
            List<File> plain = ServerMods.plain();

            File gate = new File(dir, "world-closed.flag");
            File share = new File(base, "share-game.json");
            if ((gate.exists() && !gate.delete()) || (share.exists() && !share.delete()))
                throw new IOException("can't clear the last opening's files in " + base);
            handOver(mods, plain, base, world, gate);

            copyConfigs(new File(FabricLoader.getInstance().getGameDir().toFile(), "config"), new File(dir, "config"));

            List<String> shared = openhouse.ShareFolders.folders(OpenHouseMod.shareFoldersSetting());
            if (!shared.isEmpty()) {
                int added = openhouse.ShareFolders.fill(FabricLoader.getInstance().getGameDir().toFile(), dir, shared,
                        m -> OpenHouseMod.LOG.warn("Open to Friends: {}", m));
                if (added > 0) OpenHouseMod.LOG.info("gave the server {} file{} from your {} folder{}", added, added == 1 ? "" : "s",
                        String.join(", ", shared), shared.size() == 1 ? "" : "s");
            }
            Patches.give(FabricLoader.getInstance().getGameDir().toFile(), dir);
            Runtime.getRuntime().addShutdownHook(new Thread(() -> stopAndWait(30000, false), "openhouse local server stop"));

            List<ServerMods.Entry> smods = ServerMods.for_server_bta(mods, serverJar, gameVersion());
            Map<String, String> crashers = ServerMods.serverCrashers(smods);
            for (Map.Entry<String, String> c : crashers.entrySet())
                OpenHouseMod.LOG.info("keeping {} out of the Open to Friends server: {} (it still runs in this game, and friends still get it)", c.getKey(), c.getValue());
            for (int attempt = 1; ; attempt++) {
                if (state == State.STOPPING) { set(State.STOPPED, ""); return; }

                if (solo && attempt > 1) { give_up_solo("a mod stopped the server from starting"); return; }
                List<ServerMods.Entry> left = new ArrayList<>();
                List<ServerMods.Entry> in = ServerMods.forServer(smods, ServerMods.remembered(), crashers, left);
                if (solo && !left.isEmpty()) { give_up_solo(left.get(0).id + " can't run on a server"); return; }

                if (solo) for (ServerMods.Entry e : in) if (e.plan != null && (!e.plan.drop_entry.isEmpty() || !e.plan.strip.isEmpty())) { give_up_solo(e.id + "'s startup can't run on a server"); return; }
                List<String> leftNames = new ArrayList<>();
                Set<String> leftIds = new LinkedHashSet<>();
                for (ServerMods.Entry e : left) { leftNames.add(e.name); leftIds.add(e.id); }
                leftOut = leftNames;
                serverMods = in;
                {
                    StringBuilder nm = new StringBuilder();
                    for (ServerMods.Entry e : in) nm.append(nm.length() == 0 ? "" : ", ").append(e.id);
                    OpenHouseMod.LOG.info("the Open to Friends server gets {} mod(s): {} (of {} in the game)", in.size(), nm, mods.size());
                }
                List<String> lines = runServer(serverJar, dir, world, ServerMods.sync(in, plain), share, gate);
                if (lines == null) return;

                try {
                    java.nio.file.Files.copy(new File(dir, "console.log").toPath(), new File(dir, "console-failed-" + attempt + ".log").toPath(),
                            java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException ignored) { }
                Map<String, String> why = new LinkedHashMap<>();
                Set<String> bad = ServerMods.culprits(lines, in, leftIds, why);
                if (bad.isEmpty() || attempt >= 15) {
                    OpenHouseMod.LOG.warn("Open to Friends: the server for {} couldn't start (its errors are above) - everything it printed is in {}", worldDir, new File(dir, "console.log"));
                    set(State.FAILED, "The server couldn't start. See openhouse/server/console.log.");
                    return;
                }
                Map<String, String> skip = new LinkedHashMap<>();
                List<String> names = new ArrayList<>();
                List<String> clashed = new ArrayList<>();
                bad.remove("openhouse");

                List<String> relearned = new ArrayList<>();
                Map<String, Set<String>> lf = lessons(lines, in);
                for (ServerMods.Entry e : in) if (bad.contains(e.id) && lf.containsKey(e.id) && ServerMods.learn(e, lf.get(e.id))) { bad.remove(e.id); relearned.add(e.name); }
                if (!relearned.isEmpty()) OpenHouseMod.LOG.info("{}: parts that only players' games can run are left out of the server's copy now, trying again", relearned);
                if (bad.isEmpty() && !relearned.isEmpty()) { set(State.STARTING, "Readying " + String.join(", ", relearned) + " for the server. Starting again..."); continue; }
                if (bad.isEmpty()) {
                    OpenHouseMod.LOG.warn("Open to Friends: the server for {} couldn't start - everything it printed is in {}", worldDir, new File(dir, "console.log"));
                    set(State.FAILED, "The server couldn't start. See openhouse/server/console.log.");
                    return;
                }
                for (ServerMods.Entry e : in) if (bad.contains(e.id)) {
                    skip.put(e.id, e.version); names.add(e.name);
                    String v = why.get(e.id);
                    if (v != null) for (ServerMods.Entry x : in) if (x.id.equals(v)) clashed.add(e.name + " breaks " + x.name);
                }
                ServerMods.remember(skip);
                OpenHouseMod.LOG.info("leaving {} out of the Open to Friends server - it stopped the server from starting (it still runs in the game){}", names,
                        clashed.isEmpty() ? "" : ": " + String.join(", ", clashed) + " (both change the same part of the game)");
                set(State.STARTING, "Leaving out " + String.join(", ", names) + (clashed.isEmpty() ? " (can't run on a server)" : " (" + String.join(", ", clashed) + ")") + ". Starting again...");
            }
        } catch (Exception e) {
            OpenHouseMod.LOG.warn("Open to Friends failed", e);
            if (state != State.STOPPING) set(State.FAILED, e.getMessage() == null ? e.toString() : e.getMessage());
            else set(State.STOPPED, "");
        }
    }

    static Map<String, Set<String>> lessons(List<String> lines, List<ServerMods.Entry> in) {
        Map<String, Set<String>> lf = ServerCopy.load_failures(lines);
        for (Map.Entry<String, Set<String>> cf : ServerCopy.client_frames(lines, ServerMods.classIndex(in)).entrySet())
            lf.computeIfAbsent(cf.getKey(), k -> new LinkedHashSet<>()).addAll(cf.getValue());
        return lf;
    }

    private void learn_quietly(List<String> lines) {
        List<ServerMods.Entry> in = serverMods;
        if (in == null || lines == null) return;
        try {
            Map<String, Set<String>> lf = lessons(lines, in);
            for (ServerMods.Entry e : in) if (lf.containsKey(e.id) && ServerMods.learn(e, lf.get(e.id)))
                OpenHouseMod.LOG.info("{}: its server copy leaves out what can only run in a game from now on", e.name);
        } catch (RuntimeException ignored) { }
    }

    private void handOver(List<ServerMods.Entry> mods, List<File> plain, File base, File world, File gate) {
        Thread t = new Thread(() -> {
            try {
                closed.await();
            } catch (InterruptedException e) {
                return;
            }

            synchronized (gate_lock) { if (called_off) return; }
            if (solo) share_files = () -> shareManifest(mods, plain, base, world);
            else {
                if (state == State.STARTING) detail = "Backing up the world...";
                WorldGuard.handingOver(world);
                shareManifest(mods, plain, base, world);
            }
            try {
                synchronized (gate_lock) {
                    if (called_off) return;
                    gated = true;
                    java.nio.file.Files.write(gate.toPath(), new byte[0]);
                }
            } catch (IOException e) {
                OpenHouseMod.LOG.warn("Open to Friends: can't tell the server the world is saved ({})", e.toString());
                set(State.FAILED, "Couldn't hand the world to the server: " + e.getMessage());
                Process p = proc;
                if (p != null) p.destroyForcibly();
            }
        }, "openhouse world hand-over");
        t.setDaemon(true);
        t.start();
    }

    static File zipConfigs(File configDir, File zip) {
        return openhouse.ModShare.zipConfigs(configDir, zip, null);
    }

    static void copyConfigs(File from, File to) {
        File[] kids = from.listFiles();
        if (kids == null) return;
        for (File k : kids) {
            File t = new File(to, k.getName());
            if (k.isDirectory()) { copyConfigs(k, t); continue; }
            if (t.isFile() && t.length() == k.length() && t.lastModified() == k.lastModified()) continue;
            try {
                to.mkdirs();
                java.nio.file.Files.copy(k.toPath(), t.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.COPY_ATTRIBUTES);
            } catch (IOException e) {
                OpenHouseMod.LOG.warn("couldn't copy config {} for the server: {}", k, e.toString());
            }
        }
    }

    private static File shareManifest(List<ServerMods.Entry> mods, List<File> plain, File base, File world) {
        try {
            List<File> jars = new ArrayList<>();
            for (ServerMods.Entry e : mods) jars.add(e.jar);

            jars.addAll(plain);
            if (!plain.isEmpty()) OpenHouseMod.LOG.info("sharing {} plain jar{} from the mods folder with the mods", plain.size(), plain.size() == 1 ? "" : "s");
            List<openhouse.ModShare.Mod> share = openhouse.ModShare.scanFiles(jars);
            File cfg = zipConfigs(new File(FabricLoader.getInstance().getGameDir().toFile(), "config"), new File(base, "share-config.zip"));
            if (cfg != null) share.add(openhouse.ModShare.extra(cfg, "openhouse:config", "the host's mod settings"));

            try {
                String ids = ShareIds.list();
                if (ids != null) {
                    File idf = new File(base, "share-ids.txt");
                    java.nio.file.Files.write(idf.toPath(), ids.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    share.add(openhouse.ModShare.extra(idf, "openhouse:ids", "the host's block and item numbers"));
                }
            } catch (Exception e) { OpenHouseMod.LOG.warn("can't list the item numbers to share: {}", e.toString()); }
            File table = new File(world, "uselessNumericalSave.dat");
            if (FabricLoader.getInstance().isModLoaded("uselessnumerical") && table.isFile()) {
                File copy = new File(base, "share-uselessnumerical.dat");
                java.nio.file.Files.copy(table.toPath(), copy.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                share.add(openhouse.ModShare.extra(copy, "openhouse:uselessnumerical", "the world's id table"));
            }

            File gd = FabricLoader.getInstance().getGameDir().toFile();
            List<java.util.Set<String>> keys = openhouse.ModShare.bridge_keys(jars);
            List<File> more = new ArrayList<>(openhouse.ModShare.originals_in(modsFolder(), keys));
            more.addAll(openhouse.ModShare.originals_in(new File(OpenHouseMod.dataDir(), "originals"), keys));
            List<openhouse.ModShare.Mod> orig = openhouse.ModShare.originals(gd, more);
            if (!orig.isEmpty()) OpenHouseMod.LOG.info("sharing {} original mod file{} that mods here read their art from", orig.size(), orig.size() == 1 ? "" : "s");
            share.addAll(orig);

            try {
                net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
                List<String> on = new ArrayList<>();
                if (mc != null && mc.texturePackList != null)
                    for (net.minecraft.client.render.texturepack.TexturePack p : mc.texturePackList.selectedTexturePacks())
                        if (p instanceof net.minecraft.client.render.texturepack.TexturePackCustom) {
                            File f = ((net.minecraft.client.render.texturepack.TexturePackCustom) p).file;
                            if (f == null) continue;
                            on.add(f.getName());
                            if (f.isFile() && f.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".zip")) share.add(openhouse.ModShare.texturePack(f));
                            else if (f.isDirectory() && !openhouse.ModShare.built_pack(f)) {
                                File z = openhouse.ModShare.zip_pack(f, new File(base, "share-packs"));
                                if (z != null) share.add(openhouse.ModShare.texturePack(z));
                                else OpenHouseMod.LOG.info("texture pack {} is too big to share", f.getName());
                            }
                        }
                if (!on.isEmpty()) share.add(openhouse.ModShare.packs_on(on, new File(base, "share-packson.txt")));
            } catch (RuntimeException | java.io.IOException e) {
                OpenHouseMod.LOG.warn("can't list the host's texture packs to share: {}", e.toString());
            }
            return openhouse.ModShare.writeHostManifest(share, new File(base, "share-game.json"));
        } catch (Exception e) {
            OpenHouseMod.LOG.warn("can't list the game's mods to share: {}", e.toString());
            return null;
        }
    }

    private List<String> runServer(File serverJar, File dir, File world, File modsDir, File share, File gate) throws Exception {
        LevelFix fix = LevelFix.before(world, username);
        {
            port = home_port(world);
            writeSettings(dir, world);
            List<String> cmd = new ArrayList<>();
            cmd.add(new File(new File(System.getProperty("java.home"), "bin"), "java").getAbsolutePath());
            cmd.add("-Xmx" + (solo ? SoloGame.heap_mb() : serverHeapMb()) + "M");
            OpenHost.no_b64(cmd);
            OpenHost.server_jvm(cmd, OpenHouseMod.dataDir());

            cmd.add("-Djava.awt.headless=true");
            cmd.add("-Dfabric.modsFolder=" + modsDir.getAbsolutePath());

            cmd.add("-Dopenhouse.shareManifest=" + share.getAbsolutePath());
            cmd.add("-Dopenhouse.worldGate=" + gate.getAbsolutePath());
            cmd.add("-Dopenhouse.lan=1");
            if (solo) cmd.add("-Dopenhouse.solo=1");

            String off = System.getProperty("openhouse.mixoff");
            if (off != null && !off.isEmpty()) cmd.add("-Dopenhouse.mixoff=" + off);

            File codes = new File(OpenHouseMod.dataDir(), "world-codes");
            codes.mkdirs();
            cmd.add("-Dopenhouse.worldCodeFile=" + new File(codes, worldDir.replaceAll("[^A-Za-z0-9._ -]", "_") + ".properties").getAbsolutePath());

            cmd.add("-Dopenhouse.gameDir=" + FabricLoader.getInstance().getGameDir().toFile().getAbsolutePath());
            cmd.add("-Dopenhouse.dataDir=" + OpenHouseMod.dataDir().getAbsolutePath());
            cmd.add("-Dopenhouse.parentPid=" + ProcessHandle.current().pid());
            cmd.add("-cp");
            StringBuilder cp = new StringBuilder();
            for (File f : loaderClasspath()) cp.append(f.getAbsolutePath()).append(File.pathSeparator);
            for (File f : logging_for(serverJar)) cp.append(f.getAbsolutePath()).append(File.pathSeparator);
            cp.append(serverJar.getAbsolutePath());
            cmd.add(cp.toString());
            cmd.add("net.fabricmc.loader.impl.launch.knot.KnotServer");
            openhouse.Bta.V bvv = openhouse.Bta.byName(gameVersion());
            if (bvv != null && bvv.beta()) cmd.add("nogui");
            else {
                cmd.add("--nogui");
                cmd.add("--world");
                cmd.add(dir.toPath().relativize(world.toPath()).toString());
                cmd.add("--port");
                cmd.add(String.valueOf(port));
                if (!online) cmd.add("--offline");
            }
            OpenHouseMod.LOG.info("opening {} to friends: server on 127.0.0.1:{} ({})", worldDir, port, online ? "online mode" : "offline mode");

            ProcessBuilder pb = new ProcessBuilder(cmd).directory(dir).redirectErrorStream(true);
            pb.environment().put(ServerRoom.HOST_TOKEN_ENV, hostToken);

            if (state == State.STOPPING) { set(State.STOPPED, ""); return null; }
            Process p = pb.start();
            proc = p;
            stdin = p.getOutputStream();

            if (state == State.STOPPING) p.destroyForcibly();
            mark_running(dir, worldDir, p);
            if (state == State.STARTING && !detail.startsWith("Leaving out")) set(State.STARTING, "Starting the server...");

            List<String> lines = new ArrayList<>();
            dying = false;
            recent.clear();
            inError = false;

            openhouse.Bta.V bv = openhouse.Bta.byName(gameVersion());
            if (bv != null && bv.fam == 72) tail_log(new File(dir, "logs/latest.log"), p);
            try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8));
                 PrintWriter console = new PrintWriter(new OutputStreamWriter(new FileOutputStream(new File(dir, "console.log")), StandardCharsets.UTF_8), true)) {
                String line;
                while ((line = r.readLine()) != null) {
                    console.println(line);
                    if (state == State.STARTING && lines.size() < 20000) lines.add(line);
                    recent.addLast(line);
                    if (recent.size() > 400) recent.removeFirst();
                    forward(line);

                    if (state == State.STARTING && !dying && ModCrash.failedStartLine(line)) {
                        dying = true;
                        Thread k = new Thread(() -> {
                            try { Thread.sleep(5000); } catch (InterruptedException ignored) { }
                            if (p.isAlive()) p.destroyForcibly();
                        }, "openhouse end failed start");
                        k.setDaemon(true);
                        k.start();
                    }
                    onLine(line);
                }
            }
            int exit = p.waitFor();
            new File(dir, RUNNING).delete();

            if (gate.isFile()) {

                try { File o = new File(dir, "ops.txt"); if (o.isFile()) java.nio.file.Files.copy(o.toPath(), new File(world, OPS).toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING); }
                catch (IOException e) { OpenHouseMod.LOG.warn("couldn't keep this world's ops: {}", e.toString()); }
                fix.after(username, uuid);
                if (!solo) {
                    if (state == State.STOPPING) detail = "Backing up the world...";
                    WorldGuard.backup(world, "after-friends");
                } else WorldGuard.left(worldDir);
            }

            if (state == State.STOPPING && exit != 0) learn_quietly(lines);
            if (state == State.STOPPING) { set(State.STOPPED, ""); return null; }
            if (state == State.FAILED) return null;
            if (state == State.STARTING) return lines;

            OpenHouseMod.LOG.warn("Open to Friends: the server for {} stopped unexpectedly (exit {}){} - everything it printed is in {}", worldDir, exit,
                    crash != null ? " after " + crash : "", new File(dir, "console.log"));
            set(State.FAILED, crash != null ? crash : "The server stopped unexpectedly (exit " + exit + "). See openhouse/server/console.log.");
            return null;
        }
    }

    private void forward(String line) {
        boolean header = line.startsWith("[") && line.contains("]: ");
        if (header) inError = line.contains("/ERROR]") || line.contains("/FATAL]");
        else if (line.startsWith("Exception in thread ")) inError = true;

        if (line.startsWith(ServerRoom.CRASH_MARKER)) return;
        if (!inError || forwarded > 600) return;
        if (++forwarded > 600) {
            OpenHouseMod.LOG.warn("[world server] (more errors - see openhouse/server/console.log)");
            return;
        }
        OpenHouseMod.LOG.warn("[world server] {}", line);
    }

    private void crashed(String what) {
        if (crash != null || !(state == State.READY || (state == State.STOPPING && hostLeft))) return;
        String mod = null;
        try {

            List<String> tail = new ArrayList<>(recent);
            int from = 0;
            for (int k = tail.size() - 1; k >= 0; k--) if (tail.get(k).contains("/ERROR]")) { from = k; break; }
            List<String> story = tail.subList(from, tail.size());

            String id = what != null && what.contains("accessed from another location") ? null : ServerMods.crashMod(story, serverMods);
            if (id != null) for (ServerMods.Entry e : serverMods) if (e.id.equals(id)) mod = e.name;

            boolean learned = false;
            if (id != null) {
                Map<String, Set<String>> lf = ServerCopy.client_frames(story, ServerMods.classIndex(serverMods));
                for (ServerMods.Entry e : serverMods) if (e.id.equals(id) && lf.containsKey(id)) learned |= ServerMods.learn(e, lf.get(id));
            }
            crash_learned = learned;
            if (id != null && !learned && ModCrash.clientOnlyCrash(story)) {
                for (ServerMods.Entry e : serverMods) if (e.id.equals(id)) {
                    ServerMods.remember(java.util.Collections.singletonMap(e.id, e.version));
                    crashLeftOut = e.name;
                }
            }
        } catch (Throwable t) {
            OpenHouseMod.LOG.warn("couldn't tell which mod the server crashed in: {}", t.toString());
        }
        crashMod = mod;
        crash = what;
        OpenHouseMod.LOG.warn("Open to Friends: the server for {} crashed{}: {}", worldDir, mod != null ? " in " + mod : "", what);
    }

    private void tail_log(File f, Process p) {
        long start = f.isFile() ? f.length() : 0;
        Thread t = new Thread(() -> {
            long at = start;
            StringBuilder part = new StringBuilder();
            while (p.isAlive()) {
                try {
                    Thread.sleep(250);
                    if (!f.isFile()) continue;
                    if (f.length() < at) at = 0;
                    if (f.length() == at) continue;
                    try (java.io.RandomAccessFile raf = new java.io.RandomAccessFile(f, "r")) {
                        raf.seek(at);
                        byte[] b = new byte[(int) Math.min(1 << 20, raf.length() - at)];
                        raf.readFully(b);
                        at += b.length;
                        part.append(new String(b, StandardCharsets.UTF_8));
                    }
                    int nl;
                    while ((nl = part.indexOf("\n")) >= 0) {
                        String line = part.substring(0, nl).replace("\r", "");
                        part.delete(0, nl + 1);
                        synchronized (this) { onLine(line); }
                    }
                } catch (Exception ignored) { }
            }
        }, "openhouse server log");
        t.setDaemon(true);
        t.start();
    }

    private synchronized void onLine(String line) {
        int i;
        if ((i = line.indexOf(ServerRoom.CRASH_MARKER)) >= 0) {
            crashed(line.substring(i + ServerRoom.CRASH_MARKER.length()).trim());
        } else if ((i = line.indexOf(ServerRoom.ROOMFAIL_MARKER)) >= 0) {
            roomProblem = line.substring(i + ServerRoom.ROOMFAIL_MARKER.length()).trim();
            pendingChat = roomProblem;
            OpenHouseMod.LOG.warn("room codes are off: {}", roomProblem);
        } else if ((i = line.indexOf(ServerRoom.ROOM_MARKER)) >= 0) {

            String c = Rtc.normalizeCode(line.substring(i + ServerRoom.ROOM_MARKER.length()).trim());
            if (c != null) code = c;
            else OpenHouseMod.LOG.warn("not a room code in the server's output: {}", line);
        } else if (line.contains(ServerRoom.PUB_OFF_MARKER)) {
            OpenHouseDiscord.shareCode = false;
        } else if ((i = line.indexOf("Steam tunnel ready: ")) >= 0) {
            int is = line.indexOf(" is ", i), sp = is < 0 ? -1 : line.indexOf(' ', is + 4);
            String a = is < 0 ? null : (sp < 0 ? line.substring(is + 4) : line.substring(is + 4, sp)).trim();
            if (a != null && a.matches("[A-Za-z0-9.:_\\-]{4,120}")) {
                steam = a;
                pendingChat = net.minecraft.core.lang.I18n.getInstance().translateKeyAndFormat("gui.openhouse.lan.steam", a);
                OpenHouseMod.LOG.info("Open to Friends: e4BTA's steam tunnel is up too ({})", a);
            }
        } else if ((i = line.indexOf("Preparing spawn area: ")) >= 0 && state == State.STARTING) {
            detail = "Preparing the world... " + line.substring(i + "Preparing spawn area: ".length()).trim();
        } else if (state == State.STARTING && !detail.startsWith("Leaving out") && (i = line.indexOf("Loading ")) >= 0 && line.endsWith(" mods:")) {

            detail = "Loading " + line.substring(i + 8, line.length() - 1).trim() + "...";
        } else if (state == State.STARTING && line.contains("Preparing level \"")) {
            detail = "Opening the world...";
        } else if ((line.contains("Done (") && line.contains("For help")) || line.equals(ServerRoom.UP_MARKER)) {
            if (state == State.STARTING) set(State.READY, "");
        } else if (line.contains("FAILED TO BIND")) {
            set(State.FAILED, "The server couldn't use its port.");
        } else if (line.contains("Incompatible mods found") || line.contains("Exception in thread \"main\"")) {
            if (state == State.STARTING) detail = "The server hit a problem with your mods. See openhouse/server/console.log";
        }
    }

    boolean hostDisconnected() {
        if (state != State.READY) return false;
        hostLeft = true;
        OpenHouseMod.LOG.info("Open to Friends: this game's connection to {} ended - closing the world", worldDir);
        stop();
        return true;
    }

    public void stop() {
        if (state == State.STOPPED || state == State.FAILED) return;
        set(State.STOPPING, "Saving the world...");
        if (call_off()) return;
        Thread t = new Thread(() -> stopAndWait(60000, true), "openhouse local server stop");
        t.setDaemon(true);
        t.start();
    }

    private boolean call_off() {
        synchronized (gate_lock) {
            if (gated) return false;
            called_off = true;
        }
        Process p = proc;
        if (p != null) p.destroyForcibly();
        return true;
    }

    private void stopAndWait(long ms, boolean may_kill) {
        Process p = proc;
        if (p == null || !p.isAlive()) return;
        if (state != State.STOPPING) set(State.STOPPING, "Saving the world...");
        try {
            OutputStream in = stdin;

            if (in != null) { in.write(((solo ? Solo.CMD + " pause 0\n" : "") + "stop\n").getBytes(StandardCharsets.UTF_8)); in.flush(); }
        } catch (IOException ignored) { }
        try {
            if (p.waitFor(ms, java.util.concurrent.TimeUnit.MILLISECONDS) || !may_kill) return;
            if (!still_going(p.toHandle())) p.destroyForcibly();
        } catch (InterruptedException ignored) { }
    }

    static final long STUCK_MS = 120_000;

    static boolean still_going(ProcessHandle h) throws InterruptedException {
        long cpu = -2, since = System.currentTimeMillis();
        while (h.isAlive()) {
            long c = h.info().totalCpuDuration().map(java.time.Duration::toMillis).orElse(-1L);
            if (c != cpu) { cpu = c; since = System.currentTimeMillis(); }
            else if (System.currentTimeMillis() - since > STUCK_MS) return false;
            Thread.sleep(250);
        }
        return true;
    }

    static final String RUNNING = "running.txt";

    static void mark_running(File dir, String world, Process p) {
        long t = p.info().startInstant().map(java.time.Instant::toEpochMilli).orElse(0L);
        try {
            java.nio.file.Files.write(new File(dir, RUNNING).toPath(), (world + "\n" + p.pid() + "\n" + t + "\n").getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            OpenHouseMod.LOG.warn("Open to Friends: can't note the server's process ({})", e.toString());
        }
    }

    private static List<String> running(File f, String world) throws IOException {
        if (!f.isFile()) return null;
        List<String> l = java.nio.file.Files.readAllLines(f.toPath(), StandardCharsets.UTF_8);
        return l.size() < 3 || !l.get(0).equals(world) ? null : l;
    }
    private static ProcessHandle alive(List<String> l) {
        ProcessHandle h = ProcessHandle.of(Long.parseLong(l.get(1).trim())).orElse(null);
        long t = Long.parseLong(l.get(2).trim());

        boolean same = h != null && h.isAlive() && (t == 0
                ? h.info().command().map(c -> c.toLowerCase().contains("java")).orElse(true)
                : Math.abs(h.info().startInstant().map(java.time.Instant::toEpochMilli).orElse(t) - t) < 2000);
        return same ? h : null;
    }

    static boolean on_it(String world) {
        LocalServer mine = current;
        if (mine != null && world.equals(mine.worldDir) && mine.proc != null && mine.state != State.STOPPED && mine.state != State.FAILED) return true;
        try {
            List<String> l = running(new File(new File(OpenHouseMod.dataDir(), "server"), RUNNING), world);
            return l != null && alive(l) != null;
        } catch (IOException | RuntimeException e) { return false; }
    }

    static boolean let_go(String world, long ms, java.util.function.Consumer<String> say) {
        long until = System.currentTimeMillis() + ms;
        for (boolean said = false; on_it(world); said = true) {
            if (!said) say.accept("Waiting for the world to finish saving");
            if (System.currentTimeMillis() > until) { OpenHouseMod.LOG.warn("a server still has {} open, leaving the world as it is", world); return false; }
            try { Thread.sleep(100); } catch (InterruptedException e) { Thread.currentThread().interrupt(); return false; }
        }
        return true;
    }

    static void close_left(String world) {
        LocalServer mine = current;
        if (mine == null || mine.solo || !world.equals(mine.worldDir) || mine.state != State.READY && mine.state != State.STARTING) return;
        mine.hostLeft = true;
        mine.stop();
    }

    public static void wait_for_old(String world, java.util.function.Consumer<String> say) {

        LocalServer mine = current;
        if (mine != null && !mine.solo && world.equals(mine.worldDir) && (mine.state == State.READY || mine.state == State.STARTING)) {
            OpenHouseMod.LOG.info("{} is still open to friends with nobody hosting it - closing it first", world);
            say.accept("Waiting for the world to finish saving");
            mine.hostLeft = true;
            mine.set(State.STOPPING, "Saving the world...");
            if (!mine.call_off()) mine.stopAndWait(60000, false);
        }

        if (mine != null && world.equals(mine.worldDir) && mine.state == State.STOPPING && mine.proc != null) {
            say.accept("Waiting for the world to finish saving");
            try { for (int i = 0; i < 6000 && mine.state == State.STOPPING; i++) Thread.sleep(100); } catch (InterruptedException ignored) { }
        }
        File f = new File(new File(OpenHouseMod.dataDir(), "server"), RUNNING);
        try {
            List<String> l = running(f, world);
            if (l == null) return;
            ProcessHandle h = alive(l);
            if (h != null) {
                OpenHouseMod.LOG.info("{}'s server from last time is still saving it - waiting for it to finish", world);
                say.accept("Waiting for the world to finish saving");
                if (!still_going(h)) {
                    OpenHouseMod.LOG.warn("{}'s old server stopped doing anything - ending it", world);
                    h.destroyForcibly();
                    h.onExit().get(10, java.util.concurrent.TimeUnit.SECONDS);
                }
            }
            f.delete();
        } catch (Exception e) {
            OpenHouseMod.LOG.warn("couldn't check for {}'s old server: {}", world, e.toString());
        }
    }

    static File modsFolder() {
        String prop = System.getProperty("fabric.modsFolder");
        if (prop != null && !prop.isEmpty()) return new File(prop);
        return new File(FabricLoader.getInstance().getGameDir().toFile(), "mods");
    }

    static int serverHeapMb() {
        long phys = 0;
        try {
            phys = ((com.sun.management.OperatingSystemMXBean) java.lang.management.ManagementFactory.getOperatingSystemMXBean()).getTotalMemorySize();
        } catch (Throwable ignored) { }
        long mb = phys / 4 / (1024 * 1024);
        return (int) Math.max(1536, Math.min(4096, mb));
    }

    static List<File> loaderClasspath() {
        String[] probes = {
            "net.fabricmc.loader.impl.launch.knot.KnotServer",
            "org.objectweb.asm.ClassReader",
            "org.objectweb.asm.tree.ClassNode",
            "org.objectweb.asm.commons.Remapper",
            "org.objectweb.asm.tree.analysis.Analyzer",
            "org.objectweb.asm.util.CheckClassAdapter",
            "org.spongepowered.asm.launch.MixinBootstrap",
            "com.llamalad7.mixinextras.MixinExtrasBootstrap",
        };
        Set<File> out = new LinkedHashSet<>();
        for (String name : probes) {
            try {
                Class<?> c = Class.forName(name, false, ClassLoader.getSystemClassLoader());
                java.security.CodeSource cs = c.getProtectionDomain().getCodeSource();
                if (cs == null || cs.getLocation() == null || !"file".equals(cs.getLocation().getProtocol())) continue;
                File f = new File(cs.getLocation().toURI());
                if (f.isFile()) out.add(f);
            } catch (Throwable ignored) {

            }
        }

        try {
            java.net.URL u = ClassLoader.getSystemResource("mappings/mappings.tiny");
            if (u != null && "jar".equals(u.getProtocol())) {
                String p = u.getPath();
                File f = new File(new java.net.URI(p.substring(0, p.indexOf("!/"))));
                if (f.isFile()) out.add(f);
            }
        } catch (Throwable ignored) { }
        return new ArrayList<>(out);
    }

    static List<File> logging_for(File serverJar) {
        List<File> out = new ArrayList<>();
        boolean has_log4j;
        try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(serverJar)) {
            if (z.getEntry("org/slf4j/LoggerFactory.class") != null) return out;
            has_log4j = z.getEntry("org/apache/logging/log4j/LogManager.class") != null;
        } catch (IOException e) {
            return out;
        }

        List<String> want = new ArrayList<>(List.of("org.slf4j.LoggerFactory"));
        if (has_log4j || (where("org.apache.logging.log4j.Logger") != null && where("org.apache.logging.log4j.core.LoggerContext") != null)) {
            want.add("org.apache.logging.slf4j.SLF4JServiceProvider"); want.add("org.apache.logging.slf4j.Log4jLoggerFactory");
            if (!has_log4j) { want.add("org.apache.logging.log4j.Logger"); want.add("org.apache.logging.log4j.core.LoggerContext"); }
        }
        for (String name : want) {
            try {
                Class<?> c = Class.forName(name, false, ClassLoader.getSystemClassLoader());
                java.security.CodeSource cs = c.getProtectionDomain().getCodeSource();
                if (cs == null || cs.getLocation() == null || !"file".equals(cs.getLocation().getProtocol())) continue;
                File f = new File(cs.getLocation().toURI());
                if (f.isFile() && !out.contains(f)) out.add(f);
            } catch (Throwable ignored) { }
        }
        return out;
    }

    static File where(String cls) {
        try {
            java.security.CodeSource cs = Class.forName(cls, false, ClassLoader.getSystemClassLoader()).getProtectionDomain().getCodeSource();
            if (cs == null || cs.getLocation() == null || !"file".equals(cs.getLocation().getProtocol())) return null;
            File f = new File(cs.getLocation().toURI());
            return f.isFile() ? f : null;
        } catch (Throwable t) { return null; }
    }

    static int home_port(File world) throws IOException {
        int p = openhouse.Joiner.home_port("world:" + world.getName());
        try (ServerSocket s = new ServerSocket()) {
            s.bind(new java.net.InetSocketAddress(java.net.InetAddress.getByName("127.0.0.1"), p));
            return p;
        } catch (IOException e) { return freePort(); }
    }

    static int freePort() throws IOException {
        try (ServerSocket s = new ServerSocket(0)) { return s.getLocalPort(); }
    }

    static void empty_lists(File dir) {
        for (String n : new String[] { "banned-players.txt", "banned-ips.txt", "white-list.txt" }) {
            File f = new File(dir, n);
            try { if (!f.exists()) f.createNewFile(); } catch (IOException ignored) { }
        }
    }

    static final String OPS = "openhouse-ops.txt";

    private void writeSettings(File dir, File world) throws IOException {
        Difficulty d = GameSettings.DIFFICULTY.value;

        int render = 12;
        try { Integer r = GameSettings.RENDER_DISTANCE.value; if (r != null) render = r; } catch (Throwable ignored) { }
        render = Math.max(3, Math.min(32, render));
        try (Writer w = new OutputStreamWriter(new FileOutputStream(new File(dir, "server.properties")), StandardCharsets.UTF_8)) {
            w.write("# Written by OpenHouse for \"Open to Friends\", rewritten each time a world is opened.\n");

            w.write("server-ip=" + (solo ? "127.0.0.1" : "") + "\n");
            w.write("server-port=" + port + "\n");

            w.write("level-name=" + dir.toPath().relativize(world.toPath()).toString().replace(File.separatorChar, '/') + "\n");
            w.write("online-mode=" + online + "\n");

            w.write("motd=" + worldDir.replace("\n", " ") + OpenHouseMod.LAN_MARK + "\n");
            w.write("max-players=" + (RoomCap.CAP + 1) + "\n");
            w.write("spawn-protection=0\n");
            w.write("difficulty=" + (d == null ? 2 : d.id()) + "\n");
            w.write("view-distance=" + render + "\n");
            w.write("pvp=true\n");
            w.write("white-list=false\n");

            w.write("packet-delay=1\n");
        }
        empty_lists(dir);

        boolean real = uuid != null && (uuid.getMostSignificantBits() != 0 || uuid.getLeastSignificantBits() != 0);

        boolean by_name = "173".equals(openhouse.gate.Gate.copy());
        if (!real && !by_name) OpenHouseMod.LOG.info("can't make {} an op on their opened world: that name has no Minecraft account (all such names share one id)", username);
        String id = real ? uuid.toString() : username;
        File ops = new File(dir, "ops.txt"), mine = new File(world, OPS);

        if (mine.isFile()) java.nio.file.Files.copy(mine.toPath(), ops.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        else java.nio.file.Files.deleteIfExists(ops.toPath());
        String have = ops.isFile() ? new String(java.nio.file.Files.readAllBytes(ops.toPath()), StandardCharsets.UTF_8) : "";

        if (solo && !SoloGame.cheats(world)) {
            StringBuilder keep = new StringBuilder();
            for (String l : have.split("\\R")) if (!l.trim().isEmpty() && !l.trim().equalsIgnoreCase(id)) keep.append(l.trim()).append('\n');
            java.nio.file.Files.write(ops.toPath(), keep.toString().getBytes(StandardCharsets.UTF_8));
            return;
        }
        boolean listed = false;
        for (String l : have.split("\\R")) if (l.trim().equalsIgnoreCase(id)) listed = true;
        if (!listed) java.nio.file.Files.write(ops.toPath(), (have + (have.isEmpty() || have.endsWith("\n") ? "" : "\n") + id + "\n").getBytes(StandardCharsets.UTF_8));
    }

    private void give_up_solo(String why) {
        no_solo = why;
        SoloGame.skip_pack(why);
        OpenHouseMod.LOG.info("single player on a background server: not for this world ({}), opening it the usual way", why);
        set(State.FAILED, why);
    }

    void console(String line) {
        OutputStream in = stdin;
        if (in == null) return;
        try { synchronized (in) { in.write((line + "\n").getBytes(StandardCharsets.UTF_8)); in.flush(); } } catch (IOException ignored) { }
    }

    public void share() {
        if (!solo || state != State.READY) return;

        solo = false;
        Solo.port = 0;
        Thread t = new Thread(() -> {
            Runnable f = share_files;
            if (f != null) try { f.run(); } catch (Throwable e) { OpenHouseMod.LOG.warn("Open to Friends: no share list ({})", e.toString()); }
            console(Solo.CMD + " open");
        }, "openhouse share solo");
        t.setDaemon(true);
        t.start();
    }
}
