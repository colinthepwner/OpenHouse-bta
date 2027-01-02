package openhouse;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class Update {
    private Update() { }

    static final String API = "https://api.github.com/repos/colinthepwner/OpenHouse-bta/releases/latest";
    static final String DOWNLOADS = "https://github.com/colinthepwner/OpenHouse-bta/releases/download/";
    public static final String HELPER_ASSET = "openhouse-helper.jar";

    public static final class Release {
        public final String version, file, url, sha256;
        public final long size;

        public volatile String important;
        public boolean rebuild;
        public Release(String version, String file, String url, String sha256, long size) {
            this.version = version; this.file = file; this.url = url; this.sha256 = sha256; this.size = size;
        }
        public boolean newer() { return version != null && (Version.compare(version, Version.VERSION) > 0 || rebuild); }
    }

    public static volatile File state_dir;
    static volatile String self_sha;
    static volatile boolean self_done;
    static final String TRIED = "update-rebuilds.txt";

    static String self_sha() {
        if (!self_done) {
            try { File me = Rtc.self(); if (me.isFile()) self_sha = Rtc.sha256(me); } catch (Exception ignored) { }
            self_done = true;
        }
        return self_sha;
    }

    static boolean tried(String sha) {
        File f = state_dir == null ? null : new File(state_dir, TRIED);
        try { return f != null && f.isFile() && new String(java.nio.file.Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8).contains(sha); }
        catch (IOException e) { return true; }
    }

    static boolean rebuild(Map<String, Object> r, String v, String mine) {
        if (state_dir == null || v == null || Version.compare(v, mine) != 0) return false;
        String me = self_sha();
        if (me == null) return false;
        boolean any = false;
        for (Map<String, Object> a : assets(r)) {
            String d = Json.str(a.get("digest"));
            if (d == null || !d.startsWith("sha256:")) continue;
            d = d.substring(7).toLowerCase();
            if (d.equals(me) || tried(d)) return false;
            any = true;
        }
        return any;
    }

    static Release mark(Release x, Map<String, Object> root) {
        if (x != null) x.rebuild = rebuild(root, x.version, Version.VERSION);
        return x;
    }

    public static String gameVersion(String modVersion) {
        int plus = modVersion == null ? -1 : modVersion.indexOf('+');
        return plus < 0 ? "" : modVersion.substring(plus + 1);
    }

    public static Release latestMod(String gameVersion) throws IOException {
        return mod_asset(latest(), gameVersion);
    }

    static final String LIST_API = "https://api.github.com/repos/colinthepwner/OpenHouse-bta/releases?per_page=30";

    static final String FEED = System.getProperty("openhouse.update.feed");
    static String list_api() { return FEED != null ? FEED + "releases.json" : LIST_API; }
    static String downloads() { return FEED != null ? FEED : DOWNLOADS; }

    static final String LATEST_WEB = "https://github.com/colinthepwner/OpenHouse-bta/releases/latest";
    public static final long PROBE_MS = Long.getLong("openhouse.update.every", 300) * 1000L;
    static final int FULL = 6;

    public static String latest_tag() throws IOException {
        if (FEED != null) {
            HttpURLConnection c = open(list_api(), null);
            String body;
            try (InputStream in = c.getInputStream()) { body = new String(readAll(in, 4 << 20), StandardCharsets.UTF_8); }
            String best = null;
            Object all = Json.parse(body);
            if (all instanceof List) for (Object o : (List<?>) all) {
                Map<String, Object> r = Json.obj(o);
                if (r == null || Boolean.TRUE.equals(r.get("prerelease")) || Boolean.TRUE.equals(r.get("draft"))) continue;
                String v = Version.base(Json.str(r.get("tag_name")));
                if (v != null && (best == null || Version.compare(v, best) > 0)) best = v;
            }
            return best;
        }
        HttpURLConnection c = (HttpURLConnection) new URL(LATEST_WEB).openConnection();
        c.setConnectTimeout(6000);
        c.setReadTimeout(15000);
        c.setRequestProperty("User-Agent", "OpenHouse/" + Version.VERSION);
        c.setInstanceFollowRedirects(false);
        try {
            int code = c.getResponseCode();
            String loc = c.getHeaderField("Location");
            int i = loc == null ? -1 : loc.lastIndexOf("/tag/");
            if (code / 100 != 3 || i < 0) throw new IOException("HTTP " + code + " from github.com");
            return Version.base(java.net.URLDecoder.decode(loc.substring(i + 5), "UTF-8"));
        } finally { c.disconnect(); }
    }

    static volatile Runnable on_heard;
    static volatile long heard_at;
    public static void heard(String v) {
        if (v == null || Version.compare(v, Version.VERSION) <= 0) return;
        long now = System.currentTimeMillis();
        if (now - heard_at < 120_000L) return;
        heard_at = now;
        Runnable r = on_heard;
        if (r != null) r.run();
    }

    public interface Look { void run() throws Exception; }
    static final Object WAKE = new Object();

    public static volatile boolean busy;
    public static volatile long first_ms = 120_000L;
    public static void watch(String name, java.util.function.Supplier<String> have, Look look, java.util.function.Consumer<String> fail) {
        Thread t = new Thread(() -> {
            on_heard = () -> { synchronized (WAKE) { WAKE.notifyAll(); } };
            int n = 1;
            try {
                synchronized (WAKE) { WAKE.wait(Math.min(PROBE_MS, first_ms)); }
                while (true) {
                    try {
                        boolean go = n++ % FULL == 0;
                        if (!go) { String tag = latest_tag(); go = tag != null && Version.compare(tag, have.get()) > 0; }
                        if (go) look.run();
                    } catch (Exception e) { fail.accept(e.toString()); }
                    synchronized (WAKE) { WAKE.wait(PROBE_MS); }
                }
            } catch (InterruptedException ignored) { }
        }, name);
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }

    public static Release openhost_newest() throws IOException {
        HttpURLConnection c = open(list_api(), "application/vnd.github+json");
        String body;
        try (InputStream in = c.getInputStream()) { body = new String(readAll(in, 4 << 20), StandardCharsets.UTF_8); }
        Object all = Json.parse(body);
        if (!(all instanceof List)) throw new IOException("GitHub's answer didn't make sense");
        Release best = null;
        for (Object o : (List<?>) all) {
            Map<String, Object> r = Json.obj(o);
            if (r == null || Boolean.TRUE.equals(r.get("prerelease")) || Boolean.TRUE.equals(r.get("draft"))) continue;
            String v = Version.base(Json.str(r.get("tag_name")));
            if (v == null || Version.compare(v, Version.VERSION) <= 0 || (best != null && Version.compare(v, best.version) <= 0)) continue;
            for (Map<String, Object> a : assets(r)) if (OPENHOST_ASSET.equals(Json.str(a.get("name")))) best = release(v, a);
        }
        return best;
    }
    static final java.util.regex.Pattern IMPORTANT = java.util.regex.Pattern.compile("<!--\\s*important\\s*(?::\\s*(.*?))?\\s*-->", java.util.regex.Pattern.CASE_INSENSITIVE | java.util.regex.Pattern.DOTALL);

    static volatile String why_important;
    static final java.util.regex.Pattern PROTO = java.util.regex.Pattern.compile("<!--\\s*protocol\\s*(\\d+)\\s*-->", java.util.regex.Pattern.CASE_INSENSITIVE);
    static final long SETTLE = 2 * 3600_000L, STALE = 3 * 86400_000L;
    static final int BATCH = 3;

    public static Release mod_to_offer(String gameVersion) throws IOException {
        Map<String, Object> r = held(null);
        return r == null ? null : mod_asset(r, gameVersion);
    }

    public static Release[] mod_check(String gameVersion) throws IOException {
        @SuppressWarnings("unchecked") Map<String, Object>[] top = new Map[1];
        Map<String, Object> r = held(top);
        Release[] out = { r == null ? null : mod_asset(r, gameVersion), top[0] == null ? null : mod_asset(top[0], gameVersion) };
        for (Release x : out) if (x != null) x.important = why_important;
        return out;
    }

    public static List<Release> mod_all(String gameVersion) throws IOException {
        HttpURLConnection c = open(list_api(), "application/vnd.github+json");
        String body;
        try (InputStream in = c.getInputStream()) { body = new String(readAll(in, 4 << 20), StandardCharsets.UTF_8); }
        Object all = Json.parse(body);
        if (!(all instanceof List)) throw new IOException("GitHub's answer didn't make sense");
        List<Release> out = new ArrayList<>();
        for (Object o : (List<?>) all) {
            Map<String, Object> r = Json.obj(o);
            if (r == null || Boolean.TRUE.equals(r.get("prerelease")) || Boolean.TRUE.equals(r.get("draft"))) continue;
            String v = Version.base(Json.str(r.get("tag_name")));
            if (v == null || Version.compare(v, Version.VERSION) < 0) continue;
            boolean re = rebuild(r, v, Version.VERSION);
            if (Version.compare(v, Version.VERSION) == 0 && !re) continue;
            for (Map<String, Object> a : assets(r)) {
                String name = Json.str(a.get("name"));
                if (name != null && (name.equals("openhouse-" + v + "+" + gameVersion + ".jar") || name.equals("openhouse-" + v + "+universal.jar"))) { Release x = release(v, a); x.rebuild = re; out.add(x); break; }
            }
        }
        out.sort((a, b) -> Version.compare(b.version, a.version));
        return out;
    }

    public static Release mod_upto(String v, String gameVersion) throws IOException {
        for (Release r : mod_all(gameVersion)) if (Version.compare(r.version, v) <= 0 && Version.compare(r.version, Version.VERSION) > 0) return r;
        return null;
    }

    public static Release openhost_to_offer() throws IOException {
        Map<String, Object> r = held(null);
        if (r == null) return null;
        for (Map<String, Object> a : assets(r))
            if (OPENHOST_ASSET.equals(Json.str(a.get("name")))) return mark(release(Version.base(Json.str(r.get("tag_name"))), a), r);
        throw new IOException("the newest release has no OpenHost.jar");
    }

    static Map<String, Object> held(Map<String, Object>[] top) throws IOException {
        HttpURLConnection c = open(list_api(), "application/vnd.github+json");
        String body;
        try (InputStream in = c.getInputStream()) { body = new String(readAll(in, 4 << 20), StandardCharsets.UTF_8); }

        long now = c.getDate() > 0 ? c.getDate() : System.currentTimeMillis();
        return pick(body, Version.VERSION, Version.PROTOCOL, now, top);
    }

    static Map<String, Object> pick(String body, String mine, int proto, long now) throws IOException { return pick(body, mine, proto, now, null); }

    static Map<String, Object> pick(String body, String mine, int proto, long now, Map<String, Object>[] top) throws IOException {
        Object all = Json.parse(body);
        if (!(all instanceof List)) throw new IOException("GitHub's answer didn't make sense");
        List<Map<String, Object>> missing = new ArrayList<>();
        boolean urgent = false;
        for (Object o : (List<?>) all) {
            Map<String, Object> r = Json.obj(o);
            if (r == null || Boolean.TRUE.equals(r.get("prerelease")) || Boolean.TRUE.equals(r.get("draft"))) continue;
            String v = Version.base(Json.str(r.get("tag_name")));
            if (v == null) continue;
            if (Version.compare(v, mine) > 0) missing.add(r);
            else if (rebuild(r, v, mine)) { missing.add(r); urgent = true; }
        }
        if (missing.isEmpty()) return null;
        missing.sort((a, b) -> Version.compare(Version.base(Json.str(b.get("tag_name"))), Version.base(Json.str(a.get("tag_name")))));
        if (top != null) top[0] = missing.get(0);
        String why = null;
        for (Map<String, Object> r : missing) {
            String t = Json.str(r.get("body"));
            if (t == null) continue;
            java.util.regex.Matcher im = IMPORTANT.matcher(t);
            if (im.find()) {
                urgent = true;

                if (why == null || why.isEmpty()) {
                    String g = im.group(1);
                    why = g == null ? "" : g.replaceAll("\\s+", " ").trim();
                    if (why.length() > 60) why = why.substring(0, 57) + "...";
                }
            }
            java.util.regex.Matcher m = PROTO.matcher(t);
            if (m.find()) { try { if (Integer.parseInt(m.group(1)) != proto) urgent = true; } catch (NumberFormatException e) { urgent = true; } }
        }
        why_important = why;
        long newest = published(missing.get(0)), oldest = published(missing.get(missing.size() - 1));
        return offer(missing.size(), newest, oldest, urgent, now) ? missing.get(0) : null;
    }

    static Release mod_to_offer(String body, String mine, String gameVersion, long now) throws IOException {
        Map<String, Object> r = pick(body, mine, Version.PROTOCOL, now);
        return r == null ? null : mod_asset(r, gameVersion);
    }

    static boolean offer(int behind, long newest_at, long oldest_at, boolean important, long now) {
        if (important) return true;

        if (newest_at - now >= 3600_000L) return true;
        if (now - newest_at < SETTLE) return false;
        return behind >= BATCH || now - oldest_at >= STALE;
    }

    static long published(Map<String, Object> r) {
        try { return java.time.Instant.parse(Json.str(r.get("published_at"))).toEpochMilli(); } catch (Exception e) { return 0; }
    }

    static Release mod_asset(Map<String, Object> root, String gameVersion) throws IOException {
        String version = Version.base(Json.str(root.get("tag_name")));
        String exact = "openhouse-" + version + "+" + gameVersion + ".jar";
        Map<String, Object> pick = null;
        for (Map<String, Object> a : assets(root)) {
            String name = Json.str(a.get("name"));
            if (name == null || !name.startsWith("openhouse-") || !name.endsWith(".jar") || name.contains("helper") || name.contains("sources")) continue;
            if (name.equals(exact)) { pick = a; break; }
            if (pick == null) pick = a;
        }
        if (pick == null) throw new IOException("the newest release has no mod jar");
        return mark(release(version, pick), root);
    }

    public static Release latestHelper() throws IOException {
        return latestAsset(HELPER_ASSET, "the newest release has no helper");
    }

    public static final String OPENHOST_ASSET = "OpenHost.jar";

    static Release latestAsset(String name, String missing) throws IOException {
        Map<String, Object> root = latest();
        String version = Version.base(Json.str(root.get("tag_name")));
        for (Map<String, Object> a : assets(root))
            if (name.equals(Json.str(a.get("name")))) return mark(release(version, a), root);
        throw new IOException(missing);
    }

    static Map<String, Object> latest() throws IOException {
        HttpURLConnection c = open(API, "application/vnd.github+json");
        String body;
        try (InputStream in = c.getInputStream()) { body = new String(readAll(in, 1 << 20), StandardCharsets.UTF_8); }
        Map<String, Object> root = Json.obj(Json.parse(body));
        if (root == null || Version.base(Json.str(root.get("tag_name"))) == null) throw new IOException("GitHub's answer didn't make sense");
        return root;
    }

    static List<Map<String, Object>> assets(Map<String, Object> root) {
        List<Map<String, Object>> out = new ArrayList<>();
        Object list = root.get("assets");
        if (list instanceof List) for (Object o : (List<?>) list) { Map<String, Object> a = Json.obj(o); if (a != null) out.add(a); }
        return out;
    }

    static Release release(String version, Map<String, Object> a) {
        String digest = Json.str(a.get("digest"));
        String sha = digest != null && digest.startsWith("sha256:") ? digest.substring(7).toLowerCase() : null;
        Object size = a.get("size");
        return new Release(version, Json.str(a.get("name")), Json.str(a.get("browser_download_url")), sha,
                size instanceof Number ? ((Number) size).longValue() : -1);
    }

    public interface Progress { void at(long done, long total); }

    public static File download(Release r, File dir, Progress p) throws IOException { return download(r, dir, p, downloads()); }

    public static File download(Release r, File dir, Progress p, String from) throws IOException {
        if (r.url == null || !r.url.startsWith(from)) throw new IOException("unexpected download address");
        if (r.file == null || !r.file.matches("[A-Za-z0-9._+\\-]{1,120}")) throw new IOException("unexpected file name");

        if (r.sha256 == null || !r.sha256.matches("[0-9a-f]{64}")) throw new IOException("the update has no checksum, not taking it");
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("can't create " + dir);
        File part = new File(dir, r.file + ".part"), done = new File(dir, r.file);

        boolean patched = false;
        if (r.size > 0 && r.file.startsWith("openhouse-") && from.equals(downloads())) try {
            File base = Rtc.self();
            patched = base.isFile() && base.length() > r.size / 2 && UpdatePatch.get(r.url, r.size, r.sha256, base, part, p);
        } catch (Throwable t) { patched = false; }
        if (!patched) whole(r, part, p);
        if (done.exists() && !done.delete()) throw new IOException("can't replace " + done);
        if (!part.renameTo(done)) throw new IOException("can't move the download into place");

        if (r.rebuild && state_dir != null) {
            state_dir.mkdirs();
            try (OutputStream o = new FileOutputStream(new File(state_dir, TRIED), true)) { o.write((r.sha256 + "\n").getBytes(StandardCharsets.UTF_8)); }
        }
        return done;
    }

    static void whole(Release r, File part, Progress p) throws IOException {
        MessageDigest md;
        try { md = MessageDigest.getInstance("SHA-256"); } catch (Exception e) { throw new IOException(e.toString()); }
        if (r.size > 0 && pieces(r, part, p, md)) return;
        HttpURLConnection c = open(r.url, null);
        long total = r.size > 0 ? r.size : c.getContentLengthLong(), got = 0;
        try (InputStream in = c.getInputStream(); OutputStream out = new FileOutputStream(part)) {
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
                md.update(buf, 0, n);
                got += n;
                if (p != null) p.at(got, total);
                if (got > (64L << 20)) throw new IOException("the download is far too big");
            }
        }
        right(r, part, got, md);
    }

    private static boolean pieces(Release r, File part, Progress p, MessageDigest md) throws IOException {
        if (r.size > (64L << 20)) throw new IOException("the download is far too big");
        String[] where = { r.url };
        long[] got = { 0 };
        try (OutputStream out = new FileOutputStream(part)) {
            for (long at = 0; at < r.size; ) {
                long to = Math.min(r.size, at + (4 << 20));
                java.util.function.LongConsumer on = n -> { got[0] += n; if (p != null) p.at(Math.min(got[0], r.size), r.size); };
                byte[] b;
                try { b = openhouse.vt.Small.range(where[0], at, to, r.size, "OpenHouse/" + Version.VERSION, 60000, where, on); }
                catch (openhouse.vt.Small.No e) {
                    if (at == 0) return false;

                    got[0] = at;
                    b = openhouse.vt.Small.range(r.url, at, to, r.size, "OpenHouse/" + Version.VERSION, 60000, where, on);
                }
                if (b.length != to - at) throw new IOException("the download stopped short");
                out.write(b);
                md.update(b);
                at = to;
            }
        }
        right(r, part, r.size, md);
        return true;
    }

    private static void right(Release r, File part, long got, MessageDigest md) throws IOException {
        StringBuilder hex = new StringBuilder();
        for (byte b : md.digest()) hex.append(String.format("%02x", b & 0xff));
        if ((r.size > 0 && got != r.size) || (r.sha256 != null && !hex.toString().equals(r.sha256))) {
            part.delete();
            throw new IOException("the download arrived damaged, try again");
        }
    }

    public static Process startSwap(File self, File newJar, File dataDir, List<String> targets, List<String> relaunch, File workDir) throws IOException {
        return startSwap(self, newJar, dataDir, targets, relaunch, workDir, null, null);
    }

    public static Process startSwap(File self, File newJar, File dataDir, List<String> targets, List<String> relaunch, File workDir, List<String> jvm, List<String> cp) throws IOException {
        File work = new File(dataDir, "update");
        if (!work.isDirectory() && !work.mkdirs()) throw new IOException("can't create " + work);
        File swapJar = new File(work, "openhouse-swap.jar");

        for (int i = 0; ; i++) {
            try { java.nio.file.Files.copy(self.toPath(), swapJar.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING); break; }
            catch (java.nio.file.FileSystemException e) {
                if (i >= 40) throw e;
                try { Thread.sleep(250); } catch (InterruptedException x) { throw e; }
            }
        }
        List<String> cmd = new ArrayList<>();
        cmd.add(new File(new File(System.getProperty("java.home"), "bin"), "java").getAbsolutePath());
        cmd.add("-Xmx64m");
        cmd.add("-Djava.awt.headless=true");
        if (jvm != null) cmd.addAll(jvm);
        cmd.add("-cp");
        StringBuilder path = new StringBuilder(swapJar.getAbsolutePath());
        if (cp != null) for (String c : cp) path.append(File.pathSeparatorChar).append(c);
        cmd.add(path.toString());
        cmd.add("openhouse.UpdateSwap");
        cmd.add(newJar.getAbsolutePath());
        cmd.add(new File(dataDir, "update.log").getAbsolutePath());
        cmd.add(new File(dataDir, "restart.log").getAbsolutePath());
        cmd.add(workDir.getAbsolutePath());
        cmd.addAll(targets);
        cmd.add("--");
        cmd.addAll(relaunch);
        return new ProcessBuilder(cmd).redirectErrorStream(true).redirectOutput(new File(work, "swap.out")).start();
    }

    static HttpURLConnection open(String url, String accept) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(6000);
        c.setReadTimeout(15000);
        c.setRequestProperty("User-Agent", "OpenHouse/" + Version.VERSION);
        if (accept != null) c.setRequestProperty("Accept", accept);
        c.setInstanceFollowRedirects(true);
        int code = c.getResponseCode();
        if (code != 200) throw new IOException("HTTP " + code + " from " + new URL(url).getHost());
        return c;
    }

    static byte[] readAll(InputStream in, int max) throws IOException {
        java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) {
            o.write(buf, 0, n);
            if (o.size() > max) throw new IOException("answer too big");
        }
        return o.toByteArray();
    }
}
