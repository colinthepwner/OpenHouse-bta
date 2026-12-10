package openhouse.mod;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

final class ServerHalp {
    private ServerHalp() { }

    static final String PROJECT = "IIu8YulV";
    static final String PKG = "turniplabs/halplibe/";
    static final Map<String, Boolean> NEEDS = new java.util.HashMap<>();

    static boolean off() { return "off".equals(System.getProperty("openhouse.halplibe")); }

    static Set<String> ensure(File mods, String bta, boolean beta) {
        Set<String> want = new LinkedHashSet<>();
        if (off() || beta) return want;
        List<File> jars = jars(mods);
        if (jars.isEmpty() || has_halp(jars)) return want;
        for (File j : jars) if (needs(j)) { String[] iv = ServerCopy.id_version(j); want.add(iv == null ? j.getName() : iv[0]); }
        if (want.isEmpty()) return want;
        return put_in(mods, bta, want) ? want : new LinkedHashSet<>();
    }

    static boolean after_crash(File mods, String bta, boolean beta, List<String> lines, Set<String> want) {
        if (off() || beta || !missing(lines)) return false;
        List<File> jars = jars(mods);
        if (has_halp(jars)) return false;
        for (String l : lines) {

            java.util.regex.Matcher m = JAR.matcher(l);
            if (!m.find()) continue;
            for (File j : jars) if (j.getName().equals(m.group(1))) { String[] iv = ServerCopy.id_version(j); if (iv != null) want.add(iv[0]); }
        }
        return put_in(mods, bta, want);
    }
    static final java.util.regex.Pattern JAR = java.util.regex.Pattern.compile("~\\[([^\\]:]+\\.jar):");

    static boolean missing(List<String> lines) {
        for (String l : lines)
            if ((l.contains("NoClassDefFoundError") || l.contains("ClassNotFoundException")) && (l.contains("turniplabs/halplibe") || l.contains("turniplabs.halplibe"))) return true;
        return false;
    }

