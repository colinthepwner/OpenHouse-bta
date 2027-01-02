package openhouse;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public final class ModUpdates {
    private ModUpdates() { }

    public static final String OWNER = "colinthepwner";
    static final String API = "https://api.github.com/repos/" + OWNER + "/";

    static final Map<String, String> REPOS = new HashMap<>();
    static {
        String[] t = {
            "creatures", "mo-creatures-bta", "bonefulany", "bonefulany-bta", "elementalcreepers", "elemental-creepers-bta",
            "bwopium", "better-with-opium-bta", "betteroplenty", "finally-more-biomes-bta", "shapesnsizes", "shapes-n-sizes-bta",
            "btemu", "cathode-bta", "alphaver", "alphaver-bta", "simsrvr", "simsrvr", "younameit", "younameit-bta",
            "fairdeath", "fairdeath-bta", "foolmod", "the-fool-bta" };
        for (int i = 0; i < t.length; i += 2) REPOS.put(t[i], t[i + 1]);
    }
    static final Pattern CONTACT = Pattern.compile("github\\.com/" + OWNER + "/([A-Za-z0-9._-]+)", Pattern.CASE_INSENSITIVE);

    public static final class Mod {
        public File jar;
        public String id, version, repo, sha;
        public boolean by_me;
        public Object mc;
        public long size, time;
        public boolean time_exact;
    }

    public static final class Plan {
        public Mod mod;
        public String tag, why;
        public Update.Release asset;
        public long asset_time;
        public String from() { return "https://github.com/" + OWNER + "/" + mod.repo + "/releases/download/"; }
    }

    public static List<Mod> mine(File dir) {
        List<Mod> out = new ArrayList<>();
        File[] js = dir == null ? null : dir.listFiles((d, n) -> n.toLowerCase(Locale.ROOT).endsWith(".jar"));
        if (js == null) return out;
        Map<String, Integer> cnt = new HashMap<>();
        for (File j : js) {
            Mod m = read(j);
            if (m == null || "openhouse".equals(m.id)) continue;
            if (m.repo == null && !m.by_me) continue;
            cnt.merge(m.id, 1, Integer::sum);
            out.add(m);
        }
        out.removeIf(m -> cnt.get(m.id) > 1);
        return out;
    }

    public static Mod read(File j) {
        try (ZipFile z = new ZipFile(j)) {
            ZipEntry e = z.getEntry("fabric.mod.json");
            if (e == null) return null;
            Map<String, Object> root;
            try (InputStream in = z.getInputStream(e)) { root = Json.obj(Json.parse(new String(all(in), StandardCharsets.UTF_8))); }
            if (root == null) return null;
            Mod m = new Mod();
            m.jar = j;
            m.id = Json.str(root.get("id"));
            m.version = Json.str(root.get("version"));
            if (m.id == null) return null;
            m.repo = REPOS.get(m.id);
            Map<String, Object> c = Json.obj(root.get("contact"));
            if (m.repo == null && c != null) for (Object v : c.values()) {
                Matcher mt = v instanceof String ? CONTACT.matcher((String) v) : null;
                if (mt != null && mt.find()) { m.repo = mt.group(1).replaceAll("\\.git$", ""); break; }
            }
            Object au = root.get("authors");
            if (au instanceof List) for (Object a : (List<?>) au) {
                Object n = a instanceof Map ? ((Map<?, ?>) a).get("name") : a;
                if (n instanceof String && ((String) n).toLowerCase(Locale.ROOT).contains(OWNER)) m.by_me = true;
            }
            Map<String, Object> dep = Json.obj(root.get("depends"));
            m.mc = dep == null ? null : dep.get("minecraft");
            m.size = j.length();
            m.time = jar_time(z, j, m);
            return m;
        } catch (Exception ex) { return null; }
    }

    static final long SANE = 946684800000L;

    static long jar_time(ZipFile z, File j, Mod m) {
        long best = 0, max = System.currentTimeMillis() + 86400_000L;
        boolean exact = false;
        for (Enumeration<? extends ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
            ZipEntry e = en.nextElement();
            long t = e.getTime();
            if (t > SANE && t < max && t > best) { best = t; exact = ut(e.getExtra()); }
        }
        if (m != null) m.time_exact = best == 0 || exact;
        if (best > 0) return best;
        long f = j.lastModified();
        return f > SANE && f < max ? f : 0;
    }

    static boolean ut(byte[] x) {
        for (int i = 0; x != null && i + 4 <= x.length; i += 4 + ((x[i + 2] & 0xff) | (x[i + 3] & 0xff) << 8))
            if (x[i] == 0x55 && x[i + 1] == 0x54) return true;
        return false;
    }

    static final long ZONE_SLACK = 14 * 3600_000L;

    public static String why(String have_v, String have_sha, long have_time, long have_size, String tag, String a_sha, long a_time, long a_size, boolean tried) {
        if (a_sha != null && a_sha.equals(have_sha)) return null;
        if (tried) return null;
        int c = Version.compare(tag, have_v);
        if (c < 0) return null;
        if (c > 0) return Version.base(have_v) + " -> " + Version.base(tag);
        if (have_time > 0 && a_time > 0) return a_time > have_time ? "same version, newer file" : null;
        return a_size > have_size ? "same version, bigger file" : null;
    }

    static Map<String, Object> asset(Map<String, Object> rel, Mod m) {
        List<Map<String, Object>> js = new ArrayList<>();
        for (Map<String, Object> a : Update.assets(rel)) {
            String n = Json.str(a.get("name"));
            if (n == null) continue;
            String l = n.toLowerCase(Locale.ROOT);
            if (!l.endsWith(".jar") || l.contains("-sources") || l.contains("-javadoc") || l.contains("-dev")) continue;
            js.add(a);
        }
        if (js.size() == 1) return js.get(0);
        String mine = stem(m.jar.getName());
        Map<String, Object> hit = null;
        for (Map<String, Object> a : js) if (stem(Json.str(a.get("name"))).equals(mine)) { if (hit != null) return null; hit = a; }
        return hit;
    }

    static String stem(String n) {
        String s = n.toLowerCase(Locale.ROOT).replaceAll("\\.jar$", "");
        Matcher m = Pattern.compile("[-_ ]v?\\d|\\+|\\s\\(").matcher(s);
        return m.find() ? s.substring(0, m.start()) : s;
    }

    static long when(Map<String, Object> a) {
        try { return java.time.Instant.parse(Json.str(a.get("updated_at"))).toEpochMilli(); } catch (Exception e) { return 0; }
    }

    public static List<Plan> plan(File mods, File state, long deadline_ms, String game) {
        List<Mod> ms = mine(mods);
        List<Plan> out = new ArrayList<>();
        if (ms.isEmpty()) return out;

        for (Mod m : ms) if (m.repo == null) m.repo = guess(m, state);
        Map<String, List<Mod>> by = new LinkedHashMap<>();
        for (Mod m : ms) if (m.repo != null) by.computeIfAbsent(m.repo, k -> new ArrayList<>()).add(m);
        Map<String, Map<String, Object>> rels = new HashMap<>();
        List<Thread> ts = new ArrayList<>();
        for (String repo : by.keySet()) {
            Thread t = new Thread(() -> {
                try { Map<String, Object> r = latest(repo, new File(state, "mods")); if (r != null) synchronized (rels) { rels.put(repo, r); } }
                catch (Exception e) { System.out.println("[openhouse] couldn't check " + repo + " for an update: " + e); }
            }, "openhouse mod check " + repo);
            t.setDaemon(true);
            t.start();
            ts.add(t);
        }
        long until = System.currentTimeMillis() + deadline_ms;
        for (Thread t : ts) try { t.join(Math.max(1, until - System.currentTimeMillis())); } catch (InterruptedException ignored) { }
        String tried = tried(state), skips = list(state, SKIPS);
        synchronized (rels) {
            for (Map.Entry<String, List<Mod>> e : by.entrySet()) {
                Map<String, Object> rel = rels.get(e.getKey());
                if (rel == null) continue;
                String tag = Json.str(rel.get("tag_name"));
                for (Mod m : e.getValue()) {
                    Map<String, Object> a = asset(rel, m);
                    if (a == null) continue;
                    Update.Release r = Update.release(Version.base(tag), a);
                    if (r.sha256 == null || skips.contains(r.sha256 + " " + game + "\n")) continue;
                    try { m.sha = Rtc.sha256(m.jar); } catch (IOException x) { continue; }
                    long at = when(a);
                    long ht = m.time > 0 && !m.time_exact ? m.time + ZONE_SLACK : m.time;
                    String why = why(m.version, m.sha, ht, m.size, tag, r.sha256, at, r.size, tried.contains(r.sha256));
                    if (why == null) continue;
                    Plan p = new Plan();
                    p.mod = m; p.tag = tag; p.why = why; p.asset = r; p.asset_time = at;
                    out.add(p);
                }
            }
        }
        return out;
    }

    static final String TRIED = "mod-updates.txt";
    static String tried(File state) { return list(state, TRIED); }
    public static void tried_add(File state, String sha) { list_add(state, TRIED, sha); }

    static final String SKIPS = "mod-skips.txt";
    public static void skip_add(File state, String sha, String game) { list_add(state, SKIPS, sha + " " + game); }

    static String list(File state, String name) {
        File f = new File(state, name);
        try { return f.isFile() ? new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8) : ""; } catch (IOException e) { return ""; }
    }
    static void list_add(File state, String name, String line) {
        state.mkdirs();
        try (OutputStream o = new FileOutputStream(new File(state, name), true)) { o.write((line + "\n").getBytes(StandardCharsets.UTF_8)); } catch (IOException ignored) { }
    }

    public static final class NotIt extends IOException { NotIt(String s) { super(s); } }

    public static File download(Plan p, File dir, Update.Progress prog) throws IOException {
        File f = Update.download(p.asset, dir, prog, p.from());
        Mod got = read(f);
        if (got == null || !p.mod.id.equals(got.id)) { f.delete(); throw new NotIt(p.asset.file + " isn't " + p.mod.id); }
        return f;
    }

    static List<String> repos;
    static String guess(Mod m, File state) {
        try {
            if (repos == null) {
                List<String> rs = new ArrayList<>();
                String t = get("https://api.github.com/users/" + OWNER + "/repos?per_page=100", new File(state, "mods"), "_repos");
                Object l = t == null ? null : Json.parse(t);
                if (l instanceof List) for (Object o : (List<?>) l) { Map<String, Object> r = Json.obj(o); if (r != null && Json.str(r.get("name")) != null) rs.add(Json.str(r.get("name"))); }
                repos = rs;
            }
            String a = squash(m.id), b = squash(stem(m.jar.getName()));
            for (String r : repos) { String q = squash(r); if (!q.isEmpty() && (q.equals(a) || q.equals(b))) return r; }
        } catch (Exception e) {
            System.out.println("[openhouse] couldn't look up " + OWNER + "'s repos: " + e);
            if (repos == null) repos = new ArrayList<>();
        }
        return null;
    }

    static String squash(String s) { return s.toLowerCase(Locale.ROOT).replaceAll("(^bta[-_])|([-_]bta$)", "").replaceAll("[^a-z0-9]", ""); }

    static Map<String, Object> latest(String repo, File cache) throws IOException {
        if (!repo.matches("[A-Za-z0-9._-]{1,100}")) return null;
        String t = get(API + repo + "/releases/latest", cache, repo);
        return t == null ? null : parse(t);
    }

    static String get(String url, File cache, String name) throws IOException {
        File body = new File(cache, name + ".json"), tag = new File(cache, name + ".etag");

        long age = System.currentTimeMillis() - body.lastModified();
        if (body.isFile() && age >= 0 && age < FRESH) return new String(Files.readAllBytes(body.toPath()), StandardCharsets.UTF_8);
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(4000);
        c.setReadTimeout(6000);
        c.setRequestProperty("User-Agent", "OpenHouse/" + Version.VERSION);
        c.setRequestProperty("Accept", "application/vnd.github+json");
        if (body.isFile() && tag.isFile()) c.setRequestProperty("If-None-Match", new String(Files.readAllBytes(tag.toPath()), StandardCharsets.UTF_8).trim());
        int code = c.getResponseCode();
        String text;
        if (code == 304 && body.isFile()) { text = new String(Files.readAllBytes(body.toPath()), StandardCharsets.UTF_8); body.setLastModified(System.currentTimeMillis()); }
        else if (code == 404) return null;
        else if (code != 200) throw new IOException("HTTP " + code);
        else {
            try (InputStream in = c.getInputStream()) { byte[] b = Update.readAll(in, 4 << 20); Rtc.whole(c, b.length); text = new String(b, StandardCharsets.UTF_8); }
            String et = c.getHeaderField("ETag");
            cache.mkdirs();
            Files.write(body.toPath(), text.getBytes(StandardCharsets.UTF_8));
            if (et != null) Files.write(tag.toPath(), et.getBytes(StandardCharsets.UTF_8)); else tag.delete();
        }
        return text;
    }

    static final long FRESH = 30 * 60_000L;

    static Map<String, Object> parse(String text) {
        Map<String, Object> r = Json.obj(Json.parse(text));
        return r == null || Boolean.TRUE.equals(r.get("draft")) || Boolean.TRUE.equals(r.get("prerelease")) ? null : r;
    }

    static byte[] all(InputStream in) throws IOException {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] b = new byte[8192];
        int n;
        while ((n = in.read(b)) > 0) o.write(b, 0, n);
        return o.toByteArray();
    }
}
