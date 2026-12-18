package openhouse.rubeboot;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Boot implements PreLaunchEntrypoint {
    public static final String STAMP = "META-INF/openhouse-rube.properties";
    static final String CLAIM = "openhouse.boot.ask", LOCK = ".openhouse-boot.lock", NOTE = "openhouse-needed.txt";
    static final String REPO = "https://github.com/colinthepwner/OpenHouse-bta/releases";
    static final String API = "https://api.github.com/repos/colinthepwner/OpenHouse-bta/releases/latest", DL = REPO + "/download/";
    public static final int DOWNLOAD = 0, DISABLE = 1, CLOSE = 2, NO_SCREEN = -1, NOT_MINE = -2, ELSEWHERE = -3;

    public static volatile java.util.function.Function<List<File>, Integer> ui;
    public static volatile java.util.function.Function<String, byte[]> http;
    static volatile FileChannel held;
    static volatile Process helper;

    @Override public void onPreLaunch() {
        File me = own();
        FabricLoader fl = FabricLoader.getInstance();
        if (fl.isModLoaded("openhouse") && host_ok()) { to_gate(me); return; }
        boolean server = fl.getEnvironmentType() != EnvType.CLIENT;
        File mods = mods_dir();
        List<File> list = stamped_in(mods);
        if (me != null && me.isFile() && !list.contains(me)) list.add(me);
        int pick = claim_and_ask(mods, list, !server);
        if (pick == NOT_MINE) return;
        act(pick, mods, list);
    }

    static boolean host_ok() {
        try { return (Boolean) Class.forName("rube.trial.Lock", true, Boot.class.getClassLoader()).getMethod("ok").invoke(null); }
        catch (ClassNotFoundException e) { return true; }
        catch (Throwable t) { return false; }
    }
    static boolean trial_over() {
        try { Class.forName("rube.trial.Lock", false, Boot.class.getClassLoader()); return !host_ok(); }
        catch (Throwable t) { return false; }
    }

    static File own() {
        try { return new File(Boot.class.getProtectionDomain().getCodeSource().getLocation().toURI()).getAbsoluteFile(); }
        catch (Exception e) { return null; }
    }

    static void to_gate(File me) {
        Properties st = me == null ? null : stamp(me);
        List<String> names = new ArrayList<>();
        if (st != null && st.getProperty("gate") != null) names.add(st.getProperty("gate"));
        names.add("openhouse.mod.PackGate");
        for (String n : names) {
            try {
                Class.forName(n, true, Boot.class.getClassLoader()).getMethod("check", File.class).invoke(null, me);
                return;
            } catch (java.lang.reflect.InvocationTargetException e) {
                Throwable t = e.getCause();
                if (t instanceof RuntimeException) throw (RuntimeException) t;
                if (t instanceof Error) throw (Error) t;
                throw new RuntimeException(t);
            } catch (ReflectiveOperationException | LinkageError ignored) { }
        }
        throw new IllegalStateException((me == null ? "A mod" : me.getName()) + " was translated by a newer OpenHouse than this one. Update OpenHouse.");
    }

    public static Properties stamp(File jar) {
        try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(jar)) {
            java.util.zip.ZipEntry e = z.getEntry(STAMP);
            if (e == null) return null;
            Properties p = new Properties();
            try (InputStream in = z.getInputStream(e)) { p.load(in); }
            return p;
        } catch (IOException | RuntimeException e) { return null; }
    }

    static File mods_dir() {
        String m = System.getProperty("fabric.modsFolder");
        return m != null && !m.isEmpty() ? new File(m).getAbsoluteFile() : new File(FabricLoader.getInstance().getGameDir().toFile(), "mods").getAbsoluteFile();
    }

    public static List<File> stamped_in(File mods) {
        List<File> l = new ArrayList<>();
        File[] fs = mods.listFiles();
        if (fs == null) return l;
        Arrays.sort(fs);
        for (File f : fs) if (f.isFile() && f.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".jar") && stamp(f) != null) l.add(f.getAbsoluteFile());
        return l;
    }

    public static int claim_and_ask(File mods, List<File> list, boolean screen) {
        if (System.getProperties().putIfAbsent(CLAIM, "1") != null) return NOT_MINE;
        if (!lock(mods)) return ELSEWHERE;
        java.util.function.Function<List<File>, Integer> u = ui;
        if (u != null) return u.apply(list);
        return screen ? box(list) : NO_SCREEN;
    }

    static boolean lock(File mods) {
        FileChannel ch = null;
        try {
            ch = FileChannel.open(new File(mods, LOCK).toPath(), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
            FileLock l;
            try { l = ch.tryLock(); } catch (OverlappingFileLockException e) { l = null; }
            if (l == null) { ch.close(); return false; }
            held = ch;
            return true;
        } catch (IOException e) {
            try { if (ch != null) ch.close(); } catch (IOException ignored) { }
            return true;
        }
    }

    public static void unclaim() {
        try { FileChannel c = held; if (c != null) c.close(); } catch (IOException ignored) { }
        held = null;
        System.getProperties().remove(CLAIM);
    }

    static boolean mac() { return System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("mac"); }
    static boolean screen_ok() { return !java.awt.GraphicsEnvironment.isHeadless() && !mac(); }

    static final String OH = "OPENHOUSE".toLowerCase(java.util.Locale.ROOT);
    static final String SAY = "These mods were translated by OpenHouse and only run with it, but OpenHouse isn't installed:";
    static final String SAY_TRIAL = "These mods were translated by the RUBE trial, which has ended. OpenHouse is free, has RUBE built in and runs them:";
    static String say() { return trial_over() ? SAY_TRIAL : SAY; }
    static final String[] PICKS = { "Download OpenHouse and restart", "Disable these mods and restart", "Close the game" };

    static int box(List<File> list) {
        if (!screen_ok()) return NO_SCREEN;
        try {
            StringBuilder b = new StringBuilder();
            for (File f : list) b.append(f.getName()).append('\n');
            javax.swing.JTextArea t = new javax.swing.JTextArea(b.toString().trim(), Math.max(2, Math.min(list.size(), 8)), 40);
            t.setEditable(false);
            javax.swing.JPanel p = new javax.swing.JPanel(new java.awt.BorderLayout(0, 8));
            p.add(new javax.swing.JLabel(say()), java.awt.BorderLayout.NORTH);
            p.add(new javax.swing.JScrollPane(t), java.awt.BorderLayout.CENTER);
            javax.swing.JOptionPane op = new javax.swing.JOptionPane(p, javax.swing.JOptionPane.WARNING_MESSAGE, javax.swing.JOptionPane.DEFAULT_OPTION, null, PICKS, PICKS[0]);
            javax.swing.JDialog d = op.createDialog("OpenHouse");
            d.setAlwaysOnTop(true);

            String tp = System.getProperty("openhouse.boot.pick", "");
            if (!tp.isEmpty()) {
                String sf = System.getProperty("openhouse.boot.shot", "");
                if (!sf.isEmpty()) {
                    d.pack();
                    java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(d.getWidth(), d.getHeight(), java.awt.image.BufferedImage.TYPE_INT_RGB);
                    d.getContentPane().printAll(img.getGraphics());
                    javax.imageio.ImageIO.write(img, "png", new File(sf));
                }
                d.dispose();
                return Integer.parseInt(tp);
            }
            d.setVisible(true);
            d.dispose();
            Object v = op.getValue();
            for (int i = 0; i < PICKS.length; i++) if (PICKS[i].equals(v)) return i;
            return CLOSE;
        } catch (Throwable e) {
            return NO_SCREEN;
        }
    }

    public static String note_text(List<File> list) {
        StringBuilder b = new StringBuilder(say()).append('\n');
        for (File f : list) b.append("  ").append(f.getName()).append('\n');
        b.append("What you can do:\n");
        b.append("  1. Download OpenHouse from ").append(REPO).append(", put it in the mods folder and start again.\n");
        b.append("  2. Disable these mods: rename each one so its name ends in .disabled, then start again.\n");
        b.append("  3. Leave it. Nothing was changed.\n");
        return b.toString();
    }

    public static File write_note(File mods, List<File> list) {
        File f = new File(mods.getAbsoluteFile().getParentFile(), NOTE);
        try { Files.write(f.toPath(), note_text(list).getBytes(StandardCharsets.UTF_8)); } catch (IOException ignored) { }
        return f;
    }

    public static List<File> apply(int pick, File mods, List<File> list, String game) throws IOException {
        if (pick == DOWNLOAD) { get_openhouse(mods, game); return new ArrayList<>(); }
        if (pick == DISABLE) return disable(list);
        if (pick == NO_SCREEN) write_note(mods, list);
        return new ArrayList<>();
    }

    static void act(int pick, File mods, List<File> list) {
        if (pick == ELSEWHERE) { log("Another start of the game is already asking about mods that need OpenHouse. This one stops."); System.exit(0); }
        if (pick == NO_SCREEN) {
            File f = write_note(mods, list);
            log(note_text(list) + "(This is also in " + f.getAbsolutePath() + ")");
            System.exit(1);
        }
        if (pick != DOWNLOAD && pick != DISABLE) System.exit(0);
        List<File> stuck;
        try { stuck = apply(pick, mods, list, game_version()); }
        catch (IOException e) {
            tell("OpenHouse couldn't be downloaded (" + e.getMessage() + ").\nGet it from " + REPO + " and put it in the mods folder.");
            System.exit(1);
            return;
        }
        restart(stuck, pick == DOWNLOAD ? "OpenHouse is installed. Start the game again." : "Those mods are disabled. Start the game again.");
    }

    public static void restart(List<File> stuck, String done_msg) {
        List<String> cmd = relaunch_cmd();
        try {
            if (!stuck.isEmpty()) after_exit(stuck, cmd == null ? new ArrayList<String>() : cmd);
            else if (cmd != null) start(cmd);
        } catch (IOException e) {
            StringBuilder b = new StringBuilder(done_msg);
            if (!stuck.isEmpty()) { b.append("\nRename these so they end in .disabled first:"); for (File f : stuck) b.append("\n  ").append(f.getName()); }
            tell(b.toString());
            System.exit(0);
        }
        if (cmd == null) tell(done_msg);
        System.exit(0);
    }

    static void log(String s) { System.out.println("[OpenHouse] " + s); }

    public static void tell(String msg) {
        log(msg);
        if (!screen_ok() || !System.getProperty("openhouse.boot.pick", "").isEmpty()) return;
        try {
            javax.swing.JOptionPane op = new javax.swing.JOptionPane(msg, javax.swing.JOptionPane.INFORMATION_MESSAGE);
            javax.swing.JDialog d = op.createDialog("OpenHouse");
            d.setAlwaysOnTop(true);
            d.setVisible(true);
            d.dispose();
        } catch (Throwable ignored) { }
    }

    public static List<File> disable(List<File> jars) {
        List<File> stuck = new ArrayList<>();
        for (File f : jars) {
            if (!f.exists()) continue;
            File to = new File(f.getPath() + ".disabled");
            for (int i = 2; to.exists(); i++) to = new File(f.getPath() + ".disabled." + i);
            try { Files.move(f.toPath(), to.toPath()); } catch (IOException e) { stuck.add(f); }
        }
        return stuck;
    }

    public static File get_openhouse(File mods, String game) throws IOException {
        File have = openhouse_in(mods);
        if (have != null) return have;
        String[] a = pick_asset(new String(fetch(API, 4 << 20), StandardCharsets.UTF_8), game);
        if (a == null) throw new IOException("the newest release has no OpenHouse jar for this game");
        byte[] jar = fetch(a[1], 128 << 20);
        if (!a[2].equals(sha256(jar)) || (a[3] != null && jar.length != Long.parseLong(a[3]))) throw new IOException("the download didn't match its checksum");
        File part = new File(mods, ".openhouse-download.part"), dest = new File(mods, a[0]);
        Files.write(part.toPath(), jar);
        try { Files.move(part.toPath(), dest.toPath(), StandardCopyOption.ATOMIC_MOVE); }
        catch (IOException e) { Files.move(part.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING); }
        return dest;
    }

    public static String[] pick_asset(String body, String game) {
        Matcher u = Pattern.compile("\"browser_download_url\"\\s*:\\s*\"([^\"]+)\"").matcher(body);
        String[] uni = null, exact = null;
        while (u.find()) {
            int from = body.lastIndexOf("\"name\"", u.start());
            if (from < 0) continue;
            String seg = body.substring(from, u.start()), url = u.group(1);
            String name = grp(seg, "\"name\"\\s*:\\s*\"([^\"]+)\""), sha = grp(seg, "\"digest\"\\s*:\\s*\"sha256:([0-9a-fA-F]{64})\""), size = grp(seg, "\"size\"\\s*:\\s*(\\d+)");
            if (name == null || sha == null || !url.startsWith(DL) || !name.matches(OH + "-[0-9A-Za-z.+_-]+\\.jar")) continue;
            String[] x = { name, url, sha.toLowerCase(java.util.Locale.ROOT), size };
            if (name.endsWith("+universal.jar")) uni = x;
            else if (game != null && name.endsWith("+" + game + ".jar")) exact = x;
        }
        return uni != null ? uni : exact;
    }

    static String grp(String s, String re) { Matcher m = Pattern.compile(re).matcher(s); return m.find() ? m.group(1) : null; }

    public static File openhouse_in(File mods) {
        File[] fs = mods.listFiles();
        if (fs == null) return null;
        for (File f : fs) {
            if (!f.isFile() || !f.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".jar")) continue;
            try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(f)) {
                java.util.zip.ZipEntry e = z.getEntry("fabric.mod.json");
                if (e == null) continue;
                try (InputStream in = z.getInputStream(e)) {
                    if (Pattern.compile("\"id\"\\s*:\\s*\"" + OH + "\"").matcher(new String(in.readAllBytes(), StandardCharsets.UTF_8)).find()) return f;
                }
            } catch (IOException ignored) { }
        }
        return null;
    }

    static byte[] fetch(String url, int cap) throws IOException {
        java.util.function.Function<String, byte[]> h = http;
        if (h != null) { byte[] b = h.apply(url); if (b == null) throw new IOException("nothing at " + url); return b; }
        java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(30000);
        c.setRequestProperty("User-Agent", "OpenHouse-boot");
        c.setInstanceFollowRedirects(true);
        int code = c.getResponseCode();
        if (code != 200) throw new IOException("HTTP " + code + " from " + c.getURL().getHost());
        try (InputStream in = c.getInputStream()) {
            java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[65536];
            for (int n; (n = in.read(buf)) > 0; ) {
                if (o.size() + n > cap) throw new IOException("that download is far too big");
                o.write(buf, 0, n);
            }
            return o.toByteArray();
        }
    }

    static String sha256(byte[] b) throws IOException {
        try {
            StringBuilder s = new StringBuilder();
            for (byte x : java.security.MessageDigest.getInstance("SHA-256").digest(b)) s.append(Character.forDigit(x >> 4 & 15, 16)).append(Character.forDigit(x & 15, 16));
            return s.toString();
        } catch (java.security.NoSuchAlgorithmException e) { throw new IOException(e); }
    }

    static String game_version() {
        try {
            java.util.Optional<net.fabricmc.loader.api.ModContainer> mc = FabricLoader.getInstance().getModContainer("minecraft");
            return mc.isPresent() ? mc.get().getMetadata().getVersion().getFriendlyString() : null;
        } catch (Throwable t) { return null; }
    }

    public static List<String> relaunch_cmd() {
        try {
            FabricLoader fl = FabricLoader.getInstance();
            if (fl.getEnvironmentType() != EnvType.CLIENT) return null;
            File game = fl.getGameDir().toFile().getAbsoluteFile(), inst = game.getParentFile(), bin = new File(game, "bin");
            String cp = System.getProperty("java.class.path", "");
            for (String e : cp.split(Pattern.quote(File.pathSeparator))) if (!e.isEmpty() && inside(new File(e), bin)) return null;
            for (String e : System.getProperty("java.library.path", "").split(Pattern.quote(File.pathSeparator)))
                if (inst != null && !e.isEmpty() && new File(e).isDirectory() && inside(new File(e), inst)) return null;
            List<String> cmd = new ArrayList<>();
            cmd.add(ProcessHandle.current().info().command().orElse(new File(new File(System.getProperty("java.home"), "bin"), "java").getAbsolutePath()));
            for (String a : java.lang.management.ManagementFactory.getRuntimeMXBean().getInputArguments()) {
                if (a.startsWith("-agentlib:jdwp") || a.startsWith("-Xrunjdwp") || a.startsWith("-Dopenhouse.run=")) continue;
                cmd.add(a);
            }
            for (String k : new String[] { "minecraft.applet.TargetDirectory", "multimc.instance.title", "multimc.instance.icon" }) {
                String v = System.getProperty(k);
                boolean there = false;
                for (String c : cmd) there |= c.startsWith("-D" + k + "=");
                if (v != null && !there) cmd.add("-D" + k + "=" + v);
            }
            cmd.add("-cp");
            cmd.add(cp);
            cmd.add("net.fabricmc.loader.impl.launch.knot.KnotClient");
            cmd.addAll(Arrays.asList(fl.getLaunchArguments(false)));
            return cmd;
        } catch (Throwable t) {
            return null;
        }
    }

    static boolean inside(File f, File dir) {
        return f.toPath().toAbsolutePath().normalize().startsWith(dir.toPath().toAbsolutePath().normalize());
    }

    static File restart_log() {
        File d = new File(FabricLoader.getInstance().getGameDir().toFile(), "openhouse");
        d.mkdirs();
        return new File(d, "restart.log");
    }

    public static void start(List<String> cmd) throws IOException {
        new ProcessBuilder(cmd).directory(new File(System.getProperty("user.dir"))).redirectErrorStream(true).redirectOutput(restart_log()).start();
    }

    public static void after_exit(List<File> files, List<String> cmd) throws IOException {
        File dir = new File(new File(FabricLoader.getInstance().getGameDir().toFile(), "openhouse"), "boot");
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("can't create " + dir);
        String cn = Boot.class.getName(), path = cn.replace('.', '/') + ".class";
        byte[] me;
        try (InputStream in = Boot.class.getResourceAsStream(Boot.class.getSimpleName() + ".class")) {
            if (in == null) throw new IOException("can't read " + path);
            me = in.readAllBytes();
        }
        File jar = new File(dir, "rube-boot.jar");
        try (java.util.zip.ZipOutputStream o = new java.util.zip.ZipOutputStream(Files.newOutputStream(jar.toPath()))) {
            o.putNextEntry(new java.util.zip.ZipEntry(path));
            o.write(me);
            o.closeEntry();
        }
        String loader;
        try { loader = new File(FabricLoader.class.getProtectionDomain().getCodeSource().getLocation().toURI()).getAbsolutePath(); }
        catch (Exception e) { throw new IOException(e); }
        List<String> c = new ArrayList<>(Arrays.asList(new File(new File(System.getProperty("java.home"), "bin"), "java").getAbsolutePath(),
                "-Xmx64m", "-Djava.awt.headless=true", "-cp", jar.getAbsolutePath() + File.pathSeparator + loader, cn, "--after", restart_log().getAbsolutePath()));
        for (File f : files) c.add(f.getAbsolutePath());
        c.add("--");
        c.addAll(cmd);
        helper = new ProcessBuilder(c).directory(new File(System.getProperty("user.dir"))).redirectErrorStream(true).redirectOutput(new File(dir, "boot.log")).start();
    }

    public static void main(String[] a) throws Exception {
        if (a.length < 2 || !a[0].equals("--after")) return;
        try { while (System.in.read() >= 0) { } } catch (IOException ignored) { }
        Thread.sleep(500);
        int sep = Arrays.asList(a).indexOf("--");
        if (sep < 0) sep = a.length;
        List<File> left = new ArrayList<>();
        for (int i = 2; i < sep; i++) left.add(new File(a[i]));
        for (int i = 0; i < 40 && !left.isEmpty(); i++) {
            left = disable(left);
            if (!left.isEmpty()) Thread.sleep(250);
        }
        for (File f : left) log("couldn't rename " + f + ": rename it so it ends in .disabled by hand");
        List<String> cmd = new ArrayList<>(Arrays.asList(a).subList(Math.min(sep + 1, a.length), a.length));

        if (!cmd.isEmpty() && left.isEmpty())
            new ProcessBuilder(cmd).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.appendTo(new File(a[1]))).start();
    }
}
