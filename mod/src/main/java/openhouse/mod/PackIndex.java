package openhouse.mod;

import java.io.File;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class PackIndex {
    private PackIndex() { }

    static final long LIFE = 4000;
    static final boolean NO_CASE = File.separatorChar == '\\';
    static final boolean ON = !"false".equals(System.getProperty("openhouse.packindex"));

    public static final boolean CHECK = "check".equals(System.getProperty("openhouse.packindex"));
    static int odd_n;
    public static synchronized void odd(String what) { if (odd_n++ < 60) OpenHouseMod.LOG.warn("pack listing disagrees: {}", what); }

    static final class Idx { final Set<String> names; final long at; final boolean zip; Idx(Set<String> n, long a, boolean z) { names = n; at = a; zip = z; } }
    static final Map<String, Idx> idx = new HashMap<>();

    public static synchronized void clear() { idx.clear(); }

    static synchronized Idx of(File root) {
        if (!ON || root == null) return null;
        long now = System.currentTimeMillis();
        String k = root.getPath();
        Idx i = idx.get(k);
        if (i != null && now - i.at < LIFE) return i;
        Set<String> s = new HashSet<>();
        boolean zip = false;
        try {
            if (root.isDirectory()) {
                java.nio.file.Path base = root.toPath();
                try (java.util.stream.Stream<java.nio.file.Path> w = java.nio.file.Files.walk(base)) {
                    w.forEach(p -> { String r = base.relativize(p).toString().replace('\\', '/'); if (!r.isEmpty()) s.add(NO_CASE ? r.toLowerCase(java.util.Locale.ROOT) : r); });
                }
            } else if (root.isFile()) {
                zip = true;
                try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(root)) {
                    for (java.util.Enumeration<? extends java.util.zip.ZipEntry> e = z.entries(); e.hasMoreElements(); ) s.add(e.nextElement().getName());
                }
            } else return null;
        } catch (Throwable t) { return null; }
        i = new Idx(s, now, zip);
        idx.put(k, i);
        return i;
    }

    public static Boolean is_zip(File root) {
        Idx i = of(root);
        return i == null ? null : i.zip;
    }

    public static void zip_check(File root, String path, boolean b) {
        try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(root)) {
            boolean d = z.getEntry(path.substring(1)) != null;
            if (d != b) odd("zip " + root.getName() + " " + path + " listing=" + b + " disk=" + d);
        } catch (Exception ignored) { }
    }

    public static Boolean dir_has(File root, File f) {
        Idx i = of(root);
        if (i == null) return null;
        String rp = root.getPath(), fp = f.getPath();
        if (!fp.startsWith(rp)) return null;
        String r = fp.substring(rp.length()).replace('\\', '/');
        while (r.startsWith("/")) r = r.substring(1);
        while (r.endsWith("/")) r = r.substring(0, r.length() - 1);
        if (r.isEmpty()) return Boolean.TRUE;

        if (r.contains("//") || r.equals(".") || r.equals("..") || r.startsWith("./") || r.startsWith("../") || r.contains("/./") || r.contains("/../") || r.endsWith("/.") || r.endsWith("/..")) return null;
        return i.names.contains(NO_CASE ? r.toLowerCase(java.util.Locale.ROOT) : r);
    }

    public static Boolean zip_has(File root, String entry) {
        Idx i = of(root);

        return i == null ? null : i.names.contains(entry) || i.names.contains(entry + "/");
    }
}
