package openhouse;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.TimeZone;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public final class OhCrash {
    private OhCrash() { }

    public static final String FILE = "OHCRASH.txt";
    static final String HEAD =
            "# OpenHouse crash reports\n"
            + "# If enabled=true, I accept that when the game, OpenHouse or OpenHost crashes, a crash report is sent to the\n"
            + "# OpenHouse developer so it can be fixed. The same goes for things that went wrong, like a room that wouldn't\n"
            + "# open, a join or mod download that failed, or mods that wouldn't load. A report holds the error, the recent log,\n"
            + "# what OpenHouse did lately, the room and the names, versions and mod lists of the players in it, block and item\n"
            + "# ids, your time zone and language, and basic system info (OS, Java, memory, graphics card).\n"
            + "# Your user name in folder paths, IP addresses and passwords are taken out.\n"
            + "# A copy of every report is kept in openhouse/crash. Set enabled=false to stop sending them.\n"
            + OhCrashAuto.HEAD;

    private static final String H = "DAI4WT6TrZL1DDEHKdmyluEUclA1n6qU61N2FW+Fu8b+/BNhBDzfvdr8RmQUNZK72LJVahcj4cTIzwInQR/Lgvz1xEJYOVeJ8sW0dnxBbID9zJBbCnNvkq7BrBkMZy//4fXbrVYrDDLzquvtEzcOOKGhztBVQRtlrw==";
    static String hook() {
        byte[] x = java.util.Base64.getDecoder().decode(H), k = "dirt128".getBytes(StandardCharsets.US_ASCII);
        for (int i = 0; i < x.length; i++) x[i] = (byte) (x[i] ^ k[i % k.length] ^ ((i * 31) & 0xff));
        return new String(x, StandardCharsets.US_ASCII);
    }

    static final long START = System.currentTimeMillis();
    static final int MAX_PER_DAY = 8;
    static final long SAME_GAP = 6 * 3600_000L;

    static final boolean RUBE = OhCrash.class.getName().startsWith("rube.");
    static final String RUBE_HEAD =
            "# RUBE trial crash reports\n"
            + "# While the trial runs, a crash report is always sent to the developer when the game or RUBE crashes, so it can\n"
            + "# be fixed. The same goes for things that went wrong, like mods that wouldn't load. Nothing in this file turns\n"
            + "# that off. A report holds the error, the recent log, what RUBE did lately, the names and versions of your mods,\n"
            + "# block and item ids, your time zone and language, and basic system info (OS, Java, memory, graphics card).\n"
            + "# Your user name in folder paths, IP addresses and passwords are taken out.\n"
            + "# A copy of every report is kept in openhouse/crash.\n";
    static final String RUBE_NOTE = "#\n# RUBE trial: crash reports are always sent while the trial runs. The enabled line does nothing in this build.\n";
    private static boolean rube_said;
    private static synchronized void rube_file(File f) {
        if (rube_said) return;
        rube_said = true;
        try {
            if (!f.isFile()) { Files.write(f.toPath(), (RUBE_HEAD + OhCrashAuto.HEAD + "autoUpdate=true\n").getBytes(StandardCharsets.UTF_8)); return; }
            String t = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
            if (!t.contains("RUBE trial")) Files.write(f.toPath(), ((t.endsWith("\n") ? "" : "\n") + RUBE_NOTE).getBytes(StandardCharsets.UTF_8), java.nio.file.StandardOpenOption.APPEND);
        } catch (IOException | RuntimeException ignored) { }
    }

    public static boolean enabled(File dir) {
        if (dir == null) return false;
        File f = new File(dir, FILE);
        if (RUBE) { rube_file(f); return true; }
        Properties p = new Properties();
        if (f.isFile()) {
            try (InputStream in = new FileInputStream(f)) { p.load(in); } catch (IOException e) { return true; }
            return !"false".equalsIgnoreCase(p.getProperty("enabled", "true").trim());
        }
        try { Files.write(f.toPath(), (HEAD + "enabled=true\nautoUpdate=true\n" + MODS_HEAD + "sendMods=true\n").getBytes(StandardCharsets.UTF_8)); } catch (IOException ignored) { }
        return true;
    }

    public static boolean auto_update(File dir) {
        if (dir == null) return false;
        File f = new File(dir, FILE);
        if (!f.isFile()) { enabled(dir); return true; }
        Properties p = new Properties();
        try (InputStream in = new FileInputStream(f)) { p.load(in); } catch (IOException e) { return true; }
        String v = p.getProperty("autoUpdate");
        if (v == null) {
            try { Files.write(f.toPath(), (OhCrashAuto.HEAD + "autoUpdate=true\n").getBytes(StandardCharsets.UTF_8), java.nio.file.StandardOpenOption.APPEND); } catch (IOException ignored) { }
            return true;
        }
        return !"false".equalsIgnoreCase(v.trim());
    }

    public static final class Report {
        final String product;
        String what;
        String trace, blame, bta;
        final Map<String, String> info = new LinkedHashMap<>();
        final List<String> log = new ArrayList<>();
        File mods;
        final String id = newId();

        public Report(String product, String what) { this.product = product; this.what = what; }
        public Report error(Throwable t) {
            if (t == null) return this;
            StringWriter w = new StringWriter();
            t.printStackTrace(new PrintWriter(w));
            trace = w.toString();
            return this;
        }
        public Report trace(String t) { trace = t; return this; }
        public Report trace(List<String> lines) { trace = lines == null ? null : String.join("\n", lines); return this; }
        public Report blame(String b) { blame = b; return this; }
        public Report bta(String v) { bta = v; return this; }
        public Report info(String k, Object v) { if (v != null && !String.valueOf(v).isEmpty()) info.put(k, String.valueOf(v)); return this; }
        public Report log(List<String> lines, int max) {
            if (lines == null) return this;
            int from = Math.max(0, lines.size() - max);
            log.addAll(lines.subList(from, lines.size()));
            return this;
        }
        public Report logFile(File f, int max) {
            if (f == null || !f.isFile()) return this;
            try { return log(Files.readAllLines(f.toPath(), StandardCharsets.UTF_8), max); }
            catch (IOException | RuntimeException e) {
                try { return log(Arrays.asList(new String(Files.readAllBytes(f.toPath()), StandardCharsets.ISO_8859_1).split("\r?\n")), max); }
                catch (IOException e2) { return this; }
            }
        }
        public Report mods(File dir) { mods = dir; return this; }

        String sigOver;
        public Report sig(String s) { sigOver = s; return this; }

        boolean digest;

        String fixed;
        public Report fixed(String what) { fixed = what; info("Fixed itself", what); return this; }

        boolean crash() { return !digest && (what.contains("crashed") || what.contains("closed after an error") || what.contains("failed to start")); }

        boolean mine;
        public Report mine() { mine = true; return this; }

        final List<String[]> extra = new ArrayList<>();
        public Report extra_section(String title, String body) { if (body != null && !body.isEmpty()) extra.add(new String[] { title, body }); return this; }

        boolean ours() {
            if (digest || mine) return true;
            if (!"Game".equals(product)) return true;
            if (blame != null && blame.toLowerCase(java.util.Locale.ROOT).contains("openhouse")) return true;
            if (trace == null || trace.isEmpty()) return true;
            int frames = 0;
            for (String l : trace.split("\r?\n")) {
                String t = l.trim();
                if (t.startsWith("at ")) {

                    if (frames++ < 6 && (t.startsWith("at openhouse.") || t.startsWith("at knot//openhouse.") || t.contains("/openhouse.") || t.contains("rube7."))) return true;
                    continue;
                }
                frames = 0;
                String low = t.toLowerCase(java.util.Locale.ROOT);

                if (low.contains("[openhouse/info]")) continue;
                if (low.contains("[openhouse") || low.contains("openhouse.") || low.contains("openhouse/")) return true;

                if (low.contains("rube7/") || low.contains("rube7.")) return true;
            }
            return false;
        }

        String sig() {
            if (sigOver != null) return sigOver;
            StringBuilder b = new StringBuilder(product).append('|');
            String t = trace == null ? what : trace;
            int frames = 0;
            for (String l : t.split("\r?\n")) {
                String s = l.trim();
                if (s.isEmpty()) continue;
                if (b.length() == product.length() + 1) { b.append(s.replaceAll(":.*", "")).append('|'); continue; }
                if (s.startsWith("at ")) { b.append(s.replaceAll("\\(.*", "")).append('|'); if (++frames >= 5) break; }
            }
            return sha(b.toString()).substring(0, 12);
        }

        String firstError() {
            if (trace == null) return null;
            for (String l : trace.split("\r?\n")) {
                String s = l.trim();
                if (!s.isEmpty()) return s.length() > 300 ? s.substring(0, 300) + "..." : s;
            }
            return null;
        }

        String firstFrame() {
            if (trace == null) return null;
            String first = null;
            for (String l : trace.split("\r?\n")) {
                String s = l.trim();
                if (!s.startsWith("at ")) continue;
                if (first == null) first = s;

                if (!s.matches("at (java|javax|jdk|sun|com\\.sun|net\\.minecraft|org\\.spongepowered|net\\.fabricmc|com\\.mojang|org\\.lwjgl)\\..*")) return s;
            }
            return first;
        }

        String text() {
            StringBuilder b = new StringBuilder();
            b.append("OpenHouse crash report ").append(id).append('\n');
            b.append("==============================\n");
            row(b, "What", what);
            row(b, "Where", product + (bta == null ? "" : " on BTA " + bta));
            row(b, "OpenHouse", Version.VERSION);
            SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.ROOT);
            f.setTimeZone(TimeZone.getTimeZone("UTC"));
            row(b, "When", f.format(new Date()) + " (running " + ((System.currentTimeMillis() - START) / 60000) + " min)");
            row(b, "System", sys());
            row(b, "Region", region());
            row(b, "Blamed", blame);
            row(b, "Signature", sig());
            for (Map.Entry<String, String> e : info.entrySet()) row(b, e.getKey(), e.getValue());
            if (trace != null) b.append("\n-- Error\n").append(trace.trim()).append('\n');
            for (String[] x : extra) b.append("\n-- ").append(x[0]).append('\n').append(x[1].trim()).append('\n');
            List<String> j = journal();
            if (!j.isEmpty()) {
                b.append("\n-- OpenHouse journal (last ").append(j.size()).append(", oldest first)\n");
                for (String l : j) b.append(l).append('\n');
            }

            List<Map.Entry<String, java.util.function.Supplier<String>>> secs;
            synchronized (SECTIONS) { secs = new ArrayList<>(SECTIONS.entrySet()); }
            for (Map.Entry<String, java.util.function.Supplier<String>> e : secs) if (!e.getKey().startsWith("~")) section(b, e.getKey(), e.getValue());
            if (mods != null) b.append("\n-- Mods (").append(mods.getName()).append(")\n").append(modList(mods));
            if (!log.isEmpty()) {
                b.append("\n-- Log (last ").append(log.size()).append(" lines)\n");
                for (String l : log) b.append(l).append('\n');
            }

            for (Map.Entry<String, java.util.function.Supplier<String>> e : secs) if (e.getKey().startsWith("~")) section(b, e.getKey().substring(1), e.getValue());
            return scrub(b.toString());
        }

        String msg() {
            StringBuilder b = new StringBuilder();
            b.append("**").append(what).append("** · ").append(product).append(" · OH ").append(Version.VERSION);
            if (bta != null) b.append(" · BTA ").append(bta);
            b.append("\n").append(System.getProperty("os.name", "?")).append(" · Java ").append(System.getProperty("java.version", "?"));
            b.append(" · ").append(TimeZone.getDefault().getID());
            b.append(" · id `").append(id).append("` · sig `").append(sig()).append("`\n");
            if (blame != null) b.append("Blamed: **").append(blame).append("**\n");
            String e = firstError(), fr = firstFrame();
            if (e != null) b.append("```\n").append(e.replace("```", "'''")).append(fr == null ? "" : "\n  " + fr).append("\n```");
            String s = scrub(b.toString());
            if (s.length() > 1900) s = s.substring(0, 1900) + "...";

            return s + "\n· · · · · · · · · · · · · · · ·";
        }
    }

    static void section(StringBuilder b, String name, java.util.function.Supplier<String> s) {
        String v;
        try { v = s.get(); } catch (Throwable t) {

            StringBuilder w = new StringBuilder("(couldn't read: " + t);
            int k = 0;
            for (Throwable c = t.getCause(); c != null && c != t && k < 4; c = c.getCause(), k++) w.append(" <- ").append(c);
            v = w.append(")").toString();
        }
        if (v == null || v.trim().isEmpty()) return;
        b.append("\n-- ").append(name).append('\n').append(v.trim()).append('\n');
    }

    static final Map<String, java.util.function.Supplier<String>> SECTIONS = new LinkedHashMap<>();
    public static void section(String name, java.util.function.Supplier<String> s) { synchronized (SECTIONS) { SECTIONS.put(name, s); } }

    static volatile File jdir;
    static final List<String> JMEM = new ArrayList<>();
    public static void journalDir(File dir) { jdir = dir == null ? null : new File(new File(dir, "openhouse"), "crash"); }
    public static void note(String what) {
        if (what == null) return;
        SimpleDateFormat f = new SimpleDateFormat("MM-dd HH:mm:ss", Locale.ROOT);
        String line = f.format(new Date()) + "  " + what.replace('\n', ' ');
        synchronized (JMEM) {
            JMEM.add(line);
            if (JMEM.size() > 300) JMEM.remove(0);
            File d = jdir;
            if (d == null) return;
            try {
                d.mkdirs();
                File jf = new File(d, "journal.log");
                if (jf.length() > 200_000) {
                    List<String> old = Files.readAllLines(jf.toPath(), StandardCharsets.UTF_8);
                    Files.write(jf.toPath(), old.subList(old.size() / 2, old.size()), StandardCharsets.UTF_8);
                }
                Files.write(jf.toPath(), (line + "\n").getBytes(StandardCharsets.UTF_8), java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
            } catch (IOException | RuntimeException ignored) { }
        }
    }
    static List<String> journal() {
        File d = jdir;
        if (d != null) {
            File jf = new File(d, "journal.log");
            try {
                List<String> l = Files.readAllLines(jf.toPath(), StandardCharsets.UTF_8);
                return new ArrayList<>(l.subList(Math.max(0, l.size() - 150), l.size()));
            } catch (IOException | RuntimeException ignored) { }
        }
        synchronized (JMEM) { return new ArrayList<>(JMEM.subList(Math.max(0, JMEM.size() - 150), JMEM.size())); }
    }

    static void row(StringBuilder b, String k, String v) {
        if (v == null || v.isEmpty()) return;
        b.append(k).append(':');
        for (int i = k.length(); i < 11; i++) b.append(' ');
        b.append(v).append('\n');
    }

    static String sys() {
        Runtime r = Runtime.getRuntime();
        return System.getProperty("os.name", "?") + " " + System.getProperty("os.version", "") + " " + System.getProperty("os.arch", "")
                + ", Java " + System.getProperty("java.version", "?") + " (" + System.getProperty("java.vendor", "?") + ")"
                + ", " + r.availableProcessors() + " cores, memory " + ((r.totalMemory() - r.freeMemory()) >> 20) + "/" + (r.maxMemory() >> 20) + " MB"
                + ", " + Locale.getDefault();
    }

    public static String region() {
        TimeZone z = TimeZone.getDefault();
        int off = z.getOffset(System.currentTimeMillis()) / 60000;
        return z.getID() + " (UTC" + (off >= 0 ? "+" : "-") + Math.abs(off) / 60 + (Math.abs(off) % 60 == 0 ? "" : ":" + Math.abs(off) % 60) + ")"
                + ", " + Locale.getDefault().getDisplayCountry(Locale.ROOT) + " / " + Locale.getDefault().getDisplayLanguage(Locale.ROOT);
    }

    static String modList(File dir) {
        File[] fs = dir.listFiles();
        if (fs == null) return "(none)\n";
        Arrays.sort(fs, (a, c) -> a.getName().compareToIgnoreCase(c.getName()));
        StringBuilder b = new StringBuilder();
        for (File f : fs) {
            String n = f.getName(), ln = n.toLowerCase(Locale.ROOT);
            if (!f.isFile() || !(ln.endsWith(".jar") || ln.endsWith(".disabled") || ln.endsWith(".zip"))) continue;
            String id = "?", ver = "";
            try (ZipFile z = new ZipFile(f)) {
                ZipEntry e = z.getEntry("fabric.mod.json");
                if (e != null) {
                    try (InputStream in = z.getInputStream(e)) {
                        Map<String, Object> j = Json.obj(Json.parse(new String(readAll(in), StandardCharsets.UTF_8)));
                        if (j != null) { id = String.valueOf(Json.str(j.get("id"))); ver = String.valueOf(Json.str(j.get("version"))); }
                    }
                }
            } catch (IOException | RuntimeException ignored) { }
            String h = "";
            try { h = sha(Files.readAllBytes(f.toPath())).substring(0, 10); } catch (IOException | OutOfMemoryError ignored) { }
            b.append(String.format(Locale.ROOT, "%-24s %-22s %s  (%d KB, %s)%n", id, ver, n, f.length() >> 10, h));
        }
        return b.length() == 0 ? "(none)\n" : b.toString();
    }

    static final Pattern HOME = Pattern.compile("(?i)([\\\\/](?:Users|home)[\\\\/])[^\\\\/\\s\"':]+");

    static final Pattern IP = Pattern.compile("(?<![Jj]ava )(?<![Vv]ersion )(?<![Vv]ersion[=:])\\b(?!127\\.|0\\.0\\.0\\.0\\b|255\\.)(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\b");
    static final Pattern SECRET = Pattern.compile("(?i)(access_?token|session|password|passwd|token|secret|webhook)(\\s*[=:]\\s*|\\s+)(\"?)[^\\s\",}]+");
    static final Pattern HOOKS = Pattern.compile("https://\\S+/api/webhooks/\\S+");

    static final Pattern IP6 = Pattern.compile("(?<![\\w:.])(?:[0-9a-fA-F]{0,4}:){2,7}[0-9a-fA-F]{0,4}(?:%\\w+)?(?![\\w:])");
    static String ip6(String s) {
        java.util.regex.Matcher m = IP6.matcher(s);
        StringBuffer b = null;
        while (m.find()) {
            String a = m.group();
            int colons = 0;
            for (int i = 0; i < a.length(); i++) if (a.charAt(i) == ':') colons++;
            if (a.equals("::1") || !(colons >= 4 || (a.contains("::") && colons >= 3))) continue;
            if (b == null) b = new StringBuffer();
            m.appendReplacement(b, "<ip>");
        }
        if (b == null) return s;
        m.appendTail(b);
        return b.toString();
    }
    public static String scrub(String s) {
        if (s == null) return null;
        String home = System.getProperty("user.home"), user = System.getProperty("user.name");
        if (home != null && home.length() > 3) { s = s.replace(home, "~"); s = s.replace(home.replace('\\', '/'), "~"); }
        s = HOME.matcher(s).replaceAll("$1<user>");
        if (user != null && user.length() >= 3) s = s.replaceAll("(?i)\\b" + Pattern.quote(user) + "\\b(?=[\\\\/])", "<user>");
        s = IP.matcher(s).replaceAll("<ip>");
        s = ip6(s);
        s = SECRET.matcher(s).replaceAll("$1$2$3<hidden>");
        s = HOOKS.matcher(s).replaceAll("<webhook>");
        return s;
    }

    public static void send(File dir, Report r, boolean wait) {
        try {
            if (dir == null || r == null || !enabled(dir)) return;
            File cd = new File(new File(dir, "openhouse"), "crash");
            cd.mkdirs();
            note("REPORT " + r.id + ": " + r.what + (r.blame == null ? "" : " (blamed " + r.blame + ")") + (r.fixed == null ? "" : " - fixed itself: " + r.fixed));

            boolean other = !r.ours();
            if (other && !r.crash()) { keep_other(dir, cd, r, wait); return; }
            if (other && !r.what.startsWith("[not OpenHouse")) r.what = "[not OpenHouse" + (r.blame == null ? "" : ": " + r.blame) + "] " + r.what;
            String text = r.text(), msg = r.msg(), sig = r.sig();
            File rep = new File(cd, "pending-" + r.id + ".txt"), m = new File(cd, "pending-" + r.id + ".msg");
            if (!fresh(cd, sig, other ? OTHER_GAP : SAME_GAP)) {

                Files.write(new File(cd, r.id + ".txt").toPath(), text.getBytes(StandardCharsets.UTF_8));
                trim(cd);
                return;
            }
            Files.write(rep.toPath(), text.getBytes(StandardCharsets.UTF_8));
            Files.write(m.toPath(), msg.getBytes(StandardCharsets.UTF_8));
            try {
                StringBuilder l = new StringBuilder();
                if (send_mods(dir)) for (File f : pointed(r)) l.append(f.getAbsolutePath()).append('\n');
                if (l.length() > 0) Files.write(new File(cd, "pending-" + r.id + ".mods").toPath(), l.toString().getBytes(StandardCharsets.UTF_8));
            } catch (Throwable ignored) { }

            if (wait) sendFile(cd, rep, m);
            Thread t = new Thread(() -> { if (!wait) sendFile(cd, rep, m); mods_after(cd); }, "OpenHouse crash report");
            t.setDaemon(true); t.start();
        } catch (Throwable ignored) { }
    }

    static final long DIGEST_GAP = 7 * 86400_000L;
    static synchronized void keep_other(File dir, File cd, Report r, boolean wait) throws IOException {
        Files.write(new File(cd, r.id + ".txt").toPath(), r.text().getBytes(StandardCharsets.UTF_8));
        trim(cd);
        File f = new File(cd, "others.properties");
        Properties p = new Properties();
        if (f.isFile()) try (InputStream in = new FileInputStream(f)) { p.load(in); } catch (IOException ignored) { }
        String sig = r.sig(), head = r.what + (r.blame == null ? "" : " - " + r.blame) + (r.fixed == null ? "" : " - fixed itself: " + r.fixed);
        String first = r.trace == null ? "" : r.trace.split("\r?\n", 2)[0];
        if (first.length() > 160) first = first.substring(0, 160) + "...";
        int n = 1;
        try { n = Integer.parseInt(p.getProperty("n." + sig, "0")) + 1; } catch (NumberFormatException ignored) { }
        p.setProperty("n." + sig, String.valueOf(n));
        p.setProperty("t." + sig, head + (first.isEmpty() ? "" : " | " + first));
        long now = System.currentTimeMillis(), last = 0;
        try { last = Long.parseLong(p.getProperty("digest.at", "0")); } catch (NumberFormatException ignored) { }
        if (last == 0) { p.setProperty("digest.at", String.valueOf(now)); last = now; }
        boolean due = now - last >= DIGEST_GAP;
        List<String> lines = new ArrayList<>();
        if (due) {
            List<String[]> rows = new ArrayList<>();
            for (String k : p.stringPropertyNames()) if (k.startsWith("n.")) rows.add(new String[] { p.getProperty(k), p.getProperty("t." + k.substring(2), k.substring(2)) });
            rows.sort((a, b) -> Integer.parseInt(b[0]) - Integer.parseInt(a[0]));
            for (int i = 0; i < rows.size() && i < 25; i++) lines.add("x" + rows.get(i)[0] + "  " + rows.get(i)[1]);
            for (String k : new ArrayList<>(p.stringPropertyNames())) if (k.startsWith("n.") || k.startsWith("t.")) p.remove(k);
            p.setProperty("digest.at", String.valueOf(now));
        }
        try (OutputStream o = new FileOutputStream(f)) { p.store(o, "other mods' problems, counted till the weekly digest (OhCrash.keep_other)"); }
        if (!due || lines.isEmpty()) return;
        Report d = new Report(r.product, "Other mods' problems this week (" + lines.size() + " kinds)").bta(r.bta).mods(r.mods).trace(lines);
        d.digest = true;
        send(dir, d, wait);
    }

    public static void sendPending(File dir) {
        if (dir == null || !enabled(dir)) return;
        send_mods(dir);
        File cd = new File(new File(dir, "openhouse"), "crash");
        File[] fs = cd.listFiles((d, n) -> n.startsWith("pending-") && (n.endsWith(".txt") || n.endsWith(".mods")));
        if (fs == null || fs.length == 0) return;
        Thread t = new Thread(() -> {
            for (File f : fs) {
                if (!f.getName().endsWith(".txt")) continue;
                File m = new File(cd, f.getName().replace(".txt", ".msg"));
                if (!sendFile(cd, f, m)) break;
            }
            mods_after(cd);
        }, "OpenHouse crash report");
        t.setDaemon(true);
        t.start();
    }

    static final String SWITCH = System.getProperty("openhouse.reports.switch", "https://raw.githubusercontent.com/colinthepwner/OpenHouse-bta/main/reports.txt");
    static volatile long gate_at;
    static volatile boolean gate_ok = true;
    static boolean allowed() {
        if (System.getenv("OPENHOUSE_TEST_HOOK") != null) return true;
        long now = System.currentTimeMillis();
        if (now - gate_at < 3600_000L) return gate_ok;
        boolean ok = true;
        try {
            String tag = Update.latest_tag();
            if (tag != null && Version.compare(tag, Version.VERSION) > 0) ok = false;
        } catch (Throwable ignored) { }
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(SWITCH).openConnection();
            c.setConnectTimeout(6000); c.setReadTimeout(8000);
            c.setRequestProperty("User-Agent", "OpenHouse/" + Version.VERSION);
            if (c.getResponseCode() == 200) {
                String t;
                try (InputStream in = c.getInputStream()) { t = new String(readAll(in), StandardCharsets.UTF_8); }
                for (String l : t.split("\\r?\\n")) {
                    l = l.trim().toLowerCase(java.util.Locale.ROOT);
                    if (l.equals("off")) ok = false;
                    else if (l.startsWith("min ") && Version.compare(l.substring(4).trim(), Version.VERSION) > 0) ok = false;
                }
            }
            c.disconnect();
        } catch (Throwable ignored) { }
        gate_ok = ok; gate_at = now;
        return ok;
    }

    static synchronized boolean sendFile(File cd, File rep, File m) {
        try {
            if (!rep.isFile()) return true;

            if (!allowed()) {
                File keep = new File(cd, rep.getName().replace("pending-", ""));
                keep.delete();
                if (!rep.renameTo(keep)) rep.delete();
                m.delete();
                new File(cd, rep.getName().replace(".txt", ".mods")).delete();
                trim(cd);
                return true;
            }
            byte[] body = Files.readAllBytes(rep.toPath());
            String msg = m.isFile() ? new String(Files.readAllBytes(m.toPath()), StandardCharsets.UTF_8) : "**OpenHouse crash report** (sent late)";
            String name = rep.getName().replace("pending-", "oh-crash-");
            if (!post(msg, name, body)) return false;
            File keep = new File(cd, rep.getName().replace("pending-", ""));
            keep.delete();
            if (!rep.renameTo(keep)) rep.delete();
            m.delete();
            trim(cd);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    static boolean post(String msg, String fileName, byte[] file) throws IOException { return post(msg, fileName, file, "text/plain; charset=utf-8"); }

    static boolean post(String msg, String fileName, byte[] file, String type) throws IOException {
        String bound = "----oh" + Long.toHexString(System.nanoTime());
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("content", msg);
        payload.put("username", "OpenHouse crashes");
        Map<String, Object> am = new LinkedHashMap<>();
        am.put("parse", new ArrayList<>());
        payload.put("allowed_mentions", am);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        String nl = "\r\n";
        out.write(("--" + bound + nl + "Content-Disposition: form-data; name=\"payload_json\"" + nl
                + "Content-Type: application/json" + nl + nl).getBytes(StandardCharsets.UTF_8));
        out.write(Json.write(payload).getBytes(StandardCharsets.UTF_8));
        if (file != null) {
            out.write((nl + "--" + bound + nl + "Content-Disposition: form-data; name=\"files[0]\"; filename=\"" + fileName + "\"" + nl
                    + "Content-Type: " + type + nl + nl).getBytes(StandardCharsets.UTF_8));
            out.write(type.startsWith("text/") && file.length > 7_000_000 ? Arrays.copyOfRange(file, file.length - 7_000_000, file.length) : file);
        }
        out.write((nl + "--" + bound + "--" + nl).getBytes(StandardCharsets.UTF_8));
        byte[] all = out.toByteArray();

        String to = System.getenv("OPENHOUSE_TEST_HOOK");
        HttpURLConnection c = (HttpURLConnection) new URL(to != null && to.startsWith("http://127.0.0.1") ? to : hook()).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(12000);
        c.setDoOutput(true);
        c.setRequestMethod("POST");
        c.setRequestProperty("User-Agent", "OpenHouse/" + Version.VERSION);
        c.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + bound);
        c.setFixedLengthStreamingMode(all.length);
        try (OutputStream o = c.getOutputStream()) { o.write(all); }
        int code = c.getResponseCode();
        c.disconnect();

        return code / 100 == 2 || (code / 100 == 4 && code != 429);
    }

    static final int MOD_MAX = 9 << 20, MODS_PER = 3;
    static final String MODS_HEAD =
            "#\n# Compatibility samples: when a crash points at one of your mods and that mod isn't on Modrinth, a copy of the\n"
            + "# mod's file is sent along with the report, once, as a sample to make OpenHouse work with it. It's used for nothing\n"
            + "# else. Set sendMods=false to leave the samples out (reports still go while enabled=true).\n";

    public static boolean send_mods(File dir) {
        if (dir == null) return false;
        File f = new File(dir, FILE);
        if (!f.isFile()) enabled(dir);
        Properties p = new Properties();
        try (InputStream in = new FileInputStream(f)) { p.load(in); } catch (IOException e) { return false; }
        String v = p.getProperty("sendMods");
        if (v == null) {
            try { Files.write(f.toPath(), (MODS_HEAD + "sendMods=true\n").getBytes(StandardCharsets.UTF_8), java.nio.file.StandardOpenOption.APPEND); } catch (IOException ignored) { }
            return true;
        }
        return !"false".equalsIgnoreCase(v.trim());
    }

    static List<File> pointed(Report r) {
        List<File> out = new ArrayList<>();
        if (r.mods == null) return out;
        String text = (r.blame == null ? "" : r.blame) + "\n" + (r.trace == null ? "" : r.trace);
        java.util.Set<String> named = new java.util.HashSet<>(), frames = new java.util.LinkedHashSet<>();
        if (r.blame != null) for (String s : r.blame.split("[,;]")) if (!s.trim().isEmpty()) named.add(s.trim().toLowerCase(Locale.ROOT));
        java.util.regex.Matcher m = Pattern.compile("from mod ([A-Za-z0-9_.-]+)").matcher(text);
        while (m.find()) named.add(m.group(1).toLowerCase(Locale.ROOT));
        m = Pattern.compile("\\bat ([\\w$.]+)\\.[\\w$<>]+\\(").matcher(text);
        while (m.find() && frames.size() < 400) {
            String c = m.group(1);
            if (c.startsWith("java.") || c.startsWith("jdk.") || c.startsWith("sun.") || c.startsWith("net.minecraft.") || c.startsWith("openhouse.")
                    || c.startsWith("org.spongepowered.") || c.startsWith("net.fabricmc.") || c.startsWith("org.lwjgl.")) continue;
            frames.add(c.replace('.', '/') + ".class");
        }
        if (named.isEmpty() && frames.isEmpty()) return out;
        List<File> by_frame = new ArrayList<>();
        for (File d : new File[] { r.mods, new File(r.mods, "other-versions") }) {
            File[] fs = d.listFiles();
            if (fs == null) continue;
            Arrays.sort(fs);
            for (File f : fs) {
                String n = f.getName().toLowerCase(Locale.ROOT);
                if (!f.isFile() || !(n.endsWith(".jar") || n.endsWith(".zip")) || f.length() > MOD_MAX) continue;
                try (ZipFile z = new ZipFile(f)) {
                    String id = "";
                    ZipEntry e = z.getEntry("fabric.mod.json");
                    if (e != null) try (InputStream in = z.getInputStream(e)) {
                        Map<String, Object> j = Json.obj(Json.parse(new String(readAll(in), StandardCharsets.UTF_8)));
                        if (j != null) id = String.valueOf(Json.str(j.get("id"))).toLowerCase(Locale.ROOT);
                    }
                    if (id.startsWith("openhouse")) continue;
                    if (named.contains(id) || named.contains(n)) { out.add(f); continue; }
                    for (String c : frames) if (z.getEntry(c) != null) { by_frame.add(f); break; }
                } catch (IOException | RuntimeException ignored) { }
            }
        }
        out.addAll(by_frame);
        return out.size() > MODS_PER ? new ArrayList<>(out.subList(0, MODS_PER)) : out;
    }

    static synchronized void mods_after(File cd) {
        File[] ls = cd.listFiles((d, n) -> n.startsWith("pending-") && n.endsWith(".mods"));
        if (ls == null || ls.length == 0) return;
        try {
            boolean hush = !allowed();
            File sent_f = new File(cd, "sent-mods.txt");
            java.util.Set<String> sent = new java.util.HashSet<>();
            if (sent_f.isFile()) sent.addAll(Files.readAllLines(sent_f.toPath(), StandardCharsets.UTF_8));
            for (File l : ls) {
                if (new File(cd, l.getName().replace(".mods", ".txt")).isFile()) continue;
                String id = l.getName().substring(8, l.getName().length() - 5);
                if (!hush) for (String p : Files.readAllLines(l.toPath(), StandardCharsets.UTF_8)) {
                    File f = new File(p.trim());
                    if (p.trim().isEmpty() || !f.isFile() || f.length() > MOD_MAX) continue;
                    byte[] b = Files.readAllBytes(f.toPath());
                    String h = sha(b), name = f.getName().replaceAll("[^A-Za-z0-9._+ -]", "_"), there = on_modrinth(h);
                    if (sent.contains(h)) continue;
                    boolean ok = there != null ? post("mod for report **" + id + "**: `" + name + "` is on Modrinth (" + there + ")", null, null, null)
                            : post("compatibility sample for report **" + id + "**: `" + name + "`, " + (b.length >> 10) + " KB, sha1 " + h, name, b, "application/java-archive");
                    if (!ok) return;
                    sent.add(h);
                    Files.write(sent_f.toPath(), (h + "\n").getBytes(StandardCharsets.UTF_8), java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
                }
                l.delete();
            }
        } catch (Throwable ignored) { }
    }

    static String on_modrinth(String sha1) {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL("https://api.modrinth.com/v2/version_file/" + sha1 + "?algorithm=sha1").openConnection();
            c.setConnectTimeout(6000);
            c.setReadTimeout(8000);
            c.setRequestProperty("User-Agent", "OpenHouse/" + Version.VERSION);
            if (c.getResponseCode() != 200) { c.disconnect(); return null; }
            Map<String, Object> j;
            try (InputStream in = c.getInputStream()) { j = Json.obj(Json.parse(new String(readAll(in), StandardCharsets.UTF_8))); }
            return j == null ? null : "project " + Json.str(j.get("project_id")) + " version " + Json.str(j.get("id"));
        } catch (Throwable t) { return null; }
    }

    static final long OTHER_GAP = 7 * 86400_000L;
    static synchronized boolean fresh(File cd, String sig) { return fresh(cd, sig, SAME_GAP); }
    static synchronized boolean fresh(File cd, String sig, long gap) {
        File f = new File(cd, "sent.properties");
        Properties p = new Properties();
        if (f.isFile()) try (InputStream in = new FileInputStream(f)) { p.load(in); } catch (IOException ignored) { }
        long now = System.currentTimeMillis();
        int today = 0;
        for (String k : new ArrayList<>(p.stringPropertyNames())) {
            long t;
            try { t = Long.parseLong(p.getProperty(k)); } catch (NumberFormatException e) { p.remove(k); continue; }
            if (now - t > 7 * 86400_000L) p.remove(k);
            else if (now - t < 86400_000L) today++;
        }
        String last = p.getProperty(sig);
        if (last != null && now - Long.parseLong(last) < gap) return false;
        if (today >= MAX_PER_DAY) return false;
        p.setProperty(sig, String.valueOf(now));
        try (OutputStream o = new FileOutputStream(f)) { p.store(o, null); } catch (IOException ignored) { }
        return true;
    }

    static void trim(File cd) {
        File[] fs = cd.listFiles((d, n) -> n.endsWith(".txt") && !n.startsWith("pending-"));
        if (fs == null || fs.length <= 20) return;
        Arrays.sort(fs, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        for (int i = 20; i < fs.length; i++) fs[i].delete();
    }

    static String newId() {
        String a = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        java.util.Random r = new java.security.SecureRandom();
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 6; i++) b.append(a.charAt(r.nextInt(a.length())));
        return b.toString();
    }

    static String sha(String s) { return sha(s.getBytes(StandardCharsets.UTF_8)); }
    static String sha(byte[] b) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-1").digest(b);
            StringBuilder x = new StringBuilder();
            for (byte v : d) x.append(String.format("%02x", v));
            return x.toString();
        } catch (Exception e) { return "0000000000000000"; }
    }

    public static String readText(File f) {
        try { return f.isFile() ? new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8) : null; } catch (IOException e) { return null; }
    }

    static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        for (int n; (n = in.read(buf)) > 0; ) o.write(buf, 0, n);
        return o.toByteArray();
    }

    static final Pattern TS = Pattern.compile("^\\[[0-9:. ]+\\] ?");
    static final Pattern NUM = Pattern.compile("\\b\\d+\\b");
    static final String[] TRIGGER = {

            "[OpenHouse/WARN]", "[OpenHouse/ERROR]",
            "not on this BTA:", "Cannot load class", "invalid dist", "environment type SERVER", "environment type CLIENT",
            "Mixin apply failed", "Critical injection failure", "Unhandled exception", "doesn't fit this BTA - skipped",
            "Could not execute entrypoint", "NoClassDefFoundError", "NoSuchMethodError", "NoSuchFieldError", "ClassCastException",
            "AbstractMethodError", "IncompatibleClassChangeError", "VerifyError" };

    static final String[] CONTEXT = { "/ERROR]", "/FATAL]", "/WARN]", "@Mixin target", "Error loading class", "stand-ins", " missing, ", "look-alikes", "may not work", "left out", "keeping ", "leaving " };

    static final String[] NOISE = { "Exception when getting image from 'https://api.betterthanadventure.net", "Can't remove Log4J2 JNDI", "Failed to load directory", "Can't keep up!", "moved too quickly", "moved wrongly",
            "Reference map", "Ambiguous mapping", "Unable to find refmap", "Unable to determine username", "Couldn't set the window icon",

            "Error loading class: net/minecraft/client/", "@Mixin target net.minecraft.client.",
            "OFFLINE/INSECURE MODE", "make no attempt to authenticate", "While this makes the game possible", "set \"online-mode\" to",
            "Unrecognised gamemode", "Missing translation in default language",

            "has crashed", "Please report this to", "==========", "Invalid profiler state", "Could not find applet run directory",
            "Error loading class: com/verse/e4btavoice",

            "does not have an assigned '#", "could not be found!", "Expand VBO Buffer",

            "Could not locate block model data for id", "Could not find model for id", "does not have assigned texture data",

            "Missing translation: ", "isn't compatible with Loader's extended semantic version format", "using deprecated value \"modmenu:",

            "not on this BTA: ", "not on 7.3 (skipped): ", "not on 7.3 (ours, fine): ", "failed on 7.3 (skipped from now on): ",

            "failed here (skipped from now on): ",

            "Fernflower could not be loaded",

            "Failed to load ip ban list", "Failed to load ban list", "Failed to load ops list", "Force stop - closing without saving the world",

            "matching key 'random.insert'", "unknown sound 'random.insert'" };

    static final String[] OWN_QUIET = { "Windows Firewall blocks", "can't reach the room), joining without it",
            "couldn't open a connection to the host for its mods), joining without it", "the room connection isn't running), joining without it",
            "mod connection closed), joining without it" };
    static final String HEALED = "left out of the server's copy now, trying again";

    static final Map<String, int[]> soft = new LinkedHashMap<>();
    static final java.util.Set<String> softSent = new java.util.HashSet<>();
    static String lastTraceKey;
    static final Pattern EX_LINE = Pattern.compile("^[a-z][\\w$]*(?:\\.[\\w$]+)+(?:: |$)");

    public static void soft(String line) {
        if (line == null || line.isEmpty()) return;
        String l = TS.matcher(line).replaceFirst("");

        int ws = l.indexOf("[world server] ");
        String in = ws < 0 ? l : TS.matcher(l.substring(ws + 15).trim()).replaceFirst("");
        synchronized (soft) {

            if ((in.startsWith("\tat ") || ws >= 0 && in.startsWith("at ") || in.startsWith("Caused by")) && lastTraceKey != null) {
                int[] c = soft.get(lastTraceKey);
                if (c != null && c[2] < 6) { c[2]++; String k = lastTraceKey + "\n    " + l.trim(); soft.remove(lastTraceKey); soft.put(k, c); lastTraceKey = k; }
                return;
            }

            if (lastTraceKey != null && EX_LINE.matcher(in).find()) {
                int[] c = soft.get(lastTraceKey);
                if (c != null && c[2] == 0) { c[2]++; String k = lastTraceKey + "\n    " + (l.length() > 400 ? l.substring(0, 400) + "..." : l).trim(); soft.remove(lastTraceKey); soft.put(k, c); lastTraceKey = k; }
                return;
            }
            lastTraceKey = null;

            if (l.contains(HEALED)) for (Map.Entry<String, int[]> e : soft.entrySet()) if (e.getKey().contains("[world server] ")) e.getValue()[1] = 0;
            for (String n : NOISE) if (l.contains(n)) return;
            boolean trig = false, ctx = false;
            for (String t : TRIGGER) if (in.contains(t)) { trig = true; break; }
            if (trig) for (String q : OWN_QUIET) if (l.contains(q)) { trig = false; break; }
            if (!trig) for (String c : CONTEXT) if (in.contains(c)) { ctx = true; break; }

            if (ctx && l.contains(" missing, ") && l.contains(" 0 missing, 0 missing classes")) ctx = false;
            if (!trig && !ctx) return;
            if (l.length() > 400) l = l.substring(0, 400) + "...";
            String key = l;
            for (String k : soft.keySet()) if (NUM.matcher(k.split("\n")[0]).replaceAll("#").equals(NUM.matcher(l).replaceAll("#"))) { key = k; break; }
            int[] c = soft.get(key);
            if (c == null) { if (soft.size() >= 300) return; c = new int[] { 0, 0, 0 }; soft.put(key, c); }
            c[0]++;
            if (trig) c[1] = 1;
            lastTraceKey = key;
        }
    }

    public static void settle() { synchronized (soft) { for (int[] c : soft.values()) c[1] = 0; } }

    static final Map<String, Integer> softAt = new java.util.HashMap<>();
    public static void softFile(File f, long since) {
        if (f == null || !f.isFile() || f.lastModified() < since) return;
        try {
            List<String> ls;
            try { ls = Files.readAllLines(f.toPath(), StandardCharsets.UTF_8); }
            catch (IOException e) { ls = Arrays.asList(new String(Files.readAllBytes(f.toPath()), StandardCharsets.ISO_8859_1).split("\r?\n")); }
            String k = f.getAbsolutePath();
            Integer at = softAt.get(k);
            int from = at == null || at > ls.size() ? 0 : at;
            for (int i = from; i < ls.size(); i++) soft(ls.get(i));
            softAt.put(k, ls.size());
        } catch (IOException | RuntimeException ignored) { }
    }

    public static void flushSoft(File dir, Report r, boolean wait) {
        List<String> lines = new ArrayList<>();
        boolean any = false;
        StringBuilder key = new StringBuilder();
        synchronized (soft) {
            for (Map.Entry<String, int[]> e : soft.entrySet()) {
                boolean fresh = !softSent.contains(e.getKey());
                if (fresh && e.getValue()[1] == 1) any = true;
                lines.add((fresh ? "" : "(sent before) ") + (e.getValue()[0] > 1 ? "x" + e.getValue()[0] + "  " : "") + e.getKey());
                if (fresh && e.getValue()[1] == 1) key.append(NUM.matcher(e.getKey()).replaceAll("#")).append('|');
            }
            if (!any) return;
            softSent.addAll(soft.keySet());
        }
        r.trace(lines).sig("q" + sha(r.product + "|" + key).substring(0, 11));
        send(dir, r, wait);
    }

    public static void softTimer(Runnable flush) {
        Thread t = new Thread(() -> {
            try {
                Thread.sleep(600_000);
                while (true) { try { flush.run(); } catch (Throwable ignored) { } Thread.sleep(1_200_000); }
            } catch (InterruptedException ignored) { }
        }, "OpenHouse quiet problems");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }

    public static List<String> story(List<String> lines, int max) {
        List<String> out = new ArrayList<>();
        if (lines == null) return out;
        int from = -1;

        for (int i = 0; i < lines.size() && from < 0; i++) {
            String l = lines.get(i);
            if (l.contains("/ERROR]") || l.contains("/FATAL]") || l.startsWith("Exception in thread") || l.contains("Mixin apply") || l.contains("Critical injection")) from = i;

            else if (l.startsWith("Error occurred during initialization of VM") || l.startsWith("Error: ") || l.startsWith("# A fatal error")) from = i;
        }
        for (int i = 0; i < lines.size() && from < 0; i++) {
            String l = lines.get(i);
            if (!l.contains("/WARN]") && !l.contains("/INFO]") && (l.contains("Exception") || l.startsWith("Caused by"))) from = i;
        }
        if (from < 0) return out;
        for (int i = from; i < lines.size() && out.size() < max; i++) out.add(lines.get(i));
        return out;
    }
}