    static boolean put_in(File mods, String bta, Set<String> want) {
        String names = String.join(", ", want);
        try {
            String[] got = pick(bta);
            if (got == null) { OpenHost.say(names + " need HalpLibe, and there's no HalpLibe made for BTA " + bta + " to put in. Put one in mods/ yourself."); return false; }
            byte[] jar = get(got[1], 16 << 20);
            if (got[3] != null && !got[3].equalsIgnoreCase(sha512(jar))) { OpenHost.say("HalpLibe " + got[0] + " didn't download right (its check doesn't match). Put HalpLibe in mods/ yourself, or start again."); return false; }
            File dst = new File(mods, got[2]), tmp = new File(mods, got[2] + ".part");
            Files.write(tmp.toPath(), jar);
            Files.move(tmp.toPath(), dst.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            OpenHost.say(names + " need HalpLibe, the library most BTA mods use: put HalpLibe " + got[0] + " in mods/. Players get it too.");
            return true;
        } catch (IOException | RuntimeException e) {
            OpenHost.say(names + " need HalpLibe and it couldn't be downloaded (" + e.getMessage() + "). Put HalpLibe in mods/ yourself, or start again.");
            return false;
        }
    }

    static String[] pick(String bta) throws IOException {
        Object all = openhouse.Json.parse(new String(get("https://api.modrinth.com/v2/project/" + PROJECT + "/version", 1 << 20), StandardCharsets.UTF_8));
        for (Object o : ClientCode.list(all)) {
            Map<String, Object> v = openhouse.Json.obj(o);
            if (v == null || !"release".equals(openhouse.Json.str(v.get("version_type")))) continue;
            String ver = openhouse.Json.str(v.get("version_number"));
            if (ver == null || !tag_is(ver, bta)) continue;
            Map<String, Object> f = null;
            for (Object fo : ClientCode.list(v.get("files"))) {
                Map<String, Object> m = openhouse.Json.obj(fo);
                if (m != null && (f == null || Boolean.TRUE.equals(m.get("primary")))) f = m;
            }
            String url = f == null ? null : openhouse.Json.str(f.get("url")), file = f == null ? null : openhouse.Json.str(f.get("filename"));
            if (url == null || file == null || !file.endsWith(".jar") || !file.matches("[A-Za-z0-9._+-]{1,120}")) continue;
            Map<String, Object> h = openhouse.Json.obj(f.get("hashes"));
            return new String[] { ver, url, file, h == null ? null : openhouse.Json.str(h.get("sha512")) };
        }
        return null;
    }

    static boolean tag_is(String version, String bta) {
        int p = version.indexOf('+');
        if (p < 0) return false;
        String t = version.substring(p + 1);
        int dash = t.indexOf('-');
        if (dash > 0) t = t.substring(0, dash);
        return bta.equals(t) || bta.startsWith(t + ".") || bta.startsWith(t + "_");
    }

    static File driver(File mods, File lib, java.util.function.Consumer<String> status) {
        if ("off".equals(System.getProperty("openhouse.sqlite"))) return null;
        List<File> jars = jars(mods);
        String who = null;
        for (File j : jars) {
            if (holds(j, "org/sqlite/JDBC.class")) return null;
            if (who == null && wants_sqlite(j)) { String[] iv = ServerCopy.id_version(j); who = iv == null ? j.getName() : iv[0]; }
        }
        if (who == null && !force_sqlite) return null;
        if (who == null) who = "A mod";
        try {
            File f = openhouse.Rtc.sqlite(lib, status);
            if (SAID.add(who)) OpenHost.say(who + " keeps its data in an SQLite database: the server gets the SQLite driver for it.");
            return f;
        } catch (IOException e) {
            OpenHost.say(who + " needs the SQLite database driver and it couldn't be downloaded (" + e.getMessage() + "). Start again to retry.");
            return null;
        }
    }
    static final Set<String> SAID = new java.util.HashSet<>();
    static boolean force_sqlite;

    static boolean after_sqlite(File mods, List<String> lines, Set<String> want) {
        if (force_sqlite || "off".equals(System.getProperty("openhouse.sqlite"))) return false;
        boolean hit = false;
        for (String l : lines) if (l.contains("No suitable driver found for jdbc:sqlite")) { hit = true; break; }
        if (!hit) return false;
        force_sqlite = true;
        List<File> jars = jars(mods);
        for (String l : lines) {
            java.util.regex.Matcher m = JAR.matcher(l);
            if (!m.find()) continue;
            for (File j : jars) if (j.getName().equals(m.group(1))) { String[] iv = ServerCopy.id_version(j); if (iv != null) want.add(iv[0]); }
        }
        return true;
    }
    static final Map<String, Boolean> SQL = new java.util.HashMap<>();

    static boolean wants_sqlite(File j) {
        String k = ServerCopy.key(j);
        Boolean b = SQL.get(k);
        if (b != null) return b;
        boolean n = false;
        byte[] pin = "jdbc:sqlite:".getBytes(StandardCharsets.ISO_8859_1);
        try (ZipFile z = new ZipFile(j)) {
            Map<String, Object> fmj = openhouse.Json.obj(openhouse.Json.parse(ClientCode.text(z, "fabric.mod.json")));
            if (fmj != null && !"client".equals(openhouse.Json.str(fmj.get("environment"))))
                for (Enumeration<? extends ZipEntry> en = z.entries(); !n && en.hasMoreElements(); ) {
                    ZipEntry e = en.nextElement();
                    if (!e.getName().endsWith(".class") || e.getSize() > 1 << 20) continue;
                    try (InputStream in = z.getInputStream(e)) { n = contains(in.readAllBytes(), pin); }
                }
        } catch (IOException | RuntimeException ignored) { }
        SQL.put(k, n);
        return n;
    }

    static boolean holds(File j, String entry) {
        try (ZipFile z = new ZipFile(j)) { return z.getEntry(entry) != null; } catch (IOException | RuntimeException e) { return false; }
    }

    static List<File> jars(File mods) {
        List<File> out = new ArrayList<>();
        File[] js = mods.listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".jar"));
        if (js != null) for (File j : js) if (!openhouse.UpdateSwap.isOpenHouseMod(j)) out.add(j);
        return out;
    }

    static boolean has_halp(List<File> jars) {
        for (File j : jars) { String[] iv = ServerCopy.id_version(j); if (iv != null && "halplibe".equals(iv[0])) return true; }
        return false;
    }

    static boolean needs(File j) {
        String k = ServerCopy.key(j);
        Boolean b = NEEDS.get(k);
        if (b != null) return b;
        boolean n = false;
        try (ZipFile z = new ZipFile(j)) {
            Map<String, Object> fmj = openhouse.Json.obj(openhouse.Json.parse(ClientCode.text(z, "fabric.mod.json")));
            if (fmj != null && !"client".equals(openhouse.Json.str(fmj.get("environment")))) {
                for (String s : new String[] { "depends", "recommends" }) { Map<String, Object> d = openhouse.Json.obj(fmj.get(s)); if (d != null && d.containsKey("halplibe")) n = true; }
                byte[] pkg = PKG.getBytes(StandardCharsets.ISO_8859_1);
                for (Enumeration<? extends ZipEntry> en = z.entries(); !n && en.hasMoreElements(); ) {
                    ZipEntry e = en.nextElement();
                    if (!e.getName().endsWith(".class") || e.getName().startsWith(PKG) || e.getSize() > 1 << 20) continue;
                    try (InputStream in = z.getInputStream(e)) { n = contains(in.readAllBytes(), pkg); }
                }
            }
        } catch (IOException | RuntimeException ignored) { }
        NEEDS.put(k, n);
        return n;
    }
    static boolean contains(byte[] hay, byte[] pin) {
        outer:
        for (int i = 0; i + pin.length <= hay.length; i++) {
            for (int k = 0; k < pin.length; k++) if (hay[i + k] != pin[k]) continue outer;
            return true;
        }
        return false;
    }

    static byte[] get(String url, int cap) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(5000);
        c.setReadTimeout(15000);
        c.setRequestProperty("User-Agent", "openhouse/" + openhouse.Version.VERSION);
        if (c.getResponseCode() != 200) throw new IOException("HTTP " + c.getResponseCode());
        try (InputStream in = c.getInputStream()) {
            byte[] b = in.readNBytes(cap + 1);
            if (b.length > cap) throw new IOException("too big");
            return b;
        }
    }
    static String sha512(byte[] b) {
        try {
            StringBuilder s = new StringBuilder();
            for (byte x : java.security.MessageDigest.getInstance("SHA-512").digest(b)) s.append(String.format("%02x", x));
            return s.toString();
        } catch (Exception e) { return ""; }
    }
}
