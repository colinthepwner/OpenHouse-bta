package openhouse.vt;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.ClassNode;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public final class Live {
    private Live() { }

    private static Map<String, ClassNode> g7; static Map<String, ClassNode> shim;
    private static String g7_key;

    public static final class Result {
        public int adapted, rewired, stubbed, unresolved;
        public String id;
        public List<String[]> hooks = new java.util.ArrayList<>();
    }

    public static final String PACK_STUBS = "openhouse-v7-stubs.jar";
    static String PACK_PREFIX = "openhouse/v7/stub/pack/";

    public static final String CARRIER = "openhouse";
    static String V = "openhouse/v7/", COPY = "7";

    static boolean OWN_JOML = true;
    public static synchronized void copy(String c) throws IOException {
        if (c == null || c.isEmpty()) c = "7";
        if (c.equals(COPY) && g7 != null) return;
        COPY = c;
        V = "openhouse/v" + c + "/";
        PACK_PREFIX = V + "stub/pack/";
        OWN_JOML = !c.equals("8");
        String ren = null;
        try (InputStream in = Live.class.getResourceAsStream("/openhouse-ren/" + c + ".txt")) { if (in != null) ren = new String(in.readAllBytes(), StandardCharsets.UTF_8); }
        if ((c.equals("72") || c.equals("71") || c.equals("173")) && ren == null) throw new IOException("this OpenHouse has no name table for copy " + c);
        Vt.target(c, ren);
        g7 = null; g7_key = null; shim = null; simple73 = null;
    }

    static String here(String n) { return n.startsWith("openhouse/v7/") && !V.equals("openhouse/v7/") ? V + n.substring("openhouse/v7/".length()) : n; }
    private static boolean in_pack;

    public static synchronized void begin(List<File> jars) throws IOException {
        Vt.STUBS.clear(); Vt.LIB_REFS.clear(); Vt.PACK.clear(); Vt.PACK_FLAT.clear();
        for (File f : jars) Vt.scan(own_copy(Bulk.read(f)));
        Up.THEM.clear(); Up.DF71 = false;
        older_todo = new java.util.ArrayList<>(jars);
        in_pack = true;
        if (COPY.equals("8") || COPY.equals("7")) BetaSet.begin(jars);
    }

    private static List<File> older_todo;
    private static void older_ones() throws IOException {
        List<File> jars = older_todo;
        older_todo = null;
        if (jars == null || !COPY.equals("8") && !COPY.equals("7")) return;
        Map<String, Map<String, ClassNode>> by = new HashMap<>();
        for (File f : jars) older(Bulk.read(f), by, 0);
        for (Map.Entry<String, Map<String, ClassNode>> e : by.entrySet()) for (ClassNode c : Up.shape(e.getValue(), e.getKey())) Vt.PACK.put(c.name, c);
    }
    private static void older(byte[] jar, Map<String, Map<String, ClassNode>> by, int depth) throws IOException {
        Map<String, byte[]> fs = Up.read(jar);
        if (hl(fs)) return;
        for (Map.Entry<String, byte[]> e : fs.entrySet()) if (depth < 3 && e.getKey().startsWith("META-INF/jars/") && e.getKey().endsWith(".jar")) older(e.getValue(), by, depth + 1);
        String sv = Up.source(jar, g7::containsKey);
        if (sv == null) return;
        for (Map.Entry<String, byte[]> e : fs.entrySet()) if (e.getKey().endsWith(".class") && !e.getKey().startsWith("META-INF/")) {
            ClassNode c = new ClassNode(), o = new ClassNode();
            new ClassReader(e.getValue()).accept(c, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG);
            Up.THEM.putIfAbsent(c.name, c);

            new ClassReader(own_class(e.getValue())).accept(o, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG);
            by.computeIfAbsent(sv, k -> new LinkedHashMap<>()).putIfAbsent(o.name, o);
        }
    }
    private static boolean no_code(byte[] jar) throws IOException { for (String n : Up.read(jar).keySet()) if (n.endsWith(".class")) return false; return true; }

    private static boolean hl(Map<String, byte[]> fs) { for (String n : fs.keySet()) if (n.startsWith("turniplabs/halplibe/")) return true; return false; }

    private static byte[] up_nested(byte[] jar, Consumer<String> log, int depth) throws IOException {
        Map<String, byte[]> fs = Up.read(jar);
        boolean any = false;
        for (Map.Entry<String, byte[]> e : fs.entrySet()) {
            if (!e.getKey().startsWith("META-INF/jars/") || !e.getKey().endsWith(".jar")) continue;
            byte[] b = e.getValue(), in = depth < 3 ? up_nested(b, log, depth + 1) : b;
            Map<String, byte[]> nf = Up.read(b);
            String sv = hl(nf) ? null : Up.source(b, g7::containsKey);
            if (sv != null) {
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"id\"\\s*:\\s*\"([^\"]+)\"").matcher(new String(nf.getOrDefault("fabric.mod.json", new byte[0]), StandardCharsets.UTF_8));
                in = up(in, sv, m.find() ? m.group(1) : e.getKey().substring(14).replaceAll("[-+].*", ""), log);
            }
            if (in != b) { any = true; e.setValue(in); }
        }
        return any ? Up.write(fs) : jar;
    }

    private static byte[] late_client(byte[] jar) throws IOException {
        Map<String, byte[]> fs = Up.read(jar);
        byte[] j = fs.get("fabric.mod.json");
        if (j == null) return jar;
        String s = new String(j, StandardCharsets.UTF_8), t = s.replaceFirst("\"client\"(\\s*:\\s*\\[)", "\"openhouse_client71\"$1");
        if (t.equals(s)) return jar;
        fs.put("fabric.mod.json", t.getBytes(StandardCharsets.UTF_8));
        return Up.write(fs);
    }
    private static byte[] up(byte[] raw, String sv, String id, Consumer<String> log) throws IOException {
        byte[] up = Up.run(raw, sv, id, log);
        if (COPY.equals("8")) return late_client(up);

        Set<String> own = new HashSet<>();
        for (String f : Up.read(up).keySet()) if (f.endsWith(".class")) own.add(f.substring(0, f.length() - 6));
        return Up.fit73(Up.write(remap_jar(up, new Remapper() {
            @Override public String map(String n) {

                String mv = moved73(n, own);
                if (mv != null) return mv;

                if (n.equals("turniplabs/halplibe/util/ConfigUpdater")) return "openhouse/v7/CfgUp71";
                if (n.equals("turniplabs/halplibe/util/TomlConfigHandler")) return "openhouse/v7/TomlCfg71";
                return n.startsWith("openhouse/v8/") ? "openhouse/v7/" + n.substring("openhouse/v8/".length()) : n;
            }
        })), g7, log);
    }

    static Map<String, List<String>> simple73;
    static String moved73(String n, Set<String> own) {
        if (!n.startsWith("net/minecraft/") || g7.containsKey(n) || own.contains(n)) return null;
        if (simple73 == null) {
            Map<String, List<String>> m = new HashMap<>();
            for (String k : g7.keySet()) if (k.startsWith("net/minecraft/")) m.computeIfAbsent(k.substring(k.lastIndexOf('/') + 1), x -> new ArrayList<>()).add(k);
            simple73 = m;
        }
        List<String> c = simple73.get(n.substring(n.lastIndexOf('/') + 1));
        return c == null || c.size() != 1 || n.contains("$") != c.get(0).contains("$") ? null : c.get(0);
    }

    public static final String PACK_LIBS = "openhouse-v7-libs.jar";

    public static final class LibPlan { public final Map<String, Boolean> pkgs = new java.util.TreeMap<>(); public boolean client; }

    public static synchronized LibPlan lib_plan() throws IOException {
        LibPlan p = new LibPlan();
        ClassLoader cl = Live.class.getClassLoader();
        Map<String, Boolean> missing = new HashMap<>();
        try (InputStream in = Live.class.getResourceAsStream("/openhouse/v7/g8libs.txt")) {
            if (in == null) return p;
            for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                String[] t = l.trim().split(" ");
                if (t.length < 3) continue;

                if (!g7.containsKey(t[1]) && cl.getResource(t[1] + ".class") == null) missing.put(t[0], t[2].equals("C"));
            }
        }

        if (cl.getResource("org/lwjgl/opengl/Display.class") != null) missing.keySet().removeIf(k -> k.startsWith("org/lwjgl"));
        Set<String> groups = new HashSet<>();
        for (String r : Vt.LIB_REFS) if (missing.containsKey(r)) groups.add(lib_group(r));
        for (Map.Entry<String, Boolean> e : missing.entrySet()) if (groups.contains(lib_group(e.getKey()))) {
            p.pkgs.put(e.getKey(), e.getValue());
            p.client |= e.getValue();
        }
        return p;
    }

    public static final String PACK_LIBS_BTA = "openhouse-v7-libs-bta.jar";

    public static synchronized void libs(LibPlan p, Src server8, Src client8, File out, File out_bta, List<File> game, Consumer<String> log) throws IOException {
        Map<String, byte[]> files = new LinkedHashMap<>(), bta = new LinkedHashMap<>();
        files.put("fabric.mod.json", ("{\"schemaVersion\":1,\"id\":\"openhouse_v7_libs\",\"version\":\"1\",\"name\":\"BTA 8.0.1's libraries\",\"environment\":\"*\"}").getBytes(StandardCharsets.UTF_8));
        bta.put("fabric.mod.json", ("{\"schemaVersion\":1,\"id\":\"openhouse_v7_libs_bta\",\"version\":\"1\",\"name\":\"BTA 8.0.1's own libraries\",\"environment\":\"*\"}").getBytes(StandardCharsets.UTF_8));
        boolean kt = false;
        for (String k : p.pkgs.keySet()) kt |= k.startsWith("kotlin");
        for (Src src : new Src[] { server8, client8 }) {
            if (src == null) continue;
            boolean is_client = src == client8;
            List<String> want = new java.util.ArrayList<>();
            for (String n : src.names()) {
                if (files.containsKey(n) || n.endsWith("/")) continue;
                String pkg = n.indexOf('/') > 0 ? n.substring(0, n.lastIndexOf('/')) : "";
                Boolean c = p.pkgs.get(pkg);
                boolean take = c != null && c == is_client && !n.startsWith("META-INF/");
                if (kt && !is_client && n.startsWith("META-INF/") && n.endsWith(".kotlin_module")) take = true;
                if (take) want.add(n);
            }
            Map<String, byte[]> got = src.read(want);
            for (String n : want) {
                byte[] b = got.get(n);
                if (b == null) continue;
                if (n.endsWith(".class") && calls_game(b)) { bta.put(n, b); continue; }

                files.put(n, n.endsWith(".class") && new String(b, StandardCharsets.ISO_8859_1).contains("org/joml/") ? joml7(b) : b);
            }
        }
        write(out, files);
        if (bta.size() > 1) {
            File raw = File.createTempFile("ohvt", ".jar");
            try {
                write(raw, bta);
                mod(raw, out_bta, game, log);
            } finally {
                raw.delete();
            }
        } else out_bta.delete();
    }

    public static final String[][] LIBS7 = {
        { "com/google/common/", "com/google/guava/guava/31.0.1-jre/guava-31.0.1-jre.jar", "119ea2b2bc205b138974d351777b20f02b92704b", "com/google/common/collect/ImmutableList" },
        { "org/apache/commons/lang3/", "org/apache/commons/commons-lang3/3.12.0/commons-lang3-3.12.0.jar", "c6842c86792ff03b9f1d1fe2aab8dc23aa6c6f0e", "org/apache/commons/lang3/StringUtils" },
        { "org/apache/commons/io/", "commons-io/commons-io/2.11.0/commons-io-2.11.0.jar", "a2503f302b11ebde7ebc3df41daebe0e4eea3689", "org/apache/commons/io/IOUtils" },
        { "org/apache/commons/codec/", "commons-codec/commons-codec/1.15/commons-codec-1.15.jar", "49d94806b6e3dc933dacbd8acb0fdbab8ebd1e5d", "org/apache/commons/codec/binary/Hex" } };
    public static final String PACK_LIBS7 = "openhouse-v8-libs7.jar", MAVEN = "https://repo1.maven.org/maven2/";

    public static synchronized List<String[]> libs7_plan() {
        List<String[]> l = new java.util.ArrayList<>();
        ClassLoader cl = Live.class.getClassLoader();
        for (String[] b : LIBS7) {
            boolean named = false;
            for (String r : Vt.LIB_REFS) named |= (r + "/").startsWith(b[0]);
            if (!named || Vt.PACK_FLAT.contains(b[3])) continue;
            java.net.URL u = cl.getResource(b[3] + ".class");
            if (u == null || nested_lib(u)) l.add(b);
        }
        return l;
    }

    static boolean nested_lib(java.net.URL u) {
        String s = u.toString().replace('\\', '/');
        return s.contains("/.fabric/processedMods/") || s.contains("!/META-INF/jars/");
    }

    public static void libs7(List<String[]> plan, File cache, File out, Consumer<String> now) throws IOException {
        if (plan.isEmpty()) { out.delete(); return; }
        Map<String, byte[]> files = new LinkedHashMap<>();

        StringBuilder nest = new StringBuilder();
        cache.mkdirs();
        for (String[] b : plan) {
            File f = new File(cache, b[1].substring(b[1].lastIndexOf('/') + 1));
            byte[] jar = f.isFile() ? Files.readAllBytes(f.toPath()) : null;
            if (jar == null || !b[2].equals(sha1(jar))) {
                now.accept("Getting " + f.getName());
                jar = maven(MAVEN + b[1]);
                if (!b[2].equals(sha1(jar))) throw new IOException(f.getName() + " from Maven Central isn't the file it should be");
                Files.write(f.toPath(), jar);
            }
            files.put("META-INF/jars/" + f.getName(), loom_lib(jar, b[1]));
            nest.append(nest.length() > 0 ? "," : "").append("{\"file\":\"META-INF/jars/").append(f.getName()).append("\"}");
        }
        files.put("fabric.mod.json", ("{\"schemaVersion\":1,\"id\":\"openhouse_v8_libs7\",\"version\":\"2\",\"name\":\"BTA 7.3's libraries\",\"environment\":\"*\",\"jars\":[" + nest + "]}").getBytes(StandardCharsets.UTF_8));
        write(out, files);
    }

    static byte[] loom_lib(byte[] jar, String path) throws IOException {
        String[] p = path.split("/");
        String ver = p[p.length - 2], art = p[p.length - 3], grp = String.join("_", java.util.Arrays.copyOf(p, p.length - 3));
        String id = (grp + "_" + art).replace('.', '_');
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(jar)); java.util.zip.ZipOutputStream z = new java.util.zip.ZipOutputStream(o)) {
            Set<String> had = new HashSet<>();
            for (ZipEntry e; (e = in.getNextEntry()) != null; ) {
                if (e.getName().equals("fabric.mod.json") || !had.add(e.getName())) continue;
                z.putNextEntry(new ZipEntry(e.getName()));
                z.write(in.readAllBytes());
                z.closeEntry();
            }
            z.putNextEntry(new ZipEntry("fabric.mod.json"));
            z.write(("{\"schemaVersion\":1,\"id\":\"" + id + "\",\"version\":\"" + ver + "\",\"name\":\"" + art + "\",\"custom\":{\"fabric-loom:generated\":true}}").getBytes(StandardCharsets.UTF_8));
            z.closeEntry();
        }
        return o.toByteArray();
    }
    static byte[] maven(String url) throws IOException {
        java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(30000);
        c.setRequestProperty("User-Agent", "openhouse-rube");
        if (c.getResponseCode() != 200) throw new IOException("Maven Central answered " + c.getResponseCode() + " for " + url.substring(url.lastIndexOf('/') + 1));
        try (InputStream in = c.getInputStream()) {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] buf = new byte[65536];
            for (int n; (n = in.read(buf)) > 0; ) { if (o.size() + n > 16 << 20) throw new IOException("too big"); o.write(buf, 0, n); }
            return o.toByteArray();
        }
    }
    static String sha1(byte[] b) {
        try {
            StringBuilder s = new StringBuilder();
            for (byte x : java.security.MessageDigest.getInstance("SHA-1").digest(b)) s.append(Character.forDigit(x >> 4 & 15, 16)).append(Character.forDigit(x & 15, 16));
            return s.toString();
        } catch (java.security.NoSuchAlgorithmException e) { return ""; }
    }

    public static final String PACK_ART = "openhouse-v7-art.jar";

    public interface Src {
        java.util.Collection<String> names() throws IOException;
        Map<String, byte[]> read(java.util.Collection<String> want) throws IOException;
    }

    public static Src zip_src(File f) {
        return new Src() {
            public java.util.Collection<String> names() throws IOException {
                List<String> l = new java.util.ArrayList<>();
                try (ZipFile z = new ZipFile(f)) { for (Enumeration<? extends ZipEntry> e = z.entries(); e.hasMoreElements(); ) { ZipEntry en = e.nextElement(); if (!en.isDirectory()) l.add(en.getName()); } }
                return l;
            }
            public Map<String, byte[]> read(java.util.Collection<String> want) throws IOException {
                Map<String, byte[]> m = new HashMap<>();
                try (ZipFile z = new ZipFile(f)) {
                    for (String n : want) { ZipEntry en = z.getEntry(n); if (en != null) try (InputStream s = z.getInputStream(en)) { m.put(n, s.readAllBytes()); } }
                }
                return m;
            }
        };
    }

    public static boolean art_file(String n) {
        boolean lang = n.startsWith("assets/minecraft/lang/") && n.endsWith(".lang");
        boolean model = (n.startsWith("assets/minecraft/models/") || n.startsWith("assets/minecraft/blockstates/")) && n.endsWith(".json");
        boolean pic = (n.startsWith("assets/minecraft/textures/block/") || n.startsWith("assets/minecraft/textures/item/")) && (n.endsWith(".png") || n.endsWith(".mcmeta"));
        return lang || model || pic;
    }

    public static synchronized void art(Src client8, File out, List<File> game) throws IOException {
        Set<String> have = new HashSet<>();
        for (File g : game) {
            try (ZipFile z = new ZipFile(g)) { for (Enumeration<? extends ZipEntry> e = z.entries(); e.hasMoreElements(); ) have.add(e.nextElement().getName()); }
        }
        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put("fabric.mod.json", ("{\"schemaVersion\":1,\"id\":\"openhouse_v7_art\",\"version\":\"1\",\"name\":\"BTA 8.0.1's block pictures and names\",\"environment\":\"*\"}").getBytes(StandardCharsets.UTF_8));

        List<String> want = new java.util.ArrayList<>();
        for (String n : client8.names()) if (art_file(n) && !have.contains(n)) want.add(n);
        Map<String, byte[]> got = client8.read(want);
        for (String n : want) if (got.containsKey(n)) files.put(n, got.get(n));
        write(out, files);
    }

    static boolean calls_game(byte[] b) {
        String s = new String(b, StandardCharsets.ISO_8859_1);
        return s.contains("net/minecraft/") || s.contains("com/mojang/");
    }

    static String lib_group(String pkg) {
        String[] p = pkg.split("/");
        boolean org_like = p.length > 1 && java.util.Arrays.asList("com", "org", "net", "io", "it", "de", "me", "dev").contains(p[0]);
        return org_like ? p[0] + "/" + p[1] : p[0];
    }

    public static synchronized void end(File out) throws IOException {
        in_pack = false;
        BetaSet.end();
        File stubs = File.createTempFile("ohvt", ".jar");
        try {
            Vt.write_stubs(stubs.getPath());
            Set<String> stubbed = new HashSet<>(Vt.STUBS.keySet());
            Remapper r = remapper(stubbed, PACK_PREFIX);
            Map<String, byte[]> files = new LinkedHashMap<>();
            files.put("fabric.mod.json", ("{\"schemaVersion\":1,\"id\":\"openhouse_v7_stubs\",\"version\":\"1\",\"name\":\"" + (Live.class.getName().startsWith("rube.") ? "RUBE" : "OpenHouse") + " 8.0 stand-ins\",\"environment\":\"*\","
                    + "\"depends\":{\"" + CARRIER + "\":\"*\"}}").getBytes(StandardCharsets.UTF_8));
            try (ZipFile z = new ZipFile(stubs)) {
                for (Enumeration<? extends ZipEntry> e = z.entries(); e.hasMoreElements(); ) {
                    ZipEntry en = e.nextElement();
                    if (!en.getName().endsWith(".class")) continue;
                    try (InputStream s = z.getInputStream(en)) {
                        String n = en.getName().substring(0, en.getName().length() - 6);
                        files.put(r.map(n) + ".class", remap(s.readAllBytes(), r));
                    }
                }
            }
            write(out, files);
            Vt.STUBS.clear();
            Vt.PACK.clear(); Vt.PACK_FLAT.clear(); Up.THEM.clear(); older_todo = null;
        } finally {
            stubs.delete();
        }
    }

    static byte[] joml7(byte[] b) {
        ClassWriter w = new ClassWriter(0);
        new ClassReader(b).accept(new ClassRemapper(w, new Remapper() {
            @Override public String map(String n) { return OWN_JOML && n.startsWith("org/joml/") ? V + "joml/" + n.substring(9) : n; }
        }), 0);
        return w.toByteArray();
    }

    static Remapper remapper(Set<String> stubbed, String prefix) {
        return new Remapper() {
            @Override public String map(String n) {
                if (stubbed.contains(n)) return prefix + n;
                if (n.startsWith("net/minecraft/") && shim.containsKey(n)) return V + "shim/" + n;

                if ((n.startsWith("com/mojang/brigadier/") || n.startsWith("com/mojang/logging/")) && shim.containsKey(n)) return V + "shim/" + n;
                if (OWN_JOML && n.startsWith("org/joml/")) return V + "joml/" + n.substring(9);
                if (n.startsWith("openhouse/bta/")) return V + "bta/" + n.substring("openhouse/bta/".length());
                return here(n);
            }
        };
    }

    public static synchronized Result mod(File in, File out, List<File> game, Consumer<String> log) throws IOException {
        File slim = Bulk.slim(in);
        if (slim == null) return mod_one(in, out, game, log);
        try {
            Result r = mod_one(slim, out, game, log);
            Bulk.fill(out, in);
            return r;
        } finally { Bulk.drop(slim); }
    }
    private static Result mod_one(File in, File out, List<File> game, Consumer<String> log) throws IOException {
        maps(game, log);
        older_ones();

        byte[] head = Files.readAllBytes(in.toPath());
        if (BetaIn.is_beta(head) || BetaSet.has(head)) {
            byte[] b = BetaIn.run(head, log);
            if (COPY.equals("8") || COPY.equals("7")) {
                Files.write(out.toPath(), COPY.equals("7") ? beta7(b) : b);
                Result res = new Result();
                res.id = "beta_" + BetaIn.id_of(head);
                return res;
            }
            throw new IOException(in.getName() + " is a Beta 1.7.3 mod: that runs on BTA 7.3_02 and up");
        }
        String id = mod_id(in);
        String safe = id.replaceAll("[^A-Za-z0-9_]", "_");
        if (!in_pack) Vt.STUBS.clear();
        Vt v = new Vt(g7, shim, id);
        File tmp = File.createTempFile("ohvt", ".jar"), stubs = File.createTempFile("ohvt", ".jar"), moved = null;
        try {

            if (has_layer()) {
                moved = File.createTempFile("ohvt", ".jar");
                write(moved, remap_jar(Files.readAllBytes(in.toPath()), new Remapper() {
                    @Override public String map(String n) {
                        return n.startsWith("net/minecraft/core/block/") && shim.containsKey("openhouse/bta/" + n) ? "openhouse/bta/" + n : n;
                    }
                }));
                in = moved;
            }

            if (COPY.equals("8") || COPY.equals("7")) {
                byte[] was = Files.readAllBytes(in.toPath()), raw = up_nested(was, log, 0);
                String sv = Up.source(raw, g7::containsKey);
                if (sv != null) raw = up(raw, sv, id, log);

                if (COPY.equals("7") && (sv != null || raw != was && no_code(raw))) {

                    raw = old_id(raw);
                    Files.write(out.toPath(), raw);
                    Result res = new Result();
                    res.id = id;
                    return res;
                }
                if (raw != was) {
                    File re = File.createTempFile("ohvt", ".jar");
                    Files.write(re.toPath(), raw);
                    if (moved != null) moved.delete();
                    moved = re;
                    in = re;
                }
            }

            if (COPY.equals("8")) {
                byte[] raw = Files.readAllBytes(in.toPath()), oc = old_id(own_copy(raw));
                if (oc != raw) {
                    File re = File.createTempFile("ohvt", ".jar");
                    Files.write(re.toPath(), oc);
                    if (moved != null) moved.delete();
                    moved = re;
                    in = re;
                }
            }
            v.translate(in.getPath(), tmp.getPath());
            if (!in_pack) Vt.write_stubs(stubs.getPath());

            Set<String> stubbed = new HashSet<>(Vt.STUBS.keySet());
            Remapper r = remapper(stubbed, in_pack ? PACK_PREFIX : V + "stub/" + safe + "/");
            Map<String, byte[]> files = remap_jar(Files.readAllBytes(tmp.toPath()), r);
            for (Map.Entry<String, byte[]> e : files.entrySet()) if (e.getKey().endsWith(".class")) e.setValue(shim_strings(e.getValue()));
            if (has_layer()) for (Map.Entry<String, byte[]> e : files.entrySet()) if (e.getKey().endsWith(".class")) e.setValue(layer_strings(e.getValue()));
            if (!in_pack) try (ZipFile z = new ZipFile(stubs)) {
                for (Enumeration<? extends ZipEntry> e = z.entries(); e.hasMoreElements(); ) {
                    ZipEntry en = e.nextElement();
                    if (!en.getName().endsWith(".class")) continue;
                    try (InputStream s = z.getInputStream(en)) {
                        String n = en.getName().substring(0, en.getName().length() - 6);
                        files.put(r.map(n) + ".class", remap(s.readAllBytes(), r));
                    }
                }
            }
            write(out, files);
            Result res = new Result();
            res.id = id; res.adapted = v.adapted; res.rewired = v.rewired; res.stubbed = v.stubbed;
            res.hooks.addAll(v.hooks);
            for (Vt sub : v.nested) res.hooks.addAll(sub.hooks);
            for (int n : v.unresolved.values()) res.unresolved += n;
            int opened = v.widen.size();
            for (Vt sub : v.nested) opened += sub.widen.size();
            log.accept("translated " + in.getName() + " (" + id + ") for this BTA: " + v.adapted + " adapted, " + v.rewired + " to stand-ins, "
                    + v.stubbed + " missing, " + stubbed.size() + " missing classes, " + opened + " opened");
            v.unresolved.forEach((k, n) -> log.accept("  not on this BTA: " + k + " x" + n));

            for (String g : v.guesses) log.accept("  guessed on this BTA: " + g);
            for (Vt sub : v.nested) for (String g : sub.guesses) log.accept("  guessed on this BTA: " + g);
            return res;
        } finally {
            tmp.delete();
            stubs.delete();
            if (moved != null) moved.delete();
        }
    }

    public static boolean foreign(File jar, List<File> game) throws IOException { return why_foreign(jar, game) != null; }

    public static boolean is_lib(File jar) {
        try (ZipFile z = new ZipFile(jar)) {
            for (Enumeration<? extends ZipEntry> e = z.entries(); e.hasMoreElements(); ) {
                String n = e.nextElement().getName();
                if (n.endsWith(".class")) for (String p : Vt.KNOWN_LIBS) if (n.startsWith(p)) return true;
            }
        } catch (IOException ignored) { }
        return false;
    }

    public static List<File> own_libs(List<File> jars, File dir) {
        List<File> all = new java.util.ArrayList<>();
        for (File j : jars) if (is_lib(j)) all.add(j);
        for (File j : jars) nested_libs(j, dir, all, 0);
        Map<String, File> best = new java.util.LinkedHashMap<>();
        Map<String, String> ver = new HashMap<>();
        for (File j : all) {
            String[] m = Twice.meta(j);
            if (m == null) m = new String[] { j.getName(), "" };
            if (best.containsKey(m[0]) && Twice.compare(m[1], ver.get(m[0])) <= 0) continue;
            best.put(m[0], j); ver.put(m[0], m[1]);
        }
        return new java.util.ArrayList<>(best.values());
    }
    private static void nested_libs(File jar, File dir, List<File> into, int depth) {
        try (ZipFile z = new ZipFile(jar)) {
            for (Enumeration<? extends ZipEntry> e = z.entries(); e.hasMoreElements(); ) {
                ZipEntry en = e.nextElement();
                String n = en.getName();
                if (!n.startsWith("META-INF/jars/") || !n.endsWith(".jar")) continue;

                File to = new File(dir, Long.toHexString(en.getCrc()) + "-" + n.substring(n.lastIndexOf('/') + 1));
                if (!to.isFile() || to.length() != en.getSize()) {
                    dir.mkdirs();
                    File tmp = File.createTempFile("lib", ".part", dir);
                    try (InputStream in = z.getInputStream(en)) { java.nio.file.Files.copy(in, tmp.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING); }
                    java.nio.file.Files.move(tmp.toPath(), to.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                }
                if (is_lib(to)) into.add(to);
                if (depth < 2) nested_libs(to, dir, into, depth + 1);
            }
        } catch (IOException ignored) { }
    }

    public static boolean is_kept_lib(File jar) {
        try (ZipFile z = new ZipFile(jar)) {
            for (Enumeration<? extends ZipEntry> e = z.entries(); e.hasMoreElements(); ) {
                String n = e.nextElement().getName();
                if (n.endsWith(".class") && Vt.own_copy(n)) return true;
            }
        } catch (IOException ignored) { }
        return false;
    }
    static void inner(byte[] jar, Map<String, ClassNode> into, Set<String> listed, int depth) throws IOException {
        try (ZipInputStream zi = new ZipInputStream(new java.io.ByteArrayInputStream(jar))) {
            for (ZipEntry en; (en = zi.getNextEntry()) != null; ) {
                String n = en.getName();
                if (n.startsWith("META-INF/jars/") && n.endsWith(".jar") && depth < 3) { inner(zi.readAllBytes(), into, listed, depth + 1); continue; }
                if (n.endsWith(".json")) { mixin_list(new String(zi.readAllBytes(), StandardCharsets.UTF_8), listed); continue; }
                if (!n.endsWith(".class") || n.startsWith("META-INF/")) continue;
                ClassNode c = new ClassNode();
                new ClassReader(zi.readAllBytes()).accept(c, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                into.putIfAbsent(c.name, c);
            }
        }
    }

    public static synchronized String why_foreign(File jar, List<File> game, boolean no_srv) throws IOException {
        NO_SERVER = no_srv;
        try { return why_foreign(jar, game); } finally { NO_SERVER = false; }
    }
    public static synchronized String why_foreign(File jar, List<File> game) throws IOException {
        maps(game, s -> { });
        Map<String, ClassNode> mine = new HashMap<>();
        Set<String> listed = new HashSet<>();
        try (ZipFile z = new ZipFile(jar)) {

            if (z.getEntry("rubeb/") != null) return null;

            List<String> copies = new java.util.ArrayList<>();
            ZipEntry ce = z.getEntry("openhouse-copies.txt");
            if (ce != null) try (InputStream in = z.getInputStream(ce)) {
                for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) if (!l.isBlank()) copies.add(l.trim());
            }
            for (Enumeration<? extends ZipEntry> e = z.entries(); e.hasMoreElements(); ) {
                ZipEntry en = e.nextElement();
                if (copies.stream().anyMatch(en.getName()::startsWith)) continue;

                if (en.getName().startsWith("META-INF/jars/") && en.getName().endsWith(".jar")) { try (InputStream in = z.getInputStream(en)) { inner(in.readAllBytes(), mine, listed, 0); } continue; }
                if (en.getName().endsWith(".json")) { try (InputStream in = z.getInputStream(en)) { mixin_list(new String(in.readAllBytes(), StandardCharsets.UTF_8), listed); } continue; }
                if (!en.getName().endsWith(".class") || en.getName().startsWith("META-INF/")) continue;
                ClassNode c = new ClassNode();
                try (InputStream in = z.getInputStream(en)) { new ClassReader(in.readAllBytes()).accept(c, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES); }

                if (!en.getName().equals(c.name + ".class")) continue;
                mine.put(c.name, c);
            }
        }
        String why = code_miss(mine);

        if (why == null) for (ClassNode c : mine.values()) if (listed.isEmpty() || listed.contains(c.name)) { why = mixin_miss(c); if (why != null) break; }

        return why == null || uses_new(mine) ? null : why;
    }
    private static String code_miss(Map<String, ClassNode> mine) {
        for (ClassNode c : mine.values()) {
            String fin = over_final(mine, c);
            if (fin != null) return fin;
            if (c.superName != null && gone(mine, c.superName) && old_class(c.superName)) return c.superName;
            for (String i : c.interfaces) if (gone(mine, i) && old_class(i)) return i;
            for (org.objectweb.asm.tree.MethodNode m : c.methods) for (org.objectweb.asm.tree.AbstractInsnNode x : m.instructions) {
                if (x instanceof org.objectweb.asm.tree.MethodInsnNode) {
                    org.objectweb.asm.tree.MethodInsnNode k = (org.objectweb.asm.tree.MethodInsnNode) x;
                    if (!has(mine, k.owner, k.name, k.desc, true) && old_could(mine, k.owner, k.name, k.desc, true)) return k.owner + "." + k.name + k.desc;
                } else if (x instanceof org.objectweb.asm.tree.FieldInsnNode) {
                    org.objectweb.asm.tree.FieldInsnNode k = (org.objectweb.asm.tree.FieldInsnNode) x;
                    if (!has(mine, k.owner, k.name, k.desc, false) && old_could(mine, k.owner, k.name, k.desc, false)) return k.owner + "." + k.name + " " + k.desc;
                } else if (x instanceof org.objectweb.asm.tree.TypeInsnNode) {
                    String t = ((org.objectweb.asm.tree.TypeInsnNode) x).desc;
                    while (t.startsWith("[")) t = t.substring(1);
                    if (t.startsWith("L") && t.endsWith(";")) t = t.substring(1, t.length() - 1);
                    if (gone(mine, t) && old_class(t)) return t;
                }
            }
        }
        return null;
    }

    private static boolean old_known() {
        if (Vt.G8.isEmpty()) Vt.load_g8_table();
        return !Vt.G8.isEmpty();
    }
    private static boolean old_class(String n) { return !old_known() || Vt.G8.containsKey(n); }

    private static boolean old_could(Map<String, ClassNode> mine, String owner, String name, String desc, boolean method) {
        if (!old_known()) return true;

        if (!method && (owner.equals("net/minecraft/core/block/Block") || owner.equals("net/minecraft/core/item/Item")) && (desc.equals("Lnet/minecraft/core/block/Block;") || desc.equals("Lnet/minecraft/core/item/Item;"))) return true;
        java.util.ArrayDeque<String> q = new java.util.ArrayDeque<>();
        Set<String> seen = new HashSet<>();
        q.add(owner);
        while (!q.isEmpty()) {
            String o = q.poll();
            if (!seen.add(o)) continue;
            ClassNode c = mine.containsKey(o) ? mine.get(o) : Vt.G8.get(o);
            if (c == null) continue;
            if (!mine.containsKey(o)) {

                if (method || !g7.containsKey(o)) return true;
                List<String[]> fs = Vt.g8_fields(o);
                if (fs != null) for (String[] f : fs) if (f[0].equals(name) && f[1].equals(desc)) return true;
            }
            if (c.superName != null) q.add(c.superName);
            if (c.interfaces != null) q.addAll(c.interfaces);
        }
        return false;
    }
    private static boolean only_new(Map<String, ClassNode> mine, String n) {
        while (n.startsWith("[")) n = n.substring(1);
        if (n.startsWith("L") && n.endsWith(";")) n = n.substring(1, n.length() - 1);
        return n.startsWith("net/minecraft/") && g7.containsKey(n) && !Vt.G8.containsKey(n) && !mine.containsKey(n);
    }
    private static boolean uses_new(Map<String, ClassNode> mine) {
        if (!old_known()) return false;
        for (ClassNode c : mine.values()) {
            if (c.superName != null && only_new(mine, c.superName)) return true;
            for (String i : c.interfaces) if (only_new(mine, i)) return true;
            for (org.objectweb.asm.tree.MethodNode m : c.methods) for (org.objectweb.asm.tree.AbstractInsnNode x : m.instructions) {
                if (x instanceof org.objectweb.asm.tree.MethodInsnNode && only_new(mine, ((org.objectweb.asm.tree.MethodInsnNode) x).owner)) return true;
                if (x instanceof org.objectweb.asm.tree.FieldInsnNode && only_new(mine, ((org.objectweb.asm.tree.FieldInsnNode) x).owner)) return true;
                if (x instanceof org.objectweb.asm.tree.TypeInsnNode && only_new(mine, ((org.objectweb.asm.tree.TypeInsnNode) x).desc)) return true;
            }
        }
        return false;
    }

    static void mixin_list(String s, Set<String> into) {
        java.util.regex.Matcher pm = java.util.regex.Pattern.compile("\"package\"\\s*:\\s*\"([^\"]+)\"").matcher(s);
        if (!pm.find()) return;
        String pkg = pm.group(1).replace('.', '/') + "/";
        java.util.regex.Matcher lm = java.util.regex.Pattern.compile("\"(mixins|client|server)\"\\s*:\\s*\\[([^\\]]*)\\]").matcher(s);
        while (lm.find()) {
            java.util.regex.Matcher q = java.util.regex.Pattern.compile("\"([^\"]+)\"").matcher(lm.group(2));
            while (q.find()) into.add(pkg + q.group(1).replace('.', '/'));
        }
    }

    static final String MIX = "Lorg/spongepowered/asm/mixin/Mixin;", SHADOW = "Lorg/spongepowered/asm/mixin/Shadow;";
    private static String mixin_miss(ClassNode c) {
        List<String> targets = new java.util.ArrayList<>();
        for (List<org.objectweb.asm.tree.AnnotationNode> l : java.util.Arrays.asList(c.visibleAnnotations, c.invisibleAnnotations)) if (l != null)
            for (org.objectweb.asm.tree.AnnotationNode a : l) if (a.desc.equals(MIX) && a.values != null)
                for (int i = 0; i + 1 < a.values.size(); i += 2) if (a.values.get(i + 1) instanceof List)
                    for (Object o : (List<?>) a.values.get(i + 1)) {
                        if (o instanceof org.objectweb.asm.Type) targets.add(((org.objectweb.asm.Type) o).getInternalName());
                        else if (o instanceof String) targets.add(((String) o).replace('.', '/'));
                    }
        if (targets.size() != 1 || !g7.containsKey(targets.get(0))) return null;
        String t = targets.get(0), who = c.name.substring(c.name.lastIndexOf('/') + 1);
        Map<String, ClassNode> none = new HashMap<>();
        for (org.objectweb.asm.tree.FieldNode f : c.fields) if (ann(f.visibleAnnotations, f.invisibleAnnotations, SHADOW) != null && !has(none, t, f.name, f.desc, false) && old_could(none, t, f.name, f.desc, false))
            return "its mixin " + who + " shadows " + t.substring(t.lastIndexOf('/') + 1) + "." + f.name + ", not there";
        for (org.objectweb.asm.tree.MethodNode m : c.methods) {
            if (ann(m.visibleAnnotations, m.invisibleAnnotations, SHADOW) != null) {
                if (!has(none, t, m.name, m.desc, true) && old_could(none, t, m.name, m.desc, true)) return "its mixin " + who + " shadows " + t.substring(t.lastIndexOf('/') + 1) + "." + m.name + m.desc + ", not there";
                continue;
            }
            for (List<org.objectweb.asm.tree.AnnotationNode> l : java.util.Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) if (l != null)
                for (org.objectweb.asm.tree.AnnotationNode a : l) {
                    if (!a.desc.startsWith("Lorg/spongepowered/asm/mixin/injection/") || a.values == null) continue;
                    boolean soft = false;
                    List<?> names = null;
                    for (int i = 0; i + 1 < a.values.size(); i += 2) {
                        if (a.values.get(i).equals("require") && Integer.valueOf(0).equals(a.values.get(i + 1))) soft = true;
                        if (a.values.get(i).equals("method") && a.values.get(i + 1) instanceof List) names = (List<?>) a.values.get(i + 1);
                    }
                    if (soft || names == null || names.size() != 1 || !(names.get(0) instanceof String)) continue;
                    String s = (String) names.get(0);
                    int par = s.indexOf('(');
                    if (par <= 0 || s.contains("*") || s.startsWith("L")) continue;
                    if (!has(none, t, s.substring(0, par), s.substring(par), true) && old_could(none, t, s.substring(0, par), s.substring(par), true)) return "its mixin " + who + " hooks " + t.substring(t.lastIndexOf('/') + 1) + "." + s + ", not there";
                }
        }
        return null;
    }
    private static org.objectweb.asm.tree.AnnotationNode ann(List<org.objectweb.asm.tree.AnnotationNode> a, List<org.objectweb.asm.tree.AnnotationNode> b, String desc) {
        for (List<org.objectweb.asm.tree.AnnotationNode> l : java.util.Arrays.asList(a, b)) if (l != null) for (org.objectweb.asm.tree.AnnotationNode x : l) if (x.desc.equals(desc)) return x;
        return null;
    }

    public static boolean NO_CLIENT;
    private static boolean client_side(String n) { return NO_CLIENT && n.startsWith("net/minecraft/client/") || NO_SERVER && n.startsWith("net/minecraft/server/"); }
    private static boolean NO_SERVER;
    private static boolean gone(Map<String, ClassNode> mine, String n) { return Vt.game(n) && !client_side(n) && !g7.containsKey(n) && !mine.containsKey(n); }
    private static final Set<String> OBJECT = new HashSet<>(java.util.Arrays.asList("equals", "hashCode", "toString", "getClass", "clone", "notify", "notifyAll", "wait", "finalize"));

    private static String over_final(Map<String, ClassNode> mine, ClassNode c) {
        for (org.objectweb.asm.tree.MethodNode m : c.methods) {
            if ((m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE)) != 0 || m.name.startsWith("<")) continue;
            Set<String> seen = new HashSet<>();
            for (String o = c.superName; o != null && seen.add(o); ) {
                ClassNode p = mine.containsKey(o) ? mine.get(o) : g7.get(o);
                if (p == null) break;
                if (!mine.containsKey(o)) for (org.objectweb.asm.tree.MethodNode pm : p.methods)
                    if (pm.name.equals(m.name) && pm.desc.equals(m.desc) && (pm.access & Opcodes.ACC_FINAL) != 0 && (pm.access & Opcodes.ACC_PRIVATE) == 0)
                        return o + "." + m.name + m.desc + " (final here)";
                o = p.superName;
            }
        }
        return null;
    }
    private static boolean has(Map<String, ClassNode> mine, String owner, String name, String desc, boolean method) {
        if (owner.startsWith("[")) return true;
        java.util.ArrayDeque<String> q = new java.util.ArrayDeque<>();
        Set<String> seen = new HashSet<>();
        q.add(owner);
        boolean game_seen = false;
        while (!q.isEmpty()) {
            String o = q.poll();
            if (!seen.add(o)) continue;
            ClassNode c = mine.containsKey(o) ? mine.get(o) : g7.get(o);
            if (c == null) {
                if (Vt.game(o)) return client_side(o);

                if (!o.equals("java/lang/Object") || method && OBJECT.contains(name)) return true;
                continue;
            }
            game_seen |= Vt.game(o);
            if (method) { for (org.objectweb.asm.tree.MethodNode m : c.methods) if (m.name.equals(name) && m.desc.equals(desc)) return true; }
            else { for (org.objectweb.asm.tree.FieldNode f : c.fields) if (f.name.equals(name) && f.desc.equals(desc)) return true; }
            if (c.superName != null) q.add(c.superName);
            if (c.interfaces != null) q.addAll(c.interfaces);
        }

        return !game_seen;
    }

    static boolean has_layer() { return shim != null && shim.containsKey("openhouse/bta/net/minecraft/core/block/BlockLogic"); }

    private static void maps(List<File> game, Consumer<String> log) throws IOException {
        String key = game.toString();
        if (g7 != null && key.equals(g7_key)) return;

        StringBuilder jars = new StringBuilder();
        for (File f : game) if (f != null && f.isFile()) jars.append(jars.length() == 0 ? "" : ";").append(f.getPath());
        Map<String, ClassNode> g = jars.length() == 0 ? new HashMap<>() : Vt.load_all(jars.toString());

        List<String> libs = new java.util.ArrayList<>();
        if (COPY.equals("8")) for (String p : Vt.KNOWN_LIBS) if (!Vt.own_copy(p)) for (String n : g.keySet()) if (n.startsWith(p)) { libs.add(p); break; }
        Vt.libs(libs.toArray(new String[0]));
        Vt.GAME_JARS.clear();
        for (File f : game) if (f != null && f.isFile()) Vt.GAME_JARS.add(f.getPath());
        Passes.see(g);
        g7 = g; simple73 = null;
        g7_key = key;

        try {
            Object fl = Class.forName("net.fabricmc.loader.api.FabricLoader").getMethod("getInstance").invoke(null);
            Object mr = fl.getClass().getMethod("getMappingResolver").invoke(fl);
            Vt.AW_NS = (String) mr.getClass().getMethod("getCurrentRuntimeNamespace").invoke(mr);
        } catch (Throwable ignored) { }
        shim = own_shims();
        if (NO_CLIENT) no_base(g);
        log.accept("translator ready: " + g.size() + " game classes, " + shim.size() + " stand-ins");
    }

    private static void no_base(Map<String, ClassNode> g) {
        Map<String, Boolean> memo = new HashMap<>();
        List<String> out = new java.util.ArrayList<>();
        for (String n : shim.keySet()) if (Vt.game(n) && baseless(n, g, memo)) out.add(n);
        shim.keySet().removeAll(out);
    }
    private static boolean baseless(String n, Map<String, ClassNode> g, Map<String, Boolean> memo) {
        Boolean was = memo.get(n);
        if (was != null) return was;
        memo.put(n, false);
        ClassNode c = shim.containsKey(n) ? shim.get(n) : g.get(n);
        boolean r = c == null ? client_side(n) : c.superName != null && baseless(c.superName, g, memo);
        if (c != null && c.interfaces != null) for (String i : c.interfaces) r |= baseless(i, g, memo);
        memo.put(n, r);
        return r;
    }

    private static Map<String, ClassNode> own_shims() throws IOException {
        Map<String, ClassNode> m = new HashMap<>();
        File me;
        try { me = new File(Live.class.getProtectionDomain().getCodeSource().getLocation().toURI()); }
        catch (Exception e) { throw new IOException("can't find OpenHouse's own jar: " + e); }
        Remapper back = new Remapper() {
            @Override public String map(String n) {
                if (n.startsWith(V + "bta/")) return "openhouse/bta/" + n.substring(V.length() + 4);
                if (n.startsWith(V + "shim/")) return n.substring(V.length() + 5);
                if (n.startsWith(V + "joml/")) return "org/joml/" + n.substring(V.length() + 5);
                if (n.startsWith(V)) return "openhouse/v7/" + n.substring(V.length());
                return n;
            }
        };
        try (ZipFile z = new ZipFile(me)) {
            for (Enumeration<? extends ZipEntry> e = z.entries(); e.hasMoreElements(); ) {
                ZipEntry en = e.nextElement();
                String n = en.getName();
                if (!n.startsWith(V) || !n.endsWith(".class") || n.startsWith(V + "stub/") || n.startsWith(V + "gen/")) continue;
                try (InputStream s = z.getInputStream(en)) {
                    ClassNode c = new ClassNode();
                    new ClassReader(s.readAllBytes()).accept(new ClassRemapper(c, back), ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                    m.put(c.name, c);
                }
            }
        }
        return m;
    }

    static String mod_id(File jar) {
        try (ZipFile z = new ZipFile(jar)) {
            ZipEntry e = z.getEntry("fabric.mod.json");
            if (e != null) try (InputStream s = z.getInputStream(e)) {
                String j = new String(s.readAllBytes(), StandardCharsets.UTF_8);
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"id\"\\s*:\\s*\"([^\"]+)\"").matcher(j);
                if (m.find()) return m.group(1);
            }
        } catch (IOException ignored) { }
        return jar.getName().replaceAll("[-+].*", "").replaceAll("\\.jar$", "");
    }

    static byte[] own_copy(byte[] jar) throws IOException {
        if (!COPY.equals("8")) return jar;
        boolean any = false;
        Map<String, byte[]> m = new LinkedHashMap<>();
        try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(jar))) {
            for (ZipEntry e; (e = z.getNextEntry()) != null; ) {
                if (e.isDirectory()) continue;
                byte[] b = z.readAllBytes();
                String n = e.getName();
                if (n.startsWith("META-INF/jars/") && n.endsWith(".jar")) { byte[] in = own_copy(b); any |= in != b; m.put(n, in); continue; }
                if (n.endsWith(".class") && !n.startsWith("META-INF/")) {
                    String nn = own_name(n.substring(0, n.length() - 6));
                    byte[] out = own_class(b);
                    any |= out != b || !nn.equals(n.substring(0, n.length() - 6));
                    m.put(nn + ".class", out);
                    continue;
                }
                if (n.endsWith(".json") || n.endsWith(".txt") || n.endsWith(".properties") || n.startsWith("META-INF/services/")) {
                    String t = new String(b, StandardCharsets.UTF_8), u = own_text(t, n.equals("fabric.mod.json"));
                    if (!u.equals(t)) { any = true; b = u.getBytes(StandardCharsets.UTF_8); }
                }
                m.put(own_name(n), b);
            }
        }
        return any ? zip(m) : jar;
    }

    public static final String[][] OLD_ID = { { "useless/dragonfly/", "dragonfly", "dragonfly71", "7.1" },
        { "org/useless/dragonfly/model/ org/useless/dragonfly/helper/ org/useless/dragonfly/utilities/ org/useless/dragonfly/debug/ org/useless/dragonfly/mixins/mixin/ org/useless/dragonfly/DragonFly",
            "dragonfly", "dragonfly72", "7.2" } };

    public static String[] old_of(String cls) {
        for (String[] w : Vt.OWN_COPY) if (cls.startsWith(w[1])) cls = w[0] + cls.substring(w[1].length());
        for (String[] o : OLD_ID) if (old_of(o, cls)) return o;
        return null;
    }
    private static boolean old_of(String[] o, String cls) {
        for (String p : o[0].split(" ")) if (cls.startsWith(p)) return true;
        return false;
    }
    static byte[] old_id(byte[] jar) throws IOException {
        if (COPY.equals("8") || COPY.equals("7")) {
            for (String[] o : OLD_ID) jar = old_id(jar, o);
            jar = unused(jar);
        }
        return jar;
    }

    static byte[] unused(byte[] jar) throws IOException {
        Map<String, byte[]> m = new LinkedHashMap<>();
        boolean any = false, uses = false;
        try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(jar))) {
            for (ZipEntry e; (e = z.getNextEntry()) != null; ) {
                if (e.isDirectory()) continue;
                byte[] b = z.readAllBytes();
                String n = e.getName();
                if (n.startsWith("META-INF/jars/") && n.endsWith(".jar")) { byte[] in = unused(b); any |= in != b; b = in; }
                else if (n.endsWith(".class")) uses |= new String(b, StandardCharsets.ISO_8859_1).contains("useless/dragonfly/");
                m.put(n, b);
            }
        }
        byte[] j = m.get("fabric.mod.json");
        if (!uses && j != null) {
            String t = new String(j, StandardCharsets.UTF_8), was = t;
            String dep = "\"" + OLD_ID[0][1] + "\"\\s*:\\s*(\"[^\"]*\"|\\[[^\\]]*\\])";
            t = t.replaceAll(",\\s*" + dep, "").replaceAll(dep + "\\s*,?", "");
            if (!t.equals(was)) { m.put("fabric.mod.json", t.getBytes(StandardCharsets.UTF_8)); any = true; }
        }
        return any ? zip(m) : jar;
    }
    private static byte[] old_id(byte[] jar, String[] o) throws IOException {
        Map<String, byte[]> m = new LinkedHashMap<>();
        boolean it = false, any = false;
        boolean[] on = new boolean[1];
        Remapper look = new Remapper() { @Override public String map(String n) { on[0] |= old_of(n) == o; return n; } };
        try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(jar))) {
            for (ZipEntry e; (e = z.getNextEntry()) != null; ) {
                if (e.isDirectory()) continue;
                byte[] b = z.readAllBytes();
                String n = e.getName();
                if (n.startsWith("META-INF/jars/") && n.endsWith(".jar")) { byte[] in = old_id(b, o); any |= in != b; b = in; }
                else if (n.endsWith(".class") && !n.startsWith("META-INF/") && new String(b, StandardCharsets.ISO_8859_1).contains("useless/dragonfly/")) {
                    it |= old_of(n) == o;
                    new ClassReader(b).accept(new ClassRemapper(new ClassNode(), look), 0);
                }
                m.put(n, b);
            }
        }
        if (!on[0]) return any ? zip(m) : jar;
        Map<String, byte[]> out = new LinkedHashMap<>();
        Map<String, String> moved = new LinkedHashMap<>();

        if (it) for (String n : m.keySet()) if (n.indexOf('/') < 0 && n.endsWith(".json") && n.startsWith(o[1])) moved.put(n, o[2] + n.substring(o[1].length()));
        for (Map.Entry<String, byte[]> e : m.entrySet()) {
            String n = e.getKey();
            byte[] b = e.getValue();
            if (n.indexOf('/') < 0 && n.endsWith(".json")) {
                String t = new String(b, StandardCharsets.UTF_8);
                for (Map.Entry<String, String> r : moved.entrySet()) t = t.replace("\"" + r.getKey() + "\"", "\"" + r.getValue() + "\"");
                if (n.equals("fabric.mod.json")) {
                    if (it) t = t.replaceFirst("(\"id\"\\s*:\\s*)\"" + o[1] + "\"", "$1\"" + o[2] + "\"");
                    t = t.replaceAll("\"" + o[1] + "\"(\\s*:)", "\"" + o[2] + "\"$1");
                }
                b = t.getBytes(StandardCharsets.UTF_8);
            } else if (n.endsWith(".class")) b = asks_id(b, o);
            out.put(moved.getOrDefault(n, n), b);
        }
        return zip(out);
    }

    private static byte[] asks_id(byte[] b, String[] o) {
        String s = new String(b, StandardCharsets.ISO_8859_1);
        if (!s.contains("getModContainer") && !s.contains("isModLoaded")) return b;
        ClassNode c = new ClassNode();
        new ClassReader(b).accept(c, 0);
        boolean hit = false;
        for (org.objectweb.asm.tree.MethodNode mn : c.methods) for (org.objectweb.asm.tree.AbstractInsnNode i : mn.instructions) {
            if (!(i instanceof org.objectweb.asm.tree.MethodInsnNode) || !(i.getPrevious() instanceof org.objectweb.asm.tree.LdcInsnNode)) continue;
            String mname = ((org.objectweb.asm.tree.MethodInsnNode) i).name;
            org.objectweb.asm.tree.LdcInsnNode l = (org.objectweb.asm.tree.LdcInsnNode) i.getPrevious();
            if ((mname.equals("getModContainer") || mname.equals("isModLoaded")) && o[1].equals(l.cst)) { l.cst = o[2]; hit = true; }
        }
        if (!hit) return b;
        ClassWriter w = new ClassWriter(0);
        c.accept(w);
        return w.toByteArray();
    }

    public static final String PACK_DF7 = "openhouse-v7-dragonfly.jar";
    static final String[] DF17 = { "https://cdn.modrinth.com/data/tMPSPoBa/versions/lBkto7ay/dragonfly-1.7.0-alpha.7-7.3_04.jar",
        "236887b3005c4bd59f272b5ee2641dacdb10071590c8b00636148d78f64b499c43ed2eaacbd8ba371fae3994ed46c149452e625b4e567df9d7ce24cb2b74220b" };
    public static boolean df7_wanted(List<File> pack_jars) {

        if (!Up.DF71) return false;
        for (File f : pack_jars) if (f.isFile()) try (ZipFile z = new ZipFile(f)) {
            for (Enumeration<? extends ZipEntry> e = z.entries(); e.hasMoreElements(); ) if (e.nextElement().getName().startsWith("org/useless/dragonfly/models/")) return false;
        } catch (IOException ignored) { }
        return true;
    }
    public static void df7(File cache, File out, Consumer<String> now) throws IOException {
        cache.mkdirs();
        File f = new File(cache, DF17[0].substring(DF17[0].lastIndexOf('/') + 1));
        byte[] jar = f.isFile() ? Files.readAllBytes(f.toPath()) : null;
        if (jar == null || !DF17[1].equals(sha512(jar))) {
            now.accept("Getting " + f.getName());
            jar = maven(DF17[0]);
            if (!DF17[1].equals(sha512(jar))) throw new IOException(f.getName() + " from Modrinth isn't the file it should be");
            Files.write(f.toPath(), jar);
        }
        Files.write(out.toPath(), jar);
    }
    static String sha512(byte[] b) {
        try {
            StringBuilder s = new StringBuilder();
            for (byte x : java.security.MessageDigest.getInstance("SHA-512").digest(b)) s.append(Character.forDigit(x >> 4 & 15, 16)).append(Character.forDigit(x & 15, 16));
            return s.toString();
        } catch (java.security.NoSuchAlgorithmException e) { return ""; }
    }

    public static String pack_id(String id, File jar) {
        for (String[] o : OLD_ID) if (o[1].equals(id)) try (ZipFile z = new ZipFile(jar)) {
            for (Enumeration<? extends ZipEntry> e = z.entries(); e.hasMoreElements(); ) if (old_of(e.nextElement().getName()) == o) return o[2];
        } catch (IOException ignored) { }
        return id;
    }
    static String own_name(String n) {
        for (String[] o : Vt.OWN_COPY) if (n.startsWith(o[0])) return o[1] + n.substring(o[0].length());
        return n;
    }
    static String own_text(String t, boolean mod_json) {
        for (String[] o : Vt.OWN_COPY) {
            t = t.replace(o[0], o[1]).replace(o[0].replace('/', '.'), o[1].replace('/', '.'));
            if (mod_json) t = t.replaceAll("(\"id\"\\s*:\\s*)\"" + java.util.regex.Pattern.quote(o[2]) + "\"", "$1\"" + o[3] + "\"")
                    .replaceAll("\"" + java.util.regex.Pattern.quote(o[2]) + "\"(\\s*:)", "\"" + o[3] + "\"$1");
        }
        return t;
    }
    static byte[] own_class(byte[] b) {
        boolean hit = false;
        String s = new String(b, StandardCharsets.ISO_8859_1);
        for (String[] o : Vt.OWN_COPY) hit |= s.contains(o[0]) || s.contains(o[0].replace('/', '.'));
        if (!hit) return b;
        ClassNode c = new ClassNode();
        new ClassReader(b).accept(new org.objectweb.asm.commons.ClassRemapper(c, new Remapper() {
            @Override public String map(String n) { return own_name(n); }
            @Override public Object mapValue(Object v) { return v instanceof String ? own_text((String) v, false) : super.mapValue(v); }
        }), 0);
        for (org.objectweb.asm.tree.MethodNode mn : c.methods) for (List<org.objectweb.asm.tree.AnnotationNode> l : java.util.Arrays.asList(mn.visibleAnnotations, mn.invisibleAnnotations)) if (l != null) for (org.objectweb.asm.tree.AnnotationNode a : l) fix_ann(a, t -> own_text(t, false));
        for (List<org.objectweb.asm.tree.AnnotationNode> l : java.util.Arrays.asList(c.visibleAnnotations, c.invisibleAnnotations)) if (l != null) for (org.objectweb.asm.tree.AnnotationNode a : l) fix_ann(a, t -> own_text(t, false));
        ClassWriter w = new ClassWriter(0);
        c.accept(w);
        return w.toByteArray();
    }

    private static byte[] beta7(byte[] jar) throws IOException {
        Map<String, byte[]> m = new LinkedHashMap<>();
        try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(jar))) {
            for (ZipEntry e; (e = z.getNextEntry()) != null; ) if (!e.isDirectory()) m.put(e.getName(), e.getName().endsWith(".class") ? pool7(z.readAllBytes()) : z.readAllBytes());
        }
        return zip(m);
    }
    private static final java.util.regex.Pattern GAME7 = java.util.regex.Pattern.compile("(?<!/)net/minecraft/[\\w/$]+");
    private static byte[] pool7(byte[] b) throws IOException {
        java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream(b.length + 4096);
        java.io.DataOutputStream d = new java.io.DataOutputStream(o);
        int n = (b[8] & 255) << 8 | b[9] & 255, p = 10;
        d.write(b, 0, 10);
        for (int i = 1; i < n; i++) {
            int t = b[p];
            if (t == 1) {
                int k = (b[p + 1] & 255) << 8 | b[p + 2] & 255;
                String s = new String(b, p + 3, k, StandardCharsets.ISO_8859_1), was = s;
                s = s.replace("openhouse/mod/", "openhouse/mod7/").replace("openhouse.mod.", "openhouse.mod7.");
                if (s.contains("net/minecraft/")) s = GAME7.matcher(s).replaceAll(x -> java.util.regex.Matcher.quoteReplacement((shim.containsKey(x.group()) ? V + "shim/" : "") + x.group()));
                if (s.contains("org/joml/")) s = s.replaceAll("(?<!/)org/joml/", V + "joml/");
                byte[] u = s.equals(was) ? null : s.getBytes(StandardCharsets.ISO_8859_1);
                if (u != null && u.length < 65536) { d.writeByte(1); d.writeShort(u.length); d.write(u); } else d.write(b, p, 3 + k);
                p += 3 + k;
                continue;
            }
            int k = t == 7 || t == 8 || t == 16 || t == 19 || t == 20 ? 3 : t == 15 ? 4 : t == 5 || t == 6 ? 9 : 5;
            d.write(b, p, k);
            p += k;
            if (t == 5 || t == 6) i++;
        }
        d.write(b, p, b.length - p);
        return o.toByteArray();
    }

    static Map<String, byte[]> remap_jar(byte[] jar, Remapper r) throws IOException {
        Map<String, byte[]> m = new LinkedHashMap<>();
        try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(jar))) {
            for (ZipEntry e; (e = z.getNextEntry()) != null; ) {
                if (e.isDirectory()) continue;
                byte[] b = z.readAllBytes();
                String n = e.getName();
                if (n.endsWith(".class") && !n.startsWith("META-INF/")) m.put(r.map(n.substring(0, n.length() - 6)) + ".class", remap(b, r));
                else if (n.startsWith("META-INF/jars/") && n.endsWith(".jar")) m.put(n, zip(remap_jar(b, r)));
                else m.put(n, b);
            }
        }
        return m;
    }

    static final java.util.regex.Pattern BLOCK_NAME = java.util.regex.Pattern.compile("(net[/.]minecraft[/.]core[/.]block[/.][A-Za-z0-9_$]+)|openhouse[/.]bta[/.]");
    static byte[] layer_strings(byte[] b) {
        ClassNode c = new ClassNode();
        new ClassReader(b).accept(c, 0);
        boolean[] hit = { false };
        java.util.function.UnaryOperator<String> fix = str -> {
            java.util.regex.Matcher m = BLOCK_NAME.matcher(str);
            StringBuilder o = new StringBuilder();
            while (m.find()) {
                String g = m.group(), rep = g;
                boolean dots = g.indexOf('.') >= 0;
                if (m.group(1) != null) {
                    String slash = g.replace('.', '/');
                    if (shim.containsKey("openhouse/bta/" + slash)) rep = V + "bta/" + slash;
                } else rep = V + "bta/";
                if (dots) rep = rep.replace('/', '.');
                if (!rep.equals(g)) hit[0] = true;
                m.appendReplacement(o, java.util.regex.Matcher.quoteReplacement(rep));
            }
            m.appendTail(o);
            return o.toString();
        };
        java.util.List<java.util.List<org.objectweb.asm.tree.AnnotationNode>> all = new java.util.ArrayList<>();
        all.add(c.visibleAnnotations); all.add(c.invisibleAnnotations);
        for (org.objectweb.asm.tree.MethodNode m : c.methods) { all.add(m.visibleAnnotations); all.add(m.invisibleAnnotations); }
        for (org.objectweb.asm.tree.FieldNode f : c.fields) { all.add(f.visibleAnnotations); all.add(f.invisibleAnnotations); }
        for (java.util.List<org.objectweb.asm.tree.AnnotationNode> l : all) if (l != null) for (org.objectweb.asm.tree.AnnotationNode a : l) fix_ann(a, fix);
        if (!hit[0]) return b;
        ClassWriter w = new ClassWriter(0);
        c.accept(w);
        return w.toByteArray();
    }

    static final java.util.regex.Pattern GAME_NAME = java.util.regex.Pattern.compile("(?<![/.])net([/.])minecraft\\1[\\w$]+(?:\\1[\\w$]+)*");
    static byte[] shim_strings(byte[] b) {
        ClassNode c = new ClassNode();
        new ClassReader(b).accept(c, 0);
        boolean[] hit = { false };
        java.util.function.UnaryOperator<String> fix = str -> {
            if (str.indexOf("minecraft") < 0) return str;
            java.util.regex.Matcher m = GAME_NAME.matcher(str);
            StringBuilder o = new StringBuilder();
            while (m.find()) {
                String g = m.group(), slash = g.replace('.', '/'), rep = g;
                if (shim.containsKey(slash)) {
                    rep = V + "shim/" + slash;
                    if (g.indexOf('.') >= 0) rep = rep.replace('/', '.');
                    hit[0] = true;
                }
                m.appendReplacement(o, java.util.regex.Matcher.quoteReplacement(rep));
            }
            m.appendTail(o);
            return o.toString();
        };
        java.util.List<java.util.List<org.objectweb.asm.tree.AnnotationNode>> all = new java.util.ArrayList<>();
        all.add(c.visibleAnnotations); all.add(c.invisibleAnnotations);
        for (org.objectweb.asm.tree.MethodNode m : c.methods) { all.add(m.visibleAnnotations); all.add(m.invisibleAnnotations); }
        for (org.objectweb.asm.tree.FieldNode f : c.fields) { all.add(f.visibleAnnotations); all.add(f.invisibleAnnotations); }
        for (java.util.List<org.objectweb.asm.tree.AnnotationNode> l : all) if (l != null) for (org.objectweb.asm.tree.AnnotationNode a : l) fix_ann(a, fix);
        if (!hit[0]) return b;
        ClassWriter w = new ClassWriter(0);
        c.accept(w);
        return w.toByteArray();
    }
    @SuppressWarnings("unchecked")
    static void fix_ann(org.objectweb.asm.tree.AnnotationNode a, java.util.function.UnaryOperator<String> fix) {
        if (a.values == null) return;
        for (int i = 1; i < a.values.size(); i += 2) a.values.set(i, fix_val(a.values.get(i), fix));
    }
    @SuppressWarnings("unchecked")
    static Object fix_val(Object v, java.util.function.UnaryOperator<String> fix) {
        if (v instanceof String) return fix.apply((String) v);
        if (v instanceof org.objectweb.asm.tree.AnnotationNode) { fix_ann((org.objectweb.asm.tree.AnnotationNode) v, fix); return v; }
        if (v instanceof java.util.List) { java.util.List<Object> l = new java.util.ArrayList<>((java.util.List<Object>) v); for (int i = 0; i < l.size(); i++) l.set(i, fix_val(l.get(i), fix)); return l; }
        return v;
    }

    static byte[] remap(byte[] b, Remapper r) {
        ClassWriter w = new ClassWriter(0);
        new ClassReader(b).accept(new ClassRemapper(w, r), 0);
        return w.toByteArray();
    }

    static byte[] zip(Map<String, byte[]> files) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        try (ZipOutputStream z = new ZipOutputStream(b)) { put(z, files); }
        return b.toByteArray();
    }

    static void write(File f, Map<String, byte[]> files) throws IOException {
        try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(f))) { put(z, files); }
    }

    private static void put(ZipOutputStream z, Map<String, byte[]> files) throws IOException {
        Set<String> dirs = new TreeSet<>();
        for (String k : files.keySet()) for (int i = k.indexOf('/'); i > 0; i = k.indexOf('/', i + 1)) dirs.add(k.substring(0, i + 1));
        for (String d : dirs) { z.putNextEntry(new ZipEntry(d)); z.closeEntry(); }
        for (Map.Entry<String, byte[]> e : files.entrySet()) {
            z.putNextEntry(new ZipEntry(e.getKey()));
            z.write(e.getValue());
            z.closeEntry();
        }
    }
}
