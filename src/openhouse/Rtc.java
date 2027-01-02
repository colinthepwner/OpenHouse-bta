package openhouse;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public final class Rtc {
    static final String VERSION = "0.20.0";
    static final String BASE = "https://repo1.maven.org/maven2/dev/onvoid/webrtc/webrtc-java/" + VERSION + "/";

    static final String[][] PINS = {
        { "", "7c2b8349fd1a628b7ced59106ab4dd3314dd0a0e0944ea0e740f84ac9c4ff349" },
        { "windows-x86_64", "f805996d5903b922289aef4387830b22e42d5600b4b3dfb8358edcdf0a025ee4" },
        { "windows-aarch64", "14fa6b791919ad6c066f88af19d148b59f36a04c41c9c4baf01317b49bd6a81b" },
        { "linux-x86_64", "b2f58cf5e8d27d0488ab3c5ab6e03261549850c92ed1e73527a138510df43137" },
        { "linux-aarch64", "fae8780cc769b950c735c64ec22e92789b6783dd84fabe93da4b43522383d509" },
        { "linux-aarch32", "21d9af0e3923331c00ef391b0ab6a4862d7a1c419573383ccfc1ba818beddc93" },
        { "macos-x86_64", "3ff48d08a8fb8b76ba307d4ed6d63f2c1043810ec9f49f6c9f5e01e97930d1ab" },
        { "macos-aarch64", "c9c2c1e1202b191b8e07bac48db31aef6cefdb4248a3dd58a3b04dfeaa2cfb09" },
    };

    public static final String PREFIX = "openhouse-";

    public static final String[] SIGNALS = { sig_url("OPENHOUSE_SIGNAL1", "wss://0.peerjs.com:443/peerjs?key=peerjs"),
            sig_url("OPENHOUSE_SIGNAL2", "wss://oh-signal.mcre.workers.dev/peerjs?key=peerjs") };
    public static final String[] SIGNAL_NAMES = { "matchmaking server", "backup matchmaking server" };

    static final long BEAT2_MS = 120000, PING_MS = 30000;

    public static void beat(int k, WsClient s, long[] t) throws java.io.IOException {
        long now = System.currentTimeMillis();
        if (k == 0 || now - t[0] >= BEAT2_MS) { s.send("{\"type\":\"HEARTBEAT\"}"); t[0] = t[1] = now; }
        else if (now - t[1] >= PING_MS) { s.ping(); t[1] = now; }
    }

    static String sig_url(String env, String def) {
        String s = System.getenv(env);
        return s != null && !s.isEmpty() ? s : def;
    }

    public static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    public static final int PICKED_MIN = 6, PICKED_MAX = 16;

    public static final String PICKED_RULE = PICKED_MIN + " to " + PICKED_MAX
            + " letters/digits, and not 3 letters then 3 numbers (random codes look like that)";

    private Rtc() { }

    public static String normalizeCode(String typed) {
        if (typed == null) return null;
        StringBuilder b = new StringBuilder();
        for (char c : typed.toCharArray()) {
            if (c == ' ' || c == '-' || c == '\t' || c == '_') continue;
            b.append(Character.toUpperCase(c));
        }
        String c = b.toString();
        if (c.length() == 5) {
            for (int k = 0; k < 5; k++) if (ALPHABET.indexOf(c.charAt(k)) < 0) return null;
            return c;
        }
        return isPicked(c) || RoomCodes.isRandom(c) ? c : null;
    }

    public static boolean isPicked(String c) {
        if (c == null || c.length() < PICKED_MIN || c.length() > PICKED_MAX) return false;
        if (RoomCodes.isRandom(c)) return false;
        for (int k = 0; k < c.length(); k++) {
            char ch = c.charAt(k);
            if (!((ch >= 'A' && ch <= 'Z') || (ch >= '0' && ch <= '9'))) return false;
        }
        return true;
    }

    public static String classifier() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String arch = System.getProperty("os.arch", "").toLowerCase(Locale.ROOT);
        String o = os.contains("win") ? "windows" : os.contains("mac") ? "macos" : os.contains("linux") ? "linux" : null;
        String a = (arch.equals("amd64") || arch.equals("x86_64") || arch.equals("x86-64")) ? "x86_64"
                 : (arch.equals("aarch64") || arch.equals("arm64")) ? "aarch64"
                 : (arch.startsWith("arm") || arch.equals("aarch32")) ? "aarch32" : null;
        return o == null || a == null ? null : o + "-" + a;
    }

    static String pin(String classifier) {
        for (String[] p : PINS) if (p[0].equals(classifier)) return p[1];
        return null;
    }

    public static List<File> libraries(File libDir, Consumer<String> status) throws IOException {
        String cls = classifier();
        if (cls == null || pin(cls) == null)
            throw new IOException("room codes need WebRTC, which has no build for this system ("
                    + System.getProperty("os.name") + " " + System.getProperty("os.arch") + ")");
        List<File> out = new ArrayList<>();
        out.add(fetch(libDir, "", status));
        out.add(fetch(libDir, cls, status));
        return out;
    }

    private static File fetch(File dir, String classifier, Consumer<String> status) throws IOException {
        String name = "webrtc-java-" + VERSION + (classifier.isEmpty() ? "" : "-" + classifier) + ".jar";
        String what = classifier.isEmpty() ? "WebRTC" : "WebRTC for " + classifier;
        return fetchPinned(dir, BASE + name, name, pin(classifier), what, status);
    }

    public static final String BTA_SERVER_VERSION = "8.0.1";
    static final String BTA_SERVER_URL = "https://downloads.betterthanadventure.net/bta-server/release/v8.0.1/server.jar";
    static final String BTA_SERVER_SHA256 = "8a148b80ee71f54c328a5a0b9d4859ed6ff5310d3317405a14e74357da940106";

    public static File btaServer(File dir, Consumer<String> status) throws IOException {
        return fetchPinned(dir, BTA_SERVER_URL, "bta-server-" + BTA_SERVER_VERSION + ".jar", BTA_SERVER_SHA256, "the BTA server", status);
    }

    static final String BTA_CLIENT_URL = "https://downloads.betterthanadventure.net/bta-client/release/v8.0.1/client.jar";
    static final String BTA_CLIENT_SHA256 = "389f042bfd5c02f2bb282303a679a2371e6d6d8c80c6d7afec0a9f48c749b982";

    public static String btaClientUrl() { return BTA_CLIENT_URL; }
    public static String btaServerUrl() { return BTA_SERVER_URL; }
    public static File btaClientIfThere(File dir) { return there(dir, "bta-client-" + BTA_SERVER_VERSION + ".jar", BTA_CLIENT_SHA256); }
    public static File btaServerIfThere(File dir) { return there(dir, "bta-server-" + BTA_SERVER_VERSION + ".jar", BTA_SERVER_SHA256); }

    public static File btaServerIfThere(File dir, String version) {
        Bta.V v = Bta.byName(version);
        if (v == null) return null;
        if (v.server_sha != null) return there(dir, "bta-server-" + v.name + ".jar", v.server_sha);
        File pins = new File(dir, "bta-server-pins.properties");
        java.util.Properties p = new java.util.Properties();
        if (pins.isFile()) try (InputStream in = new FileInputStream(pins)) { p.load(in); } catch (IOException e) { return null; }
        String want = p.getProperty(v.name);
        File f = want == null ? null : there(dir, "bta-server-" + v.name + ".jar", want);

        return f != null ? f : MadeServer.if_there(dir, v.name);
    }
    static File there(File dir, String name, String want) {
        File f = new File(dir, name);
        try { return f.isFile() && want.equals(sha256(f)) ? f : null; } catch (IOException e) { return null; }
    }

    public static File btaClient(File dir, Consumer<String> status) throws IOException {
        return fetchPinned(dir, BTA_CLIENT_URL, "bta-client-" + BTA_SERVER_VERSION + ".jar", BTA_CLIENT_SHA256, "BTA " + BTA_SERVER_VERSION, status);
    }

    public static boolean hasServer(String version) {
        return Bta.byName(version) != null;
    }

    public static File btaServer(File dir, String version, Consumer<String> status) throws IOException {
        Bta.V v = Bta.byName(version);
        if (v == null) throw new IOException("no BTA server known for " + version);
        if (v.server_sha != null) return fetchPinned(dir, v.server_url(), "bta-server-" + v.name + ".jar", v.server_sha, "the BTA " + v.name + " server", status);

        File pins = new File(dir, "bta-server-pins.properties");
        java.util.Properties p = new java.util.Properties();
        if (pins.isFile()) try (InputStream in = new FileInputStream(pins)) { p.load(in); }
        String want = p.getProperty(v.name);
        File f;
        try {
            f = fetchPinned(dir, v.server_url(), "bta-server-" + v.name + ".jar", want, "the BTA " + v.name + " server", status);
        } catch (IOException e) {

            try { return MadeServer.make(dir, v, status); }
            catch (IOException m) { throw new IOException(e.getMessage() + ". " + m.getMessage(), e); }
        }
        MadeServer.forget(dir, v.name);
        if (want == null) {
            p.setProperty(v.name, sha256(f));
            try (OutputStream o = new FileOutputStream(pins)) { p.store(o, "BTA servers newer than this OpenHouse: checksums from their first download"); }
        }
        return f;
    }

    public static String adoptBtaServer(File dir, File folder, File skip) {
        Bta.V v = officialServerIn(folder, skip);
        if (v == null) return null;
        File target = new File(dir, "bta-server-" + v.name + ".jar");
        if (target.isFile()) return null;
        File[] jars = folder.listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".jar"));
        if (jars == null) return null;
        for (File j : jars) {
            if (j.equals(skip) || j.length() < 1_000_000 || j.length() > 100_000_000) continue;
            try {
                if (!v.server_sha.equals(sha256(j))) continue;
                if (!dir.isDirectory() && !dir.mkdirs()) return null;
                File tmp = new File(dir, target.getName() + ".part");
                java.nio.file.Files.copy(j.toPath(), tmp.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                java.nio.file.Files.move(tmp.toPath(), target.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                return j.getName();
            } catch (IOException ignored) { }
        }
        return null;
    }

    public static Bta.V officialServerIn(File folder, File skip) {
        File[] jars = folder == null ? null : folder.listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".jar"));
        if (jars == null) return null;
        for (File j : jars) {
            if (j.equals(skip) || j.length() < 1_000_000 || j.length() > 100_000_000) continue;
            try {
                String h = sha256(j);
                for (Bta.V v : Bta.ALL) if (v.server_sha.equals(h)) return v;
            } catch (IOException ignored) { }
        }
        return null;
    }

    static final String[][] LOADER = {
        { "https://maven.thesignalumproject.net/infrastructure/net/fabricmc/fabric-loader/0.18.4-bta.11/fabric-loader-0.18.4-bta.11.jar",
          "d498d0279a4a72fbc95b56a9c9f8be4ffc5838d516423ec11f21899abe86e4f9" },
        { "https://repo1.maven.org/maven2/org/ow2/asm/asm/9.9/asm-9.9.jar",
          "03d99a74ad1ee5c71334ef67437f4ef4fe3488caa7c96d8645abc73c8e2017d4" },
        { "https://repo1.maven.org/maven2/org/ow2/asm/asm-analysis/9.9/asm-analysis-9.9.jar",
          "6a15d28e8bd29ba4fd5bca4baf9b50e8fba2d7b51fbf78cfa0c875a7214c678b" },
        { "https://repo1.maven.org/maven2/org/ow2/asm/asm-commons/9.9/asm-commons-9.9.jar",
          "db2f6f26150bbe7c126606b4a1151836bcc22a1e05a423b3585698bece995ff8" },
        { "https://repo1.maven.org/maven2/org/ow2/asm/asm-tree/9.9/asm-tree-9.9.jar",
          "42178f3775c9c63f9e5e1446747d29b4eca4d91bd6e75e5c43cfa372a47d38c6" },
        { "https://repo1.maven.org/maven2/org/ow2/asm/asm-util/9.9/asm-util-9.9.jar",
          "3842e13cfe324ee9ab7cdc4914be9943541ead397c17e26daf0b8a755bede717" },
        { "https://maven.fabricmc.net/net/fabricmc/sponge-mixin/0.17.0+mixin.0.8.7/sponge-mixin-0.17.0+mixin.0.8.7.jar",
          "e7889fcd185e4199052dcbcf0fe2128581cbf8630aea7feb37429667b1ba49a9" },
        { "https://repo1.maven.org/maven2/io/github/llamalad7/mixinextras-fabric/0.5.0/mixinextras-fabric-0.5.0.jar",
          "5f3f1313f8b3683c370a63c447c3722c5bc35e9bd16ad32e860ad9c786a60749" },
    };

    public static boolean coarseProgress(String line) {
        int at = line.lastIndexOf("... ");
        if (!line.startsWith("Downloading ") || at < 0 || !line.endsWith("%")) return true;
        try { return Integer.parseInt(line.substring(at + 4, line.length() - 1).trim()) % 25 == 0; } catch (NumberFormatException e) { return true; }
    }

    static final String FLATLAF_URL = "https://repo1.maven.org/maven2/com/formdev/flatlaf/3.6.2/flatlaf-3.6.2.jar";
    static final String FLATLAF_SHA256 = "32c79dee6d51341a3f8603598415841b4461fe535de2c34bcc8ee40e91e72267";

    public static File flatLaf(File dir, Consumer<String> status) throws IOException {
        return fetchPinned(dir, FLATLAF_URL, "flatlaf-3.6.2.jar", FLATLAF_SHA256, "the window's look (FlatLaf)", status);
    }

    static final String[][] SLF4J = {
        { "https://repo1.maven.org/maven2/org/slf4j/slf4j-api/2.0.17/slf4j-api-2.0.17.jar",
          "7b751d952061954d5abfed7181c1f645d336091b679891591d63329c622eb832" },

        { "https://repo1.maven.org/maven2/org/slf4j/slf4j-simple/2.0.17/slf4j-simple-2.0.17.jar",
          "ddfea59ac074c6d3e24ac2c38622d2d963895e17f70b38ed4bdae4d780be6964" },
    };
    public static List<File> slf4jFor(File serverJar, File dir, Consumer<String> status) throws IOException {
        List<File> out = new ArrayList<>();
        try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(serverJar)) {

            if (z.getEntry("org/slf4j/LoggerFactory.class") != null || z.getEntry("org/apache/logging/log4j/LogManager.class") == null) return out;
        }
        for (String[] p : SLF4J) {
            String name = p[0].substring(p[0].lastIndexOf('/') + 1);
            out.add(fetchPinned(dir, p[0], name, p[1], "logging for this BTA (" + name + ")", status));
        }
        return out;
    }

    static final String SQLITE_URL = "https://repo1.maven.org/maven2/org/xerial/sqlite-jdbc/3.50.3.0/sqlite-jdbc-3.50.3.0.jar";
    static final String SQLITE_SHA256 = "a3f53a2aa15ae9425a9e793bbe9c8e5288febeb4b65ef5c1a4e80d4c2045cf08";
    public static File sqlite(File dir, Consumer<String> status) throws IOException {
        return fetchPinned(dir, SQLITE_URL, "sqlite-jdbc-3.50.3.0.jar", SQLITE_SHA256, "the SQLite database driver", status);
    }

    public static List<File> babricLoader(File dir, Consumer<String> status) throws IOException {
        List<File> out = new ArrayList<>();
        for (String[] p : LOADER) {
            String name = p[0].substring(p[0].lastIndexOf('/') + 1);
            out.add(fetchPinned(dir, p[0], name, p[1], "the mod loader (" + name + ")", status));
        }
        return out;
    }

    static final String[][] BETA_LOADER = {
        { "https://maven.glass-launcher.net/babric/babric/fabric-loader/0.15.6-babric.2/fabric-loader-0.15.6-babric.2.jar",
          "54c217a622528806fb8ec60e0eb36b3743214213f94c697adeca8e1430d57b84" },
        { "https://maven.fabricmc.net/net/fabricmc/sponge-mixin/0.12.5+mixin.0.8.5/sponge-mixin-0.12.5+mixin.0.8.5.jar",
          "43d46bce43e1df1210970ce2e8610c4f617bb4173093eae975f7abd4de1bf0fa" },

        { "https://maven.glass-launcher.net/babric/babric/intermediary/b1.7.3/intermediary-b1.7.3-v2.jar",
          "f9807a8f06a7f76c0555759c0621eb135b8355a84faac982eab4f6d1504abc96" },
    };
    public static List<File> betaLoader(File dir, Consumer<String> status) throws IOException {
        List<File> out = new ArrayList<>();
        for (String[] p : BETA_LOADER) {
            String name = p[0].substring(p[0].lastIndexOf('/') + 1);
            out.add(fetchPinned(dir, p[0], name, p[1], "Beta 1.7.3's mod loader (" + name + ")", status));
        }

        for (String[] p : LOADER) {
            String name = p[0].substring(p[0].lastIndexOf('/') + 1);
            if (name.startsWith("asm")) out.add(fetchPinned(dir, p[0], name, p[1], "the mod loader (" + name + ")", status));
        }
        return out;
    }

    private static final java.util.Map<String, Object> FETCHING = new java.util.HashMap<String, Object>();

    static File fetchPinned(File dir, String url, String name, String want, String what, Consumer<String> status) throws IOException {
        Object lock;
        synchronized (FETCHING) {
            String k = new File(dir, name).getAbsolutePath();
            lock = FETCHING.get(k);
            if (lock == null) { lock = new Object(); FETCHING.put(k, lock); }
        }
        synchronized (lock) {
            return fetchPinnedNow(dir, url, name, want, what, status);
        }
    }

    private static File fetchPinnedNow(File dir, String url, String name, String want, String what, Consumer<String> status) throws IOException {
        File f = new File(dir, name);
        if (f.isFile() && want != null && want.equals(sha256(f))) return f;
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("can't create " + dir);

        File busy = new File(dir, name + ".busy");
        java.nio.channels.FileLock k = null;
        try (RandomAccessFile l = new RandomAccessFile(busy, "rw")) {
            try { k = want == null ? null : l.getChannel().tryLock(); } catch (IOException e) { }
            if (k != null) return fetch(new File(dir, name + ".part"), true, f, url, name, want, what, status);
            File own = File.createTempFile(name + ".", ".part", dir);
            try { return fetch(own, false, f, url, name, want, what, status); } finally { own.delete(); }
        } finally { if (k != null || File.separatorChar == '\\') busy.delete(); }
    }

    private static File fetch(File tmp, boolean keep, File f, String url, String name, String want, String what, Consumer<String> status) throws IOException {
        status.accept("Downloading " + what + " (only once)...");
        boolean kept = tmp.length() > 0;
        for (int go = 0, dry = 0; ; go++) {
            long was = tmp.length();
            try { pull(url, name, tmp, want != null, go < 5 ? 3000 : 15000, what, status); break; }
            catch (IOException e) {
                dry = tmp.length() > was ? 0 : dry + 1;
                if (want == null || go >= 30 || dry >= 2) throw new IOException(e.getMessage() != null && e.getMessage().startsWith("can't download") ? e.getMessage() : "can't download " + what + " (" + e.getMessage() + ")", e);
            }
        }
        String got = sha256(tmp);
        if (want != null && !want.equals(got)) {
            tmp.delete();
            if (kept && !tmp.exists()) return fetch(tmp, keep, f, url, name, want, what, status);
            throw new IOException(name + " didn't match its expected checksum, not using it");
        }

        if (want != null && f.isFile() && want.equals(sha256(f))) { tmp.delete(); return f; }
        if (f.exists()) f.delete();
        if (!tmp.renameTo(f)) throw new IOException("can't move " + tmp + " to " + f);
        return f;
    }

    public static void whole(HttpURLConnection c, long got) throws IOException {
        if (got < c.getContentLengthLong()) throw new IOException("the connection dropped");
    }
    private static void pull(String url, String name, File tmp, boolean more, int look, String what, Consumer<String> status) throws IOException {
        long got = more ? tmp.length() : 0;
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(more ? 15000 : 60000);
        c.setRequestProperty("User-Agent", "openhouse");
        if (got > 0) c.setRequestProperty("Range", "bytes=" + got + "-");
        int code = c.getResponseCode();
        if (code == 416 && got > 0) { c.disconnect(); return; }
        if (code != 200 && code != 206) throw new IOException("can't download " + what + ": HTTP " + code + " for " + name);
        if (code == 200) got = 0;
        long len = c.getContentLengthLong(), total = len > 0 ? got + len : 0;
        try (InputStream in = c.getInputStream(); OutputStream o = new FileOutputStream(tmp, got > 0)) {
            byte[] buf = new byte[65536];
            int lastPct = -1;
            int n;
            long at = System.nanoTime(), mark = got;
            while ((n = in.read(buf)) > 0) {
                o.write(buf, 0, n);
                got += n;

                long now = System.nanoTime();
                if (more && got < total && now - at > look * 1_000_000L) {
                    if (got - mark < 50L * look) { c.disconnect(); throw new IOException("the connection was crawling at " + got * 100 / total + "%"); }
                    at = now; mark = got;
                }
                if (total > 0) {
                    int pct = (int) (got * 100 / total);

                    if (pct / 5 != lastPct / 5) { lastPct = pct; status.accept("Downloading " + what + " (only once)... " + pct + "%"); }
                }
            }
        }
        if (total > 0 && got < total) throw new IOException("the connection dropped at " + got * 100 / total + "%");
    }

    public static String sha256(byte[] data) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(data);
            StringBuilder b = new StringBuilder();
            for (byte x : md.digest()) b.append(String.format("%02x", x & 0xff));
            return b.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public static String sha256(File f) throws IOException {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            try (InputStream in = new FileInputStream(f)) {
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
            }
            StringBuilder b = new StringBuilder();
            for (byte x : md.digest()) b.append(String.format("%02x", x & 0xff));
            return b.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
    }

    public static File self() throws IOException {
        try {
            java.security.CodeSource cs = Rtc.class.getProtectionDomain().getCodeSource();
            if (cs != null && cs.getLocation() != null && "file".equals(cs.getLocation().getProtocol())) {
                File f = new File(cs.getLocation().toURI());
                if (f.isDirectory() ? new File(f, "openhouse/rtc/JoinMain.class").isFile() : f.isFile()) return f;
            }
        } catch (Exception ignored) { }
        throw new IOException("can't find the OpenHouse jar on disk to start WebRTC with");
    }

    public static final String NO_LIB = "NOLIB ";

    public static String why(Throwable e) {
        StringBuilder sb = new StringBuilder();
        for (Throwable t = e; t != null && sb.length() < 400; t = t.getCause() == t ? null : t.getCause()) {
            if (sb.length() > 0) sb.append(" / ");
            sb.append(t.getClass().getSimpleName());
            if (t.getMessage() != null) sb.append(": ").append(t.getMessage());
        }
        return sb.toString().replace('\n', ' ').replace('\r', ' ');
    }

    public static String noLibAdvice(String why) {
        String w = why == null ? "" : why.toLowerCase(java.util.Locale.ROOT);
        if (w.contains("application control") || w.contains("policy has blocked") || w.contains("blocked"))
            return "Windows blocked a file OpenHouse needs for room codes (Smart App Control), so room codes can't work on this PC. "
                    + "To allow it, turn off Smart App Control in Windows Security > App & browser control.";
        return "Room codes can't start on this PC: OpenHouse's connection library didn't load (" + why + ").";
    }

    static int javaMajor() {
        String v = System.getProperty("java.specification.version", "");
        try {
            return v.startsWith("1.") ? Integer.parseInt(v.substring(2)) : Integer.parseInt(v.split("\\.")[0]);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static Process start(File self, List<File> libs, String mainClass, List<String> args) throws IOException {
        StringBuilder cp = new StringBuilder(self.getAbsolutePath());
        for (File f : libs) cp.append(File.pathSeparator).append(f.getAbsolutePath());
        String java = new File(new File(System.getProperty("java.home"), "bin"), "java").getAbsolutePath();
        List<String> cmd = new ArrayList<>();
        cmd.add(java);
        cmd.add("-Xmx128m");

        cmd.add("-XX:+IgnoreUnrecognizedVMOptions");
        cmd.add("-XX:TieredStopAtLevel=1");

        if (javaMajor() >= 17) cmd.add("--enable-native-access=ALL-UNNAMED");

        cmd.add("-Djava.awt.headless=true");
        cmd.add("-cp");
        cmd.add(cp.toString());
        cmd.add(mainClass);
        cmd.addAll(args);
        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.redirectErrorStream(true);
        return pb.start();
    }
}
