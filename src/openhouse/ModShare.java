package openhouse;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public final class ModShare {
    public static final class Mod {
        public final String id, version, name, environment, file, sha256;
        public final long size;
        public transient File path;

        Mod(String id, String version, String name, String environment, String file, String sha256, long size) {
            this.id = id; this.version = version; this.name = name; this.environment = environment;
            this.file = file; this.sha256 = sha256; this.size = size;
        }
    }

    private ModShare() { }

    public static List<Mod> scan(File modsFolder) {
        File[] files = modsFolder.listFiles((d, n) -> n.toLowerCase().endsWith(".jar"));
        if (files == null) return new ArrayList<>();
        Arrays.sort(files);
        return scanFiles(Arrays.asList(files));
    }

    public static List<Mod> scanFiles(List<File> files) {
        List<Mod> out = new ArrayList<>();
        for (File jar : files) {
            try {
                File o = new File(jar.getPath() + ".oh8"), f = o.isFile() ? o : jar;
                if (f == jar && translated(jar)) continue;
                String id = null, version = null, name = null, env = "*";
                try (ZipFile z = new ZipFile(f)) {
                    ZipEntry e = z.getEntry("fabric.mod.json");

                    ZipEntry mf = e == null ? z.getEntry("META-INF/MANIFEST.MF") : null;
                    if (mf != null) try (InputStream in = z.getInputStream(mf)) { if (new java.util.jar.Manifest(in).getMainAttributes().getValue("Main-Class") != null) continue; }
                    if (e != null) {
                        try (InputStream in = z.getInputStream(e)) {
                            Map<String, Object> m = Json.obj(Json.parse(new String(readAll(in), StandardCharsets.UTF_8)));
                            if (m != null) {
                                id = Json.str(m.get("id"));
                                version = Json.str(m.get("version"));
                                name = Json.str(m.get("name"));
                                if (Json.str(m.get("environment")) != null) env = Json.str(m.get("environment"));

                                Map<String, Object> cu = Json.obj(m.get("custom"));
                                if (cu != null && Boolean.TRUE.equals(cu.get("openhouse:host_only"))) env = "server";
                            }
                        } catch (RuntimeException badJson) {

                        }
                    }
                }
                if ("server".equals(env)) continue;
                String sha = Rtc.sha256(f);
                Mod m = new Mod(id != null ? id : jar.getName(), version != null ? version : sha.substring(0, 12),
                        name != null ? name : (id != null ? id : jar.getName()), env, jar.getName(), sha, f.length());
                m.path = f;
                out.add(m);
            } catch (IOException e) {

            }
        }
        return out;
    }

    public static boolean translated(File jar) {
        try (ZipFile z = new ZipFile(jar)) { return z.getEntry("META-INF/openhouse-rube.properties") != null; }
        catch (IOException e) { return false; }
    }

    public static String malware(File jar) { return ModScan.jar(jar); }

    public static Mod extra(File f, String id, String name) throws IOException {
        String sha = Rtc.sha256(f);
        Mod m = new Mod(id, sha.substring(0, 12), name, "*", f.getName(), sha, f.length());
        m.path = f;
        return m;
    }

    public static final String TEXTURE_PACK = "openhouse:texturepack";

    public static Mod texturePack(File f) throws IOException {
        String sha = Rtc.sha256(f);
        String clean = f.getName().replaceAll("[^A-Za-z0-9._+\\-]", "_");
        if (clean.length() > 120) clean = clean.substring(clean.length() - 120);
        Mod m = new Mod(TEXTURE_PACK, sha.substring(0, 12), f.getName(), "*", clean, sha, f.length());
        m.path = f;
        return m;
    }

    public static boolean built_pack(File dir) {
        File[] s = dir == null ? null : dir.listFiles((d, n) -> n.endsWith("-source.txt"));
        return s != null && s.length > 0;
    }

    public static File zip_pack(File pack, File out) throws IOException {
        List<File> fs = new ArrayList<>();
        java.util.ArrayDeque<File> todo = new java.util.ArrayDeque<>();
        todo.add(pack);
        long bytes = 0, newest = 0;
        while (!todo.isEmpty()) {
            File[] in = todo.poll().listFiles();
            if (in == null) continue;
            for (File f : in) {
                if (f.isDirectory()) { todo.add(f); continue; }
                fs.add(f); bytes += f.length(); newest = Math.max(newest, f.lastModified());
                if (bytes > ORIGINAL_MAX) return null;
            }
        }
        if (fs.isEmpty()) return null;
        String sig = fs.size() + "|" + bytes + "|" + newest;
        out.mkdirs();
        File z = new File(out, pack.getName() + ".zip"), sf = new File(out, pack.getName() + ".sig");
        try { if (z.isFile() && sf.isFile() && sig.equals(new String(java.nio.file.Files.readAllBytes(sf.toPath()), StandardCharsets.UTF_8))) return z; }
        catch (IOException ignored) { }
        String root = pack.getCanonicalPath();
        fs.sort(null);
        File tmp = new File(out, pack.getName() + ".zip.tmp");
        try (java.util.zip.ZipOutputStream zo = new java.util.zip.ZipOutputStream(new FileOutputStream(tmp))) {
            for (File f : fs) {
                String rel = f.getCanonicalPath().substring(root.length() + 1).replace('\\', '/');
                ZipEntry e = new ZipEntry(rel);
                e.setTime(f.lastModified());
                zo.putNextEntry(e);
                java.nio.file.Files.copy(f.toPath(), zo);
                zo.closeEntry();
            }
        }
        java.nio.file.Files.move(tmp.toPath(), z.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        java.nio.file.Files.write(sf.toPath(), sig.getBytes(StandardCharsets.UTF_8));
        return z;
    }

    public static java.util.Set<String> pack_spaces(File pack) {
        java.util.Set<String> out = new java.util.HashSet<>();
        if (pack.isDirectory()) {
            File[] ns = new File(pack, "assets").listFiles(File::isDirectory);
            if (ns != null) for (File d : ns) out.add(d.getName().toLowerCase(java.util.Locale.ROOT));
            return out;
        }
        try (ZipFile z = new ZipFile(pack)) {
            java.util.Enumeration<? extends ZipEntry> en = z.entries();
            while (en.hasMoreElements()) {
                String n = en.nextElement().getName().replace('\\', '/');
                if (!n.startsWith("assets/")) continue;
                int s = n.indexOf('/', 7);
                if (s > 7) out.add(n.substring(7, s).toLowerCase(java.util.Locale.ROOT));
            }
        } catch (IOException | RuntimeException ignored) { }
        return out;
    }

    public static final String PACKS_ON = "openhouse:packson";
    public static Mod packs_on(List<String> names, File f) throws IOException {
        String list = String.join("\n", names);
        java.nio.file.Files.write(f.toPath(), list.getBytes(StandardCharsets.UTF_8));
        return extra(f, PACKS_ON, list);
    }

    public static List<Mod> texturePacks(File dir) {
        List<Mod> out = new ArrayList<>();
        File[] zips = dir.listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".zip"));
        if (zips == null) return out;
        Arrays.sort(zips);
        for (File z : zips) {
            try { if (z.isFile()) out.add(texturePack(z)); } catch (IOException ignored) { }
        }
        return out;
    }

    public static final String ORIGINAL = "openhouse:original";
    public static final long ORIGINAL_MAX = 200L << 20, ORIGINALS_TOTAL = 400L << 20;
    static final int STAMP_MAX_FILES = 64;

    public static Mod original(File f) throws IOException {
        String sha = Rtc.sha256(f);
        String clean = f.getName().replaceAll("[^A-Za-z0-9._+\\-]", "_");
        if (clean.length() > 110) clean = clean.substring(clean.length() - 110);
        Mod m = new Mod(ORIGINAL, sha.substring(0, 12), f.getName(), "*", clean + ".orig", sha, f.length());
        m.path = f;
        return m;
    }

    static boolean is_mod(File f) {
        if (!f.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".jar")) return false;
        try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(f)) { return z.getEntry("fabric.mod.json") != null; }
        catch (IOException | RuntimeException e) { return false; }
    }

    public static java.util.LinkedHashMap<String, File> stamped(File gameDir) {
        java.util.LinkedHashMap<String, File> found = new java.util.LinkedHashMap<>();
        String root;
        try { root = gameDir.getCanonicalPath() + File.separator; } catch (IOException e) { return found; }
        File[] packs = new File(gameDir, "texturepacks").listFiles(File::isDirectory);
        if (packs != null) for (File pack : packs) {
            File[] stamps = pack.listFiles((d, n) -> n.endsWith("-source.txt"));
            if (stamps == null) continue;
            for (File st : stamps) {
                List<String> lines;
                try { lines = java.nio.file.Files.readAllLines(st.toPath(), StandardCharsets.UTF_8); } catch (IOException | RuntimeException e) { continue; }
                if (lines.size() < 3 || lines.size() - 2 > STAMP_MAX_FILES) continue;
                for (String l : lines.subList(2, lines.size())) {
                    int bar = l.indexOf('|');
                    if (bar <= 0) continue;
                    String rel = l.substring(0, bar).trim().replace('\\', '/');
                    String low = rel.toLowerCase(java.util.Locale.ROOT);
                    if (low.startsWith("texturepacks/")) continue;
                    File f = new File(gameDir, rel);

                    if (low.startsWith("mods/") && is_mod(f)) continue;
                    try { if (!f.getCanonicalPath().startsWith(root)) continue; } catch (IOException e) { continue; }
                    if (f.isFile()) found.put(f.getAbsolutePath(), f);
                }
            }
        }
        return found;
    }

    public static List<Mod> originals(File gameDir, File... dirs) { return originals(gameDir, new ArrayList<>(), dirs); }

    public static List<Mod> originals(File gameDir, List<File> extra, File... dirs) {
        java.util.LinkedHashMap<String, File> found = stamped(gameDir);
        for (File f : extra) if (f != null && f.isFile()) found.put(f.getAbsolutePath(), f);
        for (File d : dirs) {
            File[] fs = d == null ? null : d.listFiles(File::isFile);
            if (fs != null) { Arrays.sort(fs); for (File f : fs) found.put(f.getAbsolutePath(), f); }
        }
        List<Mod> out = new ArrayList<>();
        java.util.Set<String> shas = new java.util.HashSet<>();
        long total = 0;
        for (File f : found.values()) {
            if (f.length() <= 0 || f.length() > ORIGINAL_MAX || total + f.length() > ORIGINALS_TOTAL) continue;
            try {
                Mod m = original(f);
                if (!shas.add(m.sha256)) continue;
                total += f.length();
                out.add(m);
            } catch (IOException ignored) { }
        }
        return out;
    }

    public static List<java.util.Set<String>> bridge_keys(List<File> jars) {
        List<java.util.Set<String>> out = new ArrayList<>();
        for (File j : jars) {
            if (j == null || !j.isFile()) continue;
            try (ZipFile z = new ZipFile(j)) {
                java.util.Enumeration<? extends ZipEntry> en = z.entries();
                while (en.hasMoreElements()) {
                    ZipEntry e = en.nextElement();
                    String n = e.getName().toLowerCase(java.util.Locale.ROOT);

                    if (!n.startsWith("assets/") || !n.endsWith(".properties") || n.endsWith("-hashes.properties")) continue;
                    String base = n.substring(n.lastIndexOf('/') + 1);
                    if (!base.startsWith("asset-bridge") && !base.startsWith("asset-sidecar")) continue;
                    java.util.Set<String> keys = new java.util.HashSet<>();
                    try (InputStream in = z.getInputStream(e)) {
                        for (String l : new String(readAll(in), StandardCharsets.UTF_8).split("\r?\n")) {
                            l = l.trim();
                            int eq = l.indexOf('=');
                            if (l.isEmpty() || l.startsWith("#") || eq <= 0) continue;
                            String k = l.substring(0, eq).trim().replace('\\', '/').toLowerCase(java.util.Locale.ROOT);
                            if (k.lastIndexOf('.') > k.lastIndexOf('/')) keys.add(k);
                        }
                    }
                    if (keys.size() >= 3) out.add(keys);
                }
            } catch (IOException | RuntimeException ignored) { }
        }
        return out;
    }

    public static List<File> originals_in(File dir, List<java.util.Set<String>> keys) {
        List<File> out = new ArrayList<>();
        File[] fs = dir == null || keys.isEmpty() ? null : dir.listFiles(File::isFile);
        if (fs == null) return out;
        Arrays.sort(fs);
        for (File f : fs) if (original_of(f, keys)) out.add(f);
        return out;
    }

    public static boolean original_of(File f, List<java.util.Set<String>> keys) {
        if (f == null || !f.isFile() || keys.isEmpty()) return false;
        String n = f.getName().toLowerCase(java.util.Locale.ROOT);
        if (!(n.endsWith(".zip") || n.endsWith(".jar")) || is_mod(f) || f.length() > ORIGINAL_MAX) return false;
        return is_original(f, keys);
    }

    public static boolean beta_mod(File f) {
        if (f == null || !f.isFile() || f.length() > 64L << 20) return false;
        try (InputStream in = new java.io.FileInputStream(f)) { return beta_in(in, 0); }
        catch (IOException | RuntimeException e) { return false; }
    }
    private static boolean beta_in(InputStream in, int deep) throws IOException {
        boolean hit = false;
        java.util.zip.ZipInputStream z = new java.util.zip.ZipInputStream(in);
        for (ZipEntry e; (e = z.getNextEntry()) != null; ) {
            String n = e.getName().toLowerCase(java.util.Locale.ROOT);
            if (n.equals("fabric.mod.json") || n.equals("quilt.mod.json")) return false;
            if (hit) continue;
            if (n.endsWith(".class")) {
                String s = new String(readAll(z), StandardCharsets.ISO_8859_1);
                hit = s.contains("\1\0\7BaseMod") || s.contains("\1\0\11BaseModMp");
            } else if (deep == 0 && (n.endsWith(".zip") || n.endsWith(".jar"))) hit = beta_in(new java.io.ByteArrayInputStream(readAll(z)), 1);
        }
        return hit;
    }

    public static boolean beta_lib(File f, List<File> mods) {
        if (mods.isEmpty() || f.length() > 64L << 20) return false;
        List<String> own = new java.util.ArrayList<>();
        try (ZipFile z = new ZipFile(f)) {
            if (z.getEntry("fabric.mod.json") != null) return false;
            for (java.util.Enumeration<? extends ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
                String n = en.nextElement().getName();
                if (n.endsWith(".class") && n.indexOf('/') < 0 && n.length() > 9) own.add("\1\0" + (char) (n.length() - 6) + n.substring(0, n.length() - 6));
            }
        } catch (IOException e) { return false; }
        if (own.isEmpty()) return false;
        for (File m : mods) try (InputStream in = new java.io.FileInputStream(m)) {
            if (names_one(in, own, 0)) return true;
        } catch (IOException | RuntimeException ignored) { }
        return false;
    }
    private static boolean names_one(InputStream in, List<String> own, int deep) throws IOException {
        java.util.zip.ZipInputStream z = new java.util.zip.ZipInputStream(in);
        for (ZipEntry e; (e = z.getNextEntry()) != null; ) {
            String n = e.getName().toLowerCase(java.util.Locale.ROOT);
            if (n.endsWith(".class")) {
                String s = new String(readAll(z), StandardCharsets.ISO_8859_1);
                for (String o : own) if (s.contains(o)) return true;
            } else if (deep == 0 && (n.endsWith(".zip") || n.endsWith(".jar")) && names_one(new java.io.ByteArrayInputStream(readAll(z)), own, 1)) return true;
        }
        return false;
    }

    static boolean is_original(File f, List<java.util.Set<String>> keys) {
        java.util.Set<String> names = new java.util.HashSet<>();
        try (ZipFile z = new ZipFile(f)) {
            java.util.Enumeration<? extends ZipEntry> en = z.entries();
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                String n = e.getName();
                add_names(names, n);

                if (n.toLowerCase(java.util.Locale.ROOT).endsWith(".zip") && e.getSize() < ORIGINAL_MAX) {
                    try (java.util.zip.ZipInputStream in = new java.util.zip.ZipInputStream(z.getInputStream(e))) {
                        for (ZipEntry ie; (ie = in.getNextEntry()) != null; ) add_names(names, ie.getName());
                    } catch (IOException | RuntimeException ignored) { }
                }
            }
        } catch (IOException | RuntimeException e) { return false; }
        for (java.util.Set<String> ks : keys) {
            int hit = 0;
            for (String k : ks) if (names.contains(k)) hit++;

            if (hit >= 3 && (hit * 10 >= ks.size() || hit >= 20)) return true;
        }
        return false;
    }

    static void add_names(java.util.Set<String> names, String entry) {
        String n = entry.replace('\\', '/').toLowerCase(java.util.Locale.ROOT);
        if (n.endsWith("/")) return;
        int a = n.lastIndexOf('/');
        names.add(n.substring(a + 1));
        int b = a <= 0 ? -1 : n.lastIndexOf('/', a - 1);
        if (a > 0) names.add(n.substring(b + 1));
    }

    public static String toJson(List<Mod> mods) {
        List<Object> list = new ArrayList<>();
        for (Mod m : mods)
            list.add(Json.map("id", m.id, "version", m.version, "name", m.name, "environment", m.environment,
                    "file", safe_file(m.file, m.sha256), "sha256", m.sha256, "size", (double) m.size));
        return Json.write(Json.map("mods", list));
    }

    static String safe_file(String n, String sha) {
        if (n == null || sha == null || n.matches("[A-Za-z0-9._+\\-]{1,120}")) return n;
        n = n.replaceAll("[^A-Za-z0-9._+\\-]", "_");
        int dot = n.lastIndexOf('.');
        String end = dot > 0 && n.length() - dot <= 10 ? n.substring(dot) : "", base = n.substring(0, n.length() - end.length());
        if (base.length() > 90) base = base.substring(0, 90);
        return base + "-" + sha.substring(0, Math.min(8, sha.length())) + end;
    }

    public static List<Mod> fromJson(String json) {
        List<Mod> out = new ArrayList<>();
        Map<String, Object> root = Json.obj(Json.parse(json));
        Object list = root == null ? null : root.get("mods");
        if (!(list instanceof List)) return out;
        for (Object o : (List<?>) list) {
            Map<String, Object> m = Json.obj(o);
            if (m == null) continue;
            Object size = m.get("size");
            String sha = Json.str(m.get("sha256"));
            String file = safe_file(Json.str(m.get("file")), sha);

            if (file == null || sha == null || !file.matches("[A-Za-z0-9._+\\-]{1,120}") || !sha.matches("[0-9a-f]{64}")) continue;
            out.add(new Mod(Json.str(m.get("id")), Json.str(m.get("version")), Json.str(m.get("name")),
                    Json.str(m.get("environment")), file, sha, size instanceof Number ? ((Number) size).longValue() : -1));
        }
        return out;
    }

    public static File writeHostManifest(List<Mod> mods, File dest) throws IOException {
        dest.getParentFile().mkdirs();
        Map<String, Object> paths = new java.util.LinkedHashMap<>();
        for (Mod m : mods) if (m.path != null) paths.put(m.sha256, m.path.getAbsolutePath());
        Map<String, Object> root = Json.obj(Json.parse(toJson(mods)));
        root.put("paths", paths);
        try (Writer w = new OutputStreamWriter(new FileOutputStream(dest), StandardCharsets.UTF_8)) {
            w.write(Json.write(root));
        }
        return dest;
    }

    static byte[] readAll(InputStream in) throws IOException {
        java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
        return b.toByteArray();
    }

    public static final java.util.regex.Pattern PRIVATE = java.util.regex.Pattern.compile("(?i)token|secret|passw|auth|account|credential|webhook|api.?key|session");

    public static File zipConfigs(File configDir, File zip, java.util.function.Predicate<String> skip) {
        if (!configDir.isDirectory()) return null;
        int n = 0;
        try (java.util.zip.ZipOutputStream z = new java.util.zip.ZipOutputStream(new java.io.FileOutputStream(zip))) {
            List<File> todo = new ArrayList<>();
            todo.add(configDir);
            while (!todo.isEmpty()) {
                File d = todo.remove(todo.size() - 1);
                File[] kids = d.listFiles();
                if (kids == null) continue;
                java.util.Arrays.sort(kids);
                for (File k : kids) {
                    if (PRIVATE.matcher(k.getName()).find()) continue;
                    if (k.isDirectory()) { todo.add(k); continue; }
                    if (k.length() > 512 * 1024 || k.getName().endsWith(".lck") || k.getName().endsWith(".log")) continue;
                    String name = configDir.toPath().relativize(k.toPath()).toString().replace('\\', '/');
                    if (skip != null && skip.test(name)) continue;

                    byte[] b;
                    try { b = java.nio.file.Files.readAllBytes(k.toPath()); } catch (IOException e) { continue; }
                    java.util.zip.ZipEntry e = new java.util.zip.ZipEntry(name);
                    e.setTime(0);
                    z.putNextEntry(e);
                    z.write(b);
                    z.closeEntry();
                    n++;
                }
            }
        } catch (IOException e) {
            System.err.println("OpenHouse: couldn't pack the configs to share: " + e);
            return null;
        }
        return n > 0 ? zip : null;
    }

}
