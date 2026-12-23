package openhouse.mod;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

final class BetaFab {
    private BetaFab() { }

    private static final Map<String, Boolean> WAS = new ConcurrentHashMap<>();

    static boolean is(File jar) {
        if (openhouse.gate.Gate.copy().equals("173")) return false;
        return WAS.computeIfAbsent(jar.getPath() + "|" + jar.length() + "|" + jar.lastModified(), k -> look(jar));
    }

    static boolean look(File jar) {
        String s = null;
        try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(jar)) {
            ZipEntry e = z.getEntry("fabric.mod.json");
            if (e != null) try (java.io.InputStream in = z.getInputStream(e)) { s = new String(in.readAllBytes(), StandardCharsets.UTF_8); }
        } catch (Exception e) { return false; }

        if (s == null || !s.contains("beta.7.3") && !s.contains("b1.7.3") && !s.contains("stationapi")) return false;
        try { return of(java.nio.file.Files.readAllBytes(jar.toPath())); } catch (Exception e) { return false; }
    }
    static boolean of(byte[] jar) {
        boolean[] at = new boolean[2];
        names(jar, at, 0);
        return at[0] && !at[1];
    }
    private static void names(byte[] jar, boolean[] at, int depth) {
        try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(jar))) {
            for (ZipEntry e; !at[1] && (e = z.getNextEntry()) != null; ) {
                String n = e.getName();
                if (depth < 2 && n.endsWith(".jar")) names(z.readAllBytes(), at, depth + 1);
                if (!n.endsWith(".class")) continue;
                String c = new String(z.readAllBytes(), StandardCharsets.ISO_8859_1);
                for (int i = -1; (i = c.indexOf("net/minecraft/", i + 1)) >= 0; ) {
                    if (c.startsWith("class_", i + 14)) at[0] = true;
                    else if (c.startsWith("core/", i + 14) || c.startsWith("src/", i + 14)) { at[1] = true; return; }
                }
            }
        } catch (Exception ignored) { }
    }

    static List<File> all() {
        List<File> l = new ArrayList<>();
        File[] f = DropIn.folder().listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".jar"));
        if (f != null) for (File x : f) if (x.isFile() && is(x)) l.add(x);
        return l;
    }

    static String said() {
        List<File> l = all();
        if (l.isEmpty()) return null;
        String n = DropIn.mod_name(l.get(0));
        if (n == null) n = l.get(0).getName();
        return l.size() == 1 ? n + " is a Fabric mod for plain Beta 1.7.3, it can't run in BTA"
                : n + " and " + (l.size() - 1) + " more are Fabric mods for plain Beta 1.7.3, they can't run in BTA";
    }
}
