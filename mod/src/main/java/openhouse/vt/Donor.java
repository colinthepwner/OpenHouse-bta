package openhouse.vt;

import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public final class Donor {
    static final String API = "https://api.modrinth.com/v2/", CDN = "https://cdn.modrinth.com/";
    static final int CAP = 16 << 20, TRIES = 24, KEEP = 6;

    public static List<File> find(File orig, File cache, List<String[]> asks, Consumer<String> log) {
        List<File> out = new ArrayList<>();
        try {

            String from = System.getProperty("openhouse.lend.from", "");
            if (!from.isEmpty()) {
                String id = Live.mod_id(orig);
                File[] l = new File(from).listFiles((d, n) -> n.endsWith(".jar"));
                if (l == null) return out;
                Arrays.sort(l, Comparator.comparing(File::getName).reversed());
                for (File f : l) if (out.size() < KEEP && id.equals(Live.mod_id(f)) && !(f.getName().equals(orig.getName()) && f.length() == orig.length()) && has(f, asks)) out.add(f);
                return out;
            }
            Map<String, Object> me = Json.obj(json(API + "version_file/" + hex(file_digest(orig, "SHA-1")) + "?algorithm=sha1"));
            if (me == null) return out;
            String project = Json.str(me.get("project_id")), when = Json.str(me.get("date_published"));
            if (project == null || when == null || !project.matches("[A-Za-z0-9]+")) return out;
            Object all = json(API + "project/" + project + "/version");
            if (!(all instanceof List)) return out;
            List<Map<String, Object>> older = new ArrayList<>();
            for (Object o : (List<?>) all) {
                Map<String, Object> v = Json.obj(o);
                String d = v == null ? null : Json.str(v.get("date_published"));
                if (d != null && d.compareTo(when) < 0) older.add(v);
            }
            older.sort((a, b) -> Json.str(b.get("date_published")).compareTo(Json.str(a.get("date_published"))));
            int tried = 0;
            for (Map<String, Object> v : older) {
                if (out.size() >= KEEP || tried >= TRIES) break;
                Map<String, Object> pick = null;
                if (v.get("files") instanceof List) for (Object o : (List<?>) v.get("files")) {
                    Map<String, Object> f = Json.obj(o);
                    String n = f == null ? null : Json.str(f.get("filename"));
                    if (n == null || !n.endsWith(".jar")) continue;
                    if (pick == null || Boolean.TRUE.equals(f.get("primary"))) pick = f;
                }
                Map<String, Object> hs = pick == null ? null : Json.obj(pick.get("hashes"));
                String url = pick == null ? null : Json.str(pick.get("url")), s1 = hs == null ? null : Json.str(hs.get("sha1")), s512 = hs == null ? null : Json.str(hs.get("sha512"));
                if (url == null || !url.startsWith(CDN) || s1 == null || s512 == null || !s1.matches("[0-9a-f]{40}")) continue;
                if (pick.get("size") instanceof Number && ((Number) pick.get("size")).longValue() > CAP) continue;
                File f = new File(new File(new File(cache, "lend"), s1), Json.str(pick.get("filename")).replaceAll("[^A-Za-z0-9._+-]", "_"));
                if (!f.isFile() || !hex(file_digest(f, "SHA-512")).equals(s512)) {
                    tried++;
                    byte[] b = get(url, CAP);
                    if (b == null || !hex(digest(b, "SHA-512")).equals(s512)) continue;
                    f.getParentFile().mkdirs();
                    File tmp = new File(f.getPath() + ".tmp");
                    Files.write(tmp.toPath(), b);
                    Files.move(tmp.toPath(), f.toPath(), StandardCopyOption.REPLACE_EXISTING);
                }
                if (has(f, asks)) out.add(f);
            }
        } catch (IOException | RuntimeException e) {
            log.accept("older versions of " + orig.getName() + " couldn't be looked up: " + e);
        }
        return out;
    }

    static boolean has(File jar, List<String[]> asks) {
        try (Lend.Jar j = new Lend.Jar(jar)) {
            for (String[] k : asks) {
                int n = Type.getArgumentTypes(k[2]).length;
                String c = k[0];
                for (int i = 0; c != null && i < 16; i++) {
                    ClassNode x = j.skel(c);
                    if (x == null) break;
                    for (MethodNode m : x.methods) if (m.name.equals(k[1]) && Type.getArgumentTypes(m.desc).length == n) return true;
                    c = x.superName;
                }
            }
        } catch (IOException | RuntimeException ignored) { }
        return false;
    }

    static Object json(String url) throws IOException {
        byte[] b = get(url, 4 << 20);
        return b == null ? null : new Json(new String(b, StandardCharsets.UTF_8)).all();
    }

    static final class Json {
        final String s;
        int i;
        Json(String s) { this.s = s; }
        @SuppressWarnings("unchecked")
        static Map<String, Object> obj(Object o) { return o instanceof Map ? (Map<String, Object>) o : null; }
        static String str(Object o) { return o instanceof String ? (String) o : null; }
        Object all() {
            Object v = val();
            ws();
            if (i != s.length()) throw new IllegalArgumentException("not json");
            return v;
        }
        void ws() { while (i < s.length() && s.charAt(i) <= ' ') i++; }
        char at() { if (i >= s.length()) throw new IllegalArgumentException("not json"); return s.charAt(i); }
        void eat(char c) { ws(); if (at() != c) throw new IllegalArgumentException("not json"); i++; }
        Object val() {
            ws();
            char c = at();
            if (c == '{') {
                Map<String, Object> m = new LinkedHashMap<>();
                i++; ws();
                if (at() == '}') { i++; return m; }
                for (;;) {
                    ws();
                    String k = text();
                    eat(':');
                    m.put(k, val());
                    ws();
                    if (at() == ',') { i++; continue; }
                    eat('}');
                    return m;
                }
            }
            if (c == '[') {
                List<Object> l = new ArrayList<>();
                i++; ws();
                if (at() == ']') { i++; return l; }
                for (;;) {
                    l.add(val());
                    ws();
                    if (at() == ',') { i++; continue; }
                    eat(']');
                    return l;
                }
            }
            if (c == '"') return text();
            int a = i;
            while (i < s.length() && ",]} \t\r\n".indexOf(s.charAt(i)) < 0) i++;
            String w = s.substring(a, i);
            if (w.equals("true")) return Boolean.TRUE;
            if (w.equals("false")) return Boolean.FALSE;
            if (w.equals("null")) return null;
            return Double.valueOf(w);
        }
        String text() {
            if (at() != '"') throw new IllegalArgumentException("not json");
            StringBuilder b = new StringBuilder();
            for (i++; ; i++) {
                char c = at();
                if (c == '"') { i++; return b.toString(); }
                if (c != '\\') { b.append(c); continue; }
                c = s.charAt(++i);
                if (c == 'u') { b.append((char) Integer.parseInt(s.substring(i + 1, i + 5), 16)); i += 4; }
                else b.append(c == 'n' ? '\n' : c == 't' ? '\t' : c == 'r' ? '\r' : c == 'b' ? '\b' : c == 'f' ? '\f' : c);
            }
        }
    }
    static byte[] get(String url, int cap) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(20000);
        c.setRequestProperty("User-Agent", "openhouse-rube");
        int code = c.getResponseCode();
        if (code == 404) return null;
        if (code != 200) throw new IOException("Modrinth answered " + code);
        try (InputStream in = c.getInputStream()) {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] buf = new byte[65536];
            for (int n; (n = in.read(buf)) > 0; ) {
                if (o.size() + n > cap) throw new IOException("that file is bigger than a library mod should be");
                o.write(buf, 0, n);
            }
            return o.toByteArray();
        }
    }
    static byte[] digest(byte[] b, String alg) throws IOException {
        try { return MessageDigest.getInstance(alg).digest(b); } catch (java.security.NoSuchAlgorithmException e) { throw new IOException(e); }
    }
    static byte[] file_digest(File f, String alg) throws IOException {
        try (InputStream in = Files.newInputStream(f.toPath())) {
            MessageDigest d = MessageDigest.getInstance(alg);
            byte[] buf = new byte[65536];
            for (int n; (n = in.read(buf)) > 0; ) d.update(buf, 0, n);
            return d.digest();
        } catch (java.security.NoSuchAlgorithmException e) { throw new IOException(e); }
    }
    static String hex(byte[] b) {
        StringBuilder s = new StringBuilder();
        for (byte x : b) s.append(Character.forDigit(x >> 4 & 15, 16)).append(Character.forDigit(x & 15, 16));
        return s.toString();
    }
}
