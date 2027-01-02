package openhouse.mod;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

final class DropGet {
    private DropGet() { }

    static final String API = "https://api.modrinth.com/v2/", CDN = "https://cdn.modrinth.com/";
    static final String HALPLIBE = "IIu8YulV";
    static final int JAR_MAX = 64 << 20;
    static volatile String now = "";

    static List<String> fetch(File who, Set<String> gone, File dir) throws IOException {
        List<String> added = new ArrayList<>();
        now = "Asking Modrinth what " + who.getName() + " needs";
        JsonObject ver = obj(json(API + "version_file/" + hex(digest(Files.readAllBytes(who.toPath()), "SHA-1")) + "?algorithm=sha1"));
        String line = bta_line(who.getName() + " " + str(ver, "version_number"));
        JsonArray deps = ver != null && ver.has("dependencies") && ver.get("dependencies").isJsonArray() ? ver.getAsJsonArray("dependencies") : new JsonArray();
        for (JsonElement d : deps) {
            if (gone.isEmpty()) break;
            JsonObject o = obj(d);
            String vid = str(o, "version_id"), pid = str(o, "project_id");
            if (o == null || !"required".equals(str(o, "dependency_type")) || HALPLIBE.equals(pid)) continue;
            take(vid != null ? obj(json(API + "version/" + vid)) : pid != null ? pick(pid, line) : null, gone, dir, added);
        }
        String mine = line;
        for (String id : new ArrayList<>(gone)) {
            line = mine;
            for (String[] o : openhouse.vt.Live.OLD_ID) if (o[2].equals(id)) line = o[3];

            if (id.indexOf('#') >= 0 && DropIn.shown(id).equals("halplibe")) {
                now = "Looking for a newer HalpLibe on Modrinth";
                take(pick(HALPLIBE, line), gone, dir, added);
                JsonElement all = gone.contains(id) ? json(API + "project/" + HALPLIBE + "/version?loaders=" + enc("[\"bta-babric\"]")) : null;
                int tried = 0;
                if (all != null && all.isJsonArray()) for (JsonElement x : all.getAsJsonArray()) {
                    if (!gone.contains(id) || tried++ >= 4) break;
                    take(obj(x), gone, dir, added);
                }
                continue;
            }
            for (String q : queries(id)) {
                if (!gone.contains(id)) break;
                now = "Looking for " + DropIn.shown(id) + " on Modrinth";
                JsonObject s = obj(json(API + "search?limit=4&facets=" + enc("[[\"categories:bta-babric\"]]") + "&query=" + enc(q)));
                JsonArray hits = s != null && s.has("hits") && s.get("hits").isJsonArray() ? s.getAsJsonArray("hits") : new JsonArray();
                for (JsonElement h : hits) {
                    String pid = str(obj(h), "project_id");
                    if (pid == null || HALPLIBE.equals(pid) || !gone.contains(id)) continue;
                    take(pick(pid, line), gone, dir, added);
                }
            }

            String key = letters(DropIn.shown(id));
            for (String q : splits(key)) {
                if (!gone.contains(id)) break;
                now = "Looking for " + DropIn.shown(id) + " on Modrinth";
                JsonObject s = obj(json(API + "search?limit=4&facets=" + enc("[[\"categories:bta-babric\"]]") + "&query=" + enc(q)));
                JsonArray hits = s != null && s.has("hits") && s.get("hits").isJsonArray() ? s.getAsJsonArray("hits") : new JsonArray();
                for (JsonElement h : hits) {
                    JsonObject ho = obj(h);
                    String pid = str(ho, "project_id");
                    if (pid == null || HALPLIBE.equals(pid) || !gone.contains(id)) continue;
                    if (!letters(str(ho, "slug")).contains(key) && !letters(str(ho, "title")).contains(key)) continue;
                    take(pick(pid, line), gone, dir, added);
                }
            }
        }
        now = "";
        return added;
    }

    static JsonObject pick(String project, String line) throws IOException {
        JsonElement e = json(API + "project/" + project + "/version?loaders=" + enc("[\"bta-babric\"]"));
        if (e == null || !e.isJsonArray()) return null;
        JsonObject first = null;
        for (JsonElement x : e.getAsJsonArray()) {
            JsonObject v = obj(x), f = file(v);
            if (f == null) continue;
            if (first == null) first = v;
            if (line != null && line.equals(bta_line(str(v, "version_number") + " " + str(v, "name") + " " + str(f, "filename")))) return v;
        }
        return first;
    }

    static JsonObject file(JsonObject version) {
        if (version == null || !version.has("files") || !version.get("files").isJsonArray()) return null;
        JsonObject best = null;
        for (JsonElement x : version.getAsJsonArray("files")) {
            JsonObject f = obj(x);
            String n = str(f, "filename");
            if (n == null || !n.toLowerCase(java.util.Locale.ROOT).endsWith(".jar") || n.toLowerCase(java.util.Locale.ROOT).contains("-sources")) continue;
            if (best == null || f.has("primary") && f.get("primary").isJsonPrimitive() && f.get("primary").getAsBoolean()) best = f;
        }
        return best;
    }

    static boolean take(JsonObject version, Set<String> gone, File dir, List<String> added) throws IOException {
        JsonObject f = file(version);
        String url = str(f, "url"), name = str(f, "filename"), want = str(obj(f == null ? null : f.get("hashes")), "sha512");
        if (url == null || name == null || want == null || !url.startsWith(CDN) || !name.matches("[A-Za-z0-9._+()\\- ]{1,120}")) return false;
        now = "Getting " + name;
        byte[] jar;
        try { jar = get(url, JAR_MAX); } catch (Offline e) { throw new Offline("The connection dropped while getting " + name + ". Try again.", e); }
        catch (IOException e) { return false; }
        if (jar == null || !want.equalsIgnoreCase(hex(digest(jar, "SHA-512")))) return false;
        if (BetaFab.of(jar) || JavaFit.needs(jar) != 0) return false;
        Set<String> ids = new LinkedHashSet<>(), cls = new java.util.HashSet<>();
        ids(jar, ids, 0);

        boolean any_cls = false;
        for (String g : gone) any_cls |= g.indexOf('@') >= 0;
        if (any_cls) DropIn.names(jar, cls, 0);

        for (String g : gone) {
            int at = g.indexOf('@');
            if (at < 0) continue;
            if (g.indexOf('#') >= 0) { if (ids.contains(g.substring(0, at)) && DropIn.jar_has(jar, g.substring(at + 1).split(","))) ids.add(g); }
            else if (java.util.Arrays.stream(g.substring(at + 1).split(",")).anyMatch(cls::contains)) ids.add(g);
        }
        ids.retainAll(gone);
        if (ids.isEmpty()) return false;
        dir.mkdirs();
        Files.write(new File(dir, name).toPath(), jar);
        gone.removeAll(ids);
        added.add(name);
        return true;
    }

    static void ids(byte[] jar, Set<String> into, int depth) {
        String own = null, old = null;
        try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(jar))) {
            for (ZipEntry e; (e = z.getNextEntry()) != null; ) {
                String n = e.getName();
                if (n.endsWith(".class") && openhouse.vt.Live.old_of(n) != null) old = openhouse.vt.Live.old_of(n)[2];
                if (n.equals("fabric.mod.json")) {
                    JsonObject m = obj(parse(new String(z.readAllBytes(), StandardCharsets.UTF_8)));
                    String id = str(m, "id");
                    if (id != null) into.add(own = id);

                    for (String[] o : openhouse.vt.Vt.OWN_COPY) if (o[2].equals(id)) into.add(o[3]);
                    if (m != null && m.has("provides") && m.get("provides").isJsonArray())
                        for (JsonElement p : m.getAsJsonArray("provides")) if (p.isJsonPrimitive()) into.add(p.getAsString());
                } else if (depth < 2 && n.toLowerCase(java.util.Locale.ROOT).endsWith(".jar")) ids(z.readAllBytes(), into, depth + 1);
            }
        } catch (IOException | RuntimeException ignored) { }

        for (String[] o : openhouse.vt.Live.OLD_ID) if (o[2].equals(old) && o[1].equals(own)) { into.remove(own); into.add(old); }
    }

    static List<String> queries(String id) {
        id = DropIn.shown(id);
        Set<String> q = new LinkedHashSet<>();
        q.add(id);
        q.add(id.replaceAll("[-_.]+", " ").trim());
        String head = id.split("[-_.]")[0];
        if (head.length() >= 4) q.add(head);
        q.remove("");
        return new ArrayList<>(q);
    }

    static String letters(String s) { return s == null ? "" : s.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]", ""); }

    static List<String> splits(String w) {
        List<String> l = new ArrayList<>();
        if (w.length() > 24) return l;
        for (int i = 3; i <= w.length() - 3; i++) l.add(w.substring(0, i) + " " + w.substring(i));
        return l;
    }

    static String bta_line(String s) {
        if (s == null) return null;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?<![0-9.])([78]\\.[0-9])(?![0-9])").matcher(s);
        String last = null;
        while (m.find()) last = m.group(1);
        return last;
    }

    static JsonElement parse(String s) { try { return JsonParser.parseString(s); } catch (RuntimeException e) { return null; } }
    static JsonObject obj(JsonElement e) { return e != null && e.isJsonObject() ? e.getAsJsonObject() : null; }
    static String str(JsonObject o, String k) { JsonElement e = o == null ? null : o.get(k); return e == null || !e.isJsonPrimitive() ? null : e.getAsString(); }
    static String enc(String s) { try { return URLEncoder.encode(s, "UTF-8"); } catch (java.io.UnsupportedEncodingException e) { return s; } }

    static JsonElement json(String url) throws IOException {
        byte[] b = get(url, 4 << 20);
        return b == null ? null : parse(new String(b, StandardCharsets.UTF_8));
    }

    static final class Offline extends IOException { Offline(String s, IOException e) { super(s, e); } }

    static byte[] get(String url, int cap) throws IOException {
        for (int go = 0; ; go++) {
            try { return get_now(url, cap); }
            catch (Told e) { throw e; }

            catch (IOException e) { if (go >= 1 || !(e.getCause() instanceof openhouse.vt.Small.No)) throw new Offline("Couldn't reach Modrinth (" + e.getMessage() + "). Check your internet and try again.", e); }
        }
    }
    private static final class Told extends IOException { Told(String s) { super(s); } }
    private static byte[] get_now(String url, int cap) throws IOException {
        try { return openhouse.vt.Small.get(url, cap, "openhouse-rube", 120000); }
        catch (openhouse.vt.Small.Big e) { throw new Told("that file is bigger than a mod should be"); }
        catch (openhouse.vt.Small.No e) {
            if (e.code == 404) return null;
            if (e.code == 429 || e.code >= 500) throw new IOException("it answered " + e.code, e);
            throw new Told("Modrinth answered " + e.code);
        }
    }

    static byte[] digest(byte[] b, String alg) throws IOException {
        try { return MessageDigest.getInstance(alg).digest(b); } catch (java.security.NoSuchAlgorithmException e) { throw new IOException(e); }
    }
    static String hex(byte[] b) {
        StringBuilder s = new StringBuilder();
        for (byte x : b) s.append(Character.forDigit(x >> 4 & 15, 16)).append(Character.forDigit(x & 15, 16));
        return s.toString();
    }

    static Set<String> set(Collection<String> c) { return new LinkedHashSet<>(c); }
}
