package openhouse.mod;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public final class ServerCopy {
    private ServerCopy() { }

    static final String CLIENT = ClientCode.CLIENT;
    static final String NET_MSG = "turniplabs/halplibe/helper/network/NetworkMessage";

    public static final class Plan {
        public final Map<String, List<String>> mixins = new LinkedHashMap<>();
        public final Set<String> drop_entry = new LinkedHashSet<>();
        public final Map<String, Set<String>> strip = new LinkedHashMap<>();
        public final Map<String, Set<String>> cut = new LinkedHashMap<>();
        public boolean empty() { return mixins.isEmpty() && drop_entry.isEmpty() && strip.isEmpty() && cut.isEmpty(); }

        public String describe() {
            List<String> l = new ArrayList<>();
            for (List<String> m : mixins.values()) for (String s : m) l.add("mixin " + s);
            for (String s : drop_entry) l.add("startup " + s.substring(s.lastIndexOf('.') + 1));
            for (Map.Entry<String, Set<String>> e : strip.entrySet()) {
                String c = e.getKey().substring(e.getKey().lastIndexOf('/') + 1).replace(".class", "");
                for (String m : e.getValue()) l.add(c + "." + m);
            }
            for (Map.Entry<String, Set<String>> e : cut.entrySet()) {
                String c = e.getKey().substring(e.getKey().lastIndexOf('/') + 1).replace(".class", "");
                for (String m : e.getValue()) l.add("part of " + c + "." + m.substring(0, m.indexOf('(')));
            }
            return l.size() <= 8 ? String.join(", ", l) : String.join(", ", l.subList(0, 7)) + " and " + (l.size() - 7) + " more";
        }
    }

    static final Set<String> CLIENT_STAGES = new java.util.HashSet<>(java.util.Arrays.asList("client", "beforeClientStart", "afterClientStart",
            "initModels", "initOptions", "modmenu", "initBlockModels", "initItemModels", "initEntityModels", "initTextures", "clientInit"));

    public static Plan plan(File jar, java.util.Collection<String> learned) {
        Plan p = cached(jar);
        if (learned == null || learned.isEmpty()) return p;
        Plan q = new Plan();
        if (p != null) { q.mixins.putAll(p.mixins); q.drop_entry.addAll(p.drop_entry); for (Map.Entry<String, Set<String>> e : p.strip.entrySet()) q.strip.put(e.getKey(), new LinkedHashSet<>(e.getValue())); for (Map.Entry<String, Set<String>> e : p.cut.entrySet()) q.cut.put(e.getKey(), new LinkedHashSet<>(e.getValue())); }
        try (ZipFile z = new ZipFile(jar)) {
            Map<String, Object> eps = openhouse.Json.obj(openhouse.Json.obj(openhouse.Json.parse(ClientCode.text(z, "fabric.mod.json"))).get("entrypoints"));
            for (String l : learned) {

                int h = l.indexOf('#');
                if (h > 0 && l.endsWith("!!")) { q.drop_entry.add(l.substring(0, h)); continue; }
                if (h > 0) {
                    if (learned.contains(l + "!")) continue;
                    String c = l.substring(0, h).replace('.', '/');
                    Set<String> some = l.endsWith("!") ? null : ClientCut.lesson(z, c, l.substring(h + 1));
                    if (some != null) q.cut.computeIfAbsent(c + ".class", k -> new LinkedHashSet<>()).addAll(some);
                    else q.strip.computeIfAbsent(c + ".class", k -> new LinkedHashSet<>()).add(l.substring(h + 1).replace("!", ""));
                    continue;
                }
                if (l.endsWith("!")) { q.drop_entry.add(l.substring(0, l.length() - 1)); continue; }
                if (!l.startsWith("stage:")) {
                    if (learned.contains(l + "!")) continue;

                    Set<String> st = client_shaped(z, l);
                    if (st == null || st.isEmpty()) q.drop_entry.add(l);
                    else q.strip.computeIfAbsent(l.replace('.', '/') + ".class", k -> new LinkedHashSet<>()).addAll(st);
                    continue;
                }
                if (eps != null) for (Object e : ClientCode.list(eps.get(l.substring(6)))) { String c = entry_class(e); if (c != null) q.drop_entry.add(c); }
            }
            poisoned(z, q);
        } catch (IOException | RuntimeException ignored) { }
        return q.empty() ? null : q;
    }

    public static volatile File CACHE;
    static final Map<String, Object> MEM = new java.util.concurrent.ConcurrentHashMap<>();
    static final Object NONE = new Object();
    static boolean disk_loaded;

    static String key(File jar) { return jar.getAbsolutePath() + "|" + jar.length() + "|" + jar.lastModified(); }

    static synchronized Plan cached(File jar) {
        if (!disk_loaded) { disk_loaded = true; load_cache(); }
        String k = key(jar);
        Object o = MEM.get(k);
        if (o == null) {
            Plan p = plan(jar);
            MEM.put(k, p == null ? NONE : p);
            save_cache();
            return p;
        }
        return o == NONE ? null : (Plan) o;
    }

    static final String CACHE_V = "# openhouse server copies 4";

    @SuppressWarnings("unchecked")
    static void load_cache() {
        File f = CACHE;
        if (f == null || !f.isFile()) return;
        try {
            List<String> ls = java.nio.file.Files.readAllLines(f.toPath(), StandardCharsets.UTF_8);
            if (ls.isEmpty() || !ls.get(0).equals(CACHE_V)) return;
            for (String l : ls.subList(1, ls.size())) {
                int t = l.indexOf('\t');
                if (t < 0) continue;
                String v = l.substring(t + 1);
                if (v.equals("-")) { MEM.put(l.substring(0, t), NONE); continue; }
                Map<String, Object> m = openhouse.Json.obj(openhouse.Json.parse(v));
                if (m == null) continue;
                Plan p = new Plan();
                Map<String, Object> mx = openhouse.Json.obj(m.get("m")), st = openhouse.Json.obj(m.get("s"));
                if (mx != null) for (Map.Entry<String, Object> e : mx.entrySet()) { List<String> n = new ArrayList<>(); for (Object o : ClientCode.list(e.getValue())) n.add(String.valueOf(o)); p.mixins.put(e.getKey(), n); }
                for (Object o : ClientCode.list(m.get("d"))) p.drop_entry.add(String.valueOf(o));
                if (st != null) for (Map.Entry<String, Object> e : st.entrySet()) { Set<String> n = new LinkedHashSet<>(); for (Object o : ClientCode.list(e.getValue())) n.add(String.valueOf(o)); p.strip.put(e.getKey(), n); }
                Map<String, Object> cu = openhouse.Json.obj(m.get("c"));
                if (cu != null) for (Map.Entry<String, Object> e : cu.entrySet()) { Set<String> n = new LinkedHashSet<>(); for (Object o : ClientCode.list(e.getValue())) n.add(String.valueOf(o)); p.cut.put(e.getKey(), n); }
                MEM.put(l.substring(0, t), p);
            }
        } catch (Throwable ignored) { MEM.clear(); }
    }

    static void save_cache() {
        File f = CACHE;
        if (f == null) return;
        try {
            List<String> out = new ArrayList<>();
            out.add(CACHE_V);
            for (Map.Entry<String, Object> e : MEM.entrySet()) {
                if (!new File(e.getKey().substring(0, e.getKey().indexOf('|'))).isFile()) continue;
                if (e.getValue() == NONE) { out.add(e.getKey() + "\t-"); continue; }
                Plan p = (Plan) e.getValue();
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("m", new LinkedHashMap<String, Object>(p.mixins));
                m.put("d", new ArrayList<Object>(p.drop_entry));
                Map<String, Object> st = new LinkedHashMap<>();
                for (Map.Entry<String, Set<String>> s : p.strip.entrySet()) st.put(s.getKey(), new ArrayList<Object>(s.getValue()));
                m.put("s", st);
                Map<String, Object> cu = new LinkedHashMap<>();
                for (Map.Entry<String, Set<String>> s : p.cut.entrySet()) cu.put(s.getKey(), new ArrayList<Object>(s.getValue()));
                m.put("c", cu);
                out.add(e.getKey() + "\t" + openhouse.Json.write(m));
            }
            f.getParentFile().mkdirs();
            java.nio.file.Files.write(f.toPath(), out, StandardCharsets.UTF_8);
        } catch (Throwable ignored) { }
    }

    static final java.util.regex.Pattern TOP = java.util.regex.Pattern.compile("Could not execute entrypoint stage '([^']+)' due to errors, provided by '([^']+)' at '([^']+)'");
    static final java.util.regex.Pattern SUB = java.util.regex.Pattern.compile("Exception while loading entries for entrypoint '([^']+)' provided by '([^']+)'");
    static final java.util.regex.Pattern CANT = java.util.regex.Pattern.compile("Cannot load class ([\\w.$]+) in environment type SERVER");

    static final class Ctx { String mod, stage, cls; int indent; boolean load; }

    public static Map<String, Set<String>> load_failures(List<String> lines) {
        Map<String, Set<String>> out = new LinkedHashMap<>();
        List<Ctx> all = new ArrayList<>();
        Ctx top = null, cur = null;
        for (String raw : lines) {

            int ws = raw.indexOf("[world server] ");
            String l = ws >= 0 ? raw.substring(ws + 15) : raw;
            int ind = 0;
            while (ind < l.length() && l.charAt(ind) == '\t') ind++;
            String t = l.substring(ind);
            java.util.regex.Matcher m;
            if ((m = TOP.matcher(t)).find() && !t.startsWith("Suppressed:")) {
                top = new Ctx(); top.stage = m.group(1); top.mod = m.group(2); top.cls = m.group(3); top.indent = ind; cur = top; all.add(top);
                continue;
            }
            if (t.startsWith("Suppressed:")) {
                cur = new Ctx(); cur.indent = ind;
                if ((m = SUB.matcher(t)).find()) { cur.stage = m.group(1); cur.mod = m.group(2); all.add(cur); }
                continue;
            }
            if (t.startsWith("Caused by:") && top != null && ind <= top.indent) cur = top;
            if (cur == null) continue;
            if ((m = CANT.matcher(t)).find()) { cur.load = true; if (cur != top && cur.cls == null) cur.cls = m.group(1); }
            if (t.contains("DefaultLanguageAdapter.create") || t.contains("EntrypointStorage$NewEntry.getOrCreate")) cur.load = true;
        }
        for (Ctx c : all) if (c.mod != null && c.load) out.computeIfAbsent(c.mod, k -> new LinkedHashSet<>()).add(c.cls != null ? c.cls : "stage:" + c.stage);
        return out;
    }

    static final java.util.regex.Pattern NO_CLIENT = java.util.regex.Pattern.compile("(?:NoClassDefFoundError|ClassNotFoundException): (net[/.]minecraft[/.]client[/.]\\S+)");
    static final java.util.regex.Pattern FRAME = java.util.regex.Pattern.compile("^\\s*at ([\\w$.]+)\\.([\\w$<>]+)\\(");
    public static Map<String, Set<String>> client_frames(List<String> lines, Map<String, String> classes) {
        Map<String, Set<String>> out = new LinkedHashMap<>();
        boolean in = false;
        for (String raw : lines) {
            int ws = raw.indexOf("[world server] ");
            String l = ws >= 0 ? raw.substring(ws + 15) : raw;
            if (NO_CLIENT.matcher(l).find()) { in = true; continue; }
            if (!in) continue;
            java.util.regex.Matcher m = FRAME.matcher(l);
            if (!m.find()) { String t = l.trim(); if (!t.startsWith("at ") && !t.startsWith("...") && !t.isEmpty()) in = false; continue; }

            if (ModCrash.HANDLER.matcher(m.group(2)).find()) { in = false; continue; }
            String cls = m.group(1), id = classes.get(cls.replace('.', '/'));
            if (id == null || "openhouse".equals(id)) continue;
            out.computeIfAbsent(id, k -> new LinkedHashSet<>()).add(cls + "#" + m.group(2));
            in = false;
        }
        return out;
    }

    public static Map<String, Set<String>> learned(File f) {
        Map<String, Set<String>> out = new LinkedHashMap<>();
        if (stale(f)) return out;
        java.util.Properties p = new java.util.Properties();
        if (f != null && f.isFile()) try (java.io.Reader r = new java.io.InputStreamReader(new java.io.FileInputStream(f), StandardCharsets.UTF_8)) { p.load(r); } catch (IOException ignored) { }
        for (String k : p.stringPropertyNames()) out.put(k, new LinkedHashSet<>(java.util.Arrays.asList(p.getProperty(k).split(","))));
        return out;
    }

    static final String STAMP = "# learned by openhouse ";
    public static boolean stale(File f) {
        if (f == null || !f.isFile()) return false;
        try {
            for (String l : new String(java.nio.file.Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8).split("\\R"))
                if (l.startsWith(STAMP)) return !l.substring(STAMP.length()).trim().equals(openhouse.Version.VERSION);
        } catch (IOException ignored) { }
        return true;
    }

    public static boolean learn(File f, String id, String version, Set<String> classes) {
        Map<String, Set<String>> all = learned(f);
        Set<String> s = all.computeIfAbsent(id + "@" + version, k -> new LinkedHashSet<>());

        boolean got = false;
        for (String c : classes) got |= c.startsWith("stage:") || c.endsWith("!") || !s.contains(c) ? s.add(c) : s.add(c + "!") || c.indexOf('#') > 0 && s.add(c + "!!");
        if (!got) return false;
        write_learned(f, all);
        return true;
    }

    public static void forget(File f, Set<String> ids) {
        Map<String, Set<String>> all = learned(f);
        if (all.keySet().removeIf(k -> ids.contains(k.substring(0, Math.max(0, k.lastIndexOf('@')))))) write_learned(f, all);
    }

    static void write_learned(File f, Map<String, Set<String>> all) {
        try {
            f.getParentFile().mkdirs();
            StringBuilder b = new StringBuilder("# Startup parts of mods that can't load on a server: OpenHouse runs these mods on the server without them.\n"
                    + "# mod@version = classes. Delete a line (or this file) to try that mod whole again.\n" + STAMP + openhouse.Version.VERSION + "\n");
            for (Map.Entry<String, Set<String>> e : all.entrySet()) b.append(e.getKey()).append('=').append(String.join(",", e.getValue())).append('\n');
            java.nio.file.Files.write(f.toPath(), b.toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException ignored) { }
    }

    public static Plan plan(File jar) {
        Plan p = new Plan();
        try (ZipFile z = new ZipFile(jar)) {
            Map<String, Object> fmj = openhouse.Json.obj(openhouse.Json.parse(ClientCode.text(z, "fabric.mod.json")));
            if (fmj == null || "client".equals(openhouse.Json.str(fmj.get("environment")))) return null;
            Map<String, List<String>> mx = ClientCode.clientMixins(jar);
            if (mx != null) p.mixins.putAll(mx);
            Map<String, Object> eps = openhouse.Json.obj(fmj.get("entrypoints"));
            Set<String> startups = new LinkedHashSet<>();
            if (eps != null) for (Map.Entry<String, Object> st : eps.entrySet()) for (Object e : CLIENT_STAGES.contains(st.getKey()) ? java.util.Collections.emptyList() : ClientCode.list(st.getValue())) {
                String cls = entry_class(e);
                if (cls == null || p.drop_entry.contains(cls)) continue;
                byte[] b = ClientCode.bytes(z, cls.replace('.', '/') + ".class");
                if (b != null && cant_load(b)) p.drop_entry.add(cls);
                else if (b != null) startups.add(cls);
            }
            if (!"openhouse".equals(openhouse.Json.str(fmj.get("id")))) ClientCut.scan(z, p, fmj);
            for (String cls : startups) if (!p.drop_entry.contains(cls)) { dead_ends(z, cls, p); unverifiable(z, cls, p); }
            poisoned(z, p);

            for (java.util.Enumeration<? extends ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
                ZipEntry ze = en.nextElement();
                if (!ze.getName().endsWith(".class") || ze.getSize() > 1024 * 1024) continue;
                byte[] b = ClientCode.bytes(z, ze.getName());
                if (b == null || !has(b, NET_MSG) || !has(b, "handleClientEnv")) continue;
                ClientCode.Pool cp = ClientCode.pool(b);
                if (cp == null || !implements_(cp, b, NET_MSG)) continue;
                if (client_refs(cp) && method_named(cp, b, "handleClientEnv")) p.strip.computeIfAbsent(ze.getName(), k -> new LinkedHashSet<>()).add("handleClientEnv");
            }
            for (Map.Entry<String, Set<String>> e : p.strip.entrySet()) {
                Set<String> c = p.cut.get(e.getKey());
                if (c != null && c.removeIf(m -> e.getValue().contains(m.substring(0, m.indexOf('(')))) && c.isEmpty()) p.cut.remove(e.getKey());
            }
        } catch (IOException | RuntimeException ignored) {
            return null;
        }
        return p.empty() ? null : p;
    }

    public static String[] id_version(File jar) {
        try (ZipFile z = new ZipFile(jar)) {
            Map<String, Object> fmj = openhouse.Json.obj(openhouse.Json.parse(ClientCode.text(z, "fabric.mod.json")));
            String id = fmj == null ? null : openhouse.Json.str(fmj.get("id"));
            return id == null ? null : new String[] { id, String.valueOf(fmj.get("version")) };
        } catch (IOException | RuntimeException e) { return null; }
    }

    static String entry_class(Object e) {
        String s = openhouse.Json.str(e);
        if (s == null) { Map<String, Object> o = openhouse.Json.obj(e); s = o == null ? null : openhouse.Json.str(o.get("value")); }
        if (s == null) return null;
        int k = s.indexOf("::");
        return k < 0 ? s : s.substring(0, k);
    }

    static boolean cant_load(byte[] b) {
        ClientCode.Pool p = ClientCode.pool(b);
        if (p == null) return false;
        if (ClientCode.isClientOnly(p, b)) return true;
        int i = p.body;
        String sup = ClientCode.className(p, ClientCode.u2(b, i + 4));
        if (sup != null && sup.startsWith(CLIENT)) return true;
        int n = ClientCode.u2(b, i + 6);
        for (int k = 0; k < n; k++) { String in = ClientCode.className(p, ClientCode.u2(b, i + 8 + 2 * k)); if (in != null && in.startsWith(CLIENT)) return true; }
        byte[] code = code_of(p, b, "<clinit>");
        return code != null && straight_client(p, code);
    }

    static Set<String> client_shaped(ZipFile z, String cls) throws IOException {
        byte[] b = ClientCode.bytes(z, cls.replace('.', '/') + ".class");
        if (b == null || cant_load(b)) return null;
        ClientCode.Pool p = ClientCode.pool(b);
        if (p == null) return null;
        Set<String> out = new LinkedHashSet<>();
        methods(p, b, (name, desc, acc, at) -> {
            if (name.startsWith("<") || (acc & 0x0500) != 0) return false;
            if (desc.contains("L" + CLIENT)) { out.add(name); return false; }
            if ((acc & 0x1000) == 0) return false;
            byte[] c = code_at(p, b, at);
            if (c != null && walk_client(p, c, true)) out.add(name);
            return false;
        });
        Plan v = new Plan();
        unverifiable(z, cls, v);
        for (Set<String> s : v.strip.values()) out.addAll(s);
        return out;
    }

    static void unverifiable(ZipFile z, String cls, Plan plan) throws IOException {
        String file = cls.replace('.', '/') + ".class";
        byte[] b = ClientCode.bytes(z, file);
        ClientCode.Pool p = b == null ? null : ClientCode.pool(b);
        if (p == null || cant_load(b)) return;
        methods(p, b, (name, desc, acc, at) -> {
            if (name.startsWith("<") || (acc & 0x0500) != 0) return false;
            byte[] c = code_at(p, b, at);
            Set<String> had = plan.cut.get(file);
            if (c != null && (had == null || !had.contains(name + desc)) && mismatch(p, c, desc)) plan.strip.computeIfAbsent(file, k -> new LinkedHashSet<>()).add(name);
            return false;
        });
    }

    static boolean mismatch(ClientCode.Pool p, byte[] c, String own) {
        String top = null;
        for (int i = 0; i < c.length; ) {
            int op = c[i] & 0xFF, len = op_len(c, i);
            if (len <= 0) return false;
            String made = null, want = null;
            if (op == 0xb0) want = client_of(own.substring(own.indexOf(')') + 1));
            if (op == 0xc0 && i + 2 < c.length) made = client_name(ClientCode.className(p, ClientCode.u2(c, i + 1)));
            if (op >= 0xb2 && op <= 0xb9 && i + 2 < c.length) {
                int idx = ClientCode.u2(c, i + 1);
                String d = member_desc(p, idx), n = ClientCode.memberName(p, idx);
                if (d != null) {
                    if (op == 0xb2 || op == 0xb4) made = client_of(d);
                    else if (op == 0xb3 || op == 0xb5) want = client_of(d);
                    else {
                        int r = d.indexOf(')');
                        want = client_of(last_arg(d.substring(1, r)));

                        made = op == 0xb7 && "<init>".equals(n) ? client_name(ClientCode.className(p, idx)) : client_of(d.substring(r + 1));
                    }
                }
            }
            if (want != null && top != null && !want.equals(top)) return true;
            top = made;
            i += len;
        }
        return false;
    }

    static String client_name(String o) { return o != null && o.startsWith(CLIENT) ? o : null; }
    static String client_of(String d) { return d != null && d.startsWith("L" + CLIENT) && d.endsWith(";") ? d.substring(1, d.length() - 1) : null; }

    static String last_arg(String a) {
        String last = "";
        for (int i = 0; i < a.length(); ) {
            int s = i;
            while (a.charAt(i) == '[') i++;
            i = a.charAt(i) == 'L' ? a.indexOf(';', i) + 1 : i + 1;
            if (i <= 0) return "";
            last = a.substring(s, i);
        }
        return last;
    }

    static String member_desc(ClientCode.Pool p, int idx) {
        if (idx <= 0 || idx >= p.tag.length || p.tag[idx] < 9 || p.tag[idx] > 11) return null;
        int nt = p.b2[idx];
        if (nt <= 0 || nt >= p.tag.length || p.tag[nt] != 12) return null;
        int d = p.b2[nt];
        return d > 0 && d < p.utf8.length ? p.utf8[d] : null;
    }

    static byte[] code_at(ClientCode.Pool p, byte[] b, int at) {
        int ac = ClientCode.u2(b, at), i = at + 2;
        for (int j = 0; j < ac; j++) {
            int len = (int) ClientCode.u4(b, i + 2);
            if ("Code".equals(p.utf8[ClientCode.u2(b, i)])) { int cl = (int) ClientCode.u4(b, i + 10); return java.util.Arrays.copyOfRange(b, i + 14, i + 14 + cl); }
            i += 6 + len;
        }
        return null;
    }

    static boolean straight_client(ClientCode.Pool p, byte[] c) { return walk_client(p, c, false); }

    static boolean walk_client(ClientCode.Pool p, byte[] c, boolean whole) {
        for (int i = 0; i < c.length; ) {
            int op = c[i] & 0xFF, len;
            if (!whole && (op >= 0x99 && op <= 0xa8 || op == 0xaa || op == 0xab || op >= 0xac && op <= 0xb1 || op == 0xbf || op == 0xc6 || op == 0xc7 || op == 0xc8 || op == 0xc9)) return false;
            if ((len = op_len(c, i)) <= 0) return false;

            if (op == 0x12 || op == 0x13 || op >= 0xb2 && op <= 0xb9 || op == 0xbb || op == 0xbd || op == 0xc0 || op == 0xc1 || op == 0xc5) {
                if (i + 2 >= c.length + (op == 0x12 ? 1 : 0)) return false;
                int idx = op == 0x12 ? c[i + 1] & 0xFF : ClientCode.u2(c, i + 1);
                String o = ClientCode.className(p, idx);
                if (o != null && o.startsWith(CLIENT)) return true;
            }
            i += len;
        }
        return false;
    }

    static int op_len(byte[] c, int i) {
        int op = c[i] & 0xFF;
        switch (op) {
            case 0x10: case 0x12: case 0xbc: case 0xa9: return 2;
            case 0x11: case 0x13: case 0x14: case 0x84: return 3;
            case 0x15: case 0x16: case 0x17: case 0x18: case 0x19: case 0x36: case 0x37: case 0x38: case 0x39: case 0x3a: return 2;

            case 0x99: case 0x9a: case 0x9b: case 0x9c: case 0x9d: case 0x9e: case 0x9f: case 0xa0: case 0xa1: case 0xa2:
            case 0xa3: case 0xa4: case 0xa5: case 0xa6: case 0xa7: case 0xa8: case 0xc6: case 0xc7: return 3;
            case 0xc8: case 0xc9: return 5;
            case 0xaa: case 0xab: {
                int q = (i + 4) & ~3;
                if (q + 12 > c.length) return 0;
                int len;
                if (op == 0xaa) { long lo = ClientCode.u4(c, q + 4), hi = ClientCode.u4(c, q + 8); len = q - i + 12 + (int) (((int) hi - (int) lo + 1) * 4L); }
                else len = q - i + 8 + (int) ClientCode.u4(c, q + 4) * 8;
                return Math.max(len, 0);
            }
            case 0xb2: case 0xb3: case 0xb4: case 0xb5: case 0xb6: case 0xb7: case 0xb8: case 0xbb: case 0xbd: case 0xc0: case 0xc1: return 3;
            case 0xb9: case 0xba: return 5;
            case 0xc5: return 4;
            case 0xc4: return i + 1 < c.length && (c[i + 1] & 0xFF) == 0x84 ? 6 : 4;
            default: return 1;
        }
    }

    static boolean first_client(ClientCode.Pool p, byte[] c) {
        for (int i = 0; i < c.length; ) {
            int op = c[i] & 0xFF, len = op_len(c, i);
            if (len <= 0 || op >= 0x99 && op <= 0xb1 || op == 0xbf || op >= 0xc6 && op <= 0xc9 || op == 0xba) return false;
            if (op == 0x12 || op == 0x13 || op >= 0xb2 && op <= 0xb9 || op == 0xbb || op == 0xbd || op == 0xc0 || op == 0xc1 || op == 0xc5) {
                if (i + 2 >= c.length + (op == 0x12 ? 1 : 0)) return false;
                String o = ClientCode.className(p, op == 0x12 ? c[i + 1] & 0xFF : ClientCode.u2(c, i + 1));
                if (o != null) return o.startsWith(CLIENT);
            }
            i += len;
        }
        return false;
    }

    static void dead_ends(ZipFile z, String cls, Plan plan) throws IOException {
        byte[] b = ClientCode.bytes(z, cls.replace('.', '/') + ".class");
        ClientCode.Pool p = b == null ? null : ClientCode.pool(b);
        if (p == null) return;
        Set<String> calls = new LinkedHashSet<>();
        methods(p, b, (name, desc, acc, at) -> {
            byte[] c = code_at(p, b, at);
            for (int i = 0; c != null && i < c.length; ) {
                int len = op_len(c, i);
                if (len <= 0) break;
                if ((c[i] & 0xFF) == 0xb8 && i + 2 < c.length) {
                    int idx = ClientCode.u2(c, i + 1);
                    String o = ClientCode.className(p, idx), n = ClientCode.memberName(p, idx);
                    if (o != null && n != null && !o.startsWith("net/minecraft/") && !o.startsWith("java")) calls.add(o + " " + n);
                }
                i += len;
            }
            return false;
        });
        for (String call : calls) {
            String owner = call.substring(0, call.indexOf(' ')), name = call.substring(call.indexOf(' ') + 1);
            byte[] tb = ClientCode.bytes(z, owner + ".class");
            ClientCode.Pool tp = tb == null ? null : ClientCode.pool(tb);
            if (tp == null || name.startsWith("<")) continue;

            boolean[] all = { true, false };
            methods(tp, tb, (n, d, acc, at) -> {
                if (!n.equals(name)) return false;
                byte[] c = code_at(tp, tb, at);
                if (c == null || !first_client(tp, c)) all[0] = false; else all[1] = true;
                return false;
            });
            if (all[0] && all[1]) plan.strip.computeIfAbsent(owner + ".class", k -> new LinkedHashSet<>()).add(name);
        }
    }

    static boolean client_refs(ClientCode.Pool p) {
        for (int i = 1; i < p.tag.length; i++) {
            if (p.tag[i] != 7) continue;
            String o = ClientCode.className(p, i);
            if (o != null && (o.startsWith(CLIENT) || o.contains("L" + CLIENT))) return true;
        }
        return false;
    }

    static boolean implements_(ClientCode.Pool p, byte[] b, String iface) {
        int n = ClientCode.u2(b, p.body + 6);
        for (int k = 0; k < n; k++) if (iface.equals(ClientCode.className(p, ClientCode.u2(b, p.body + 8 + 2 * k)))) return true;
        return false;
    }

    static void poisoned(ZipFile z, Plan p) throws IOException {
        Set<String> dropped = new java.util.HashSet<>();
        for (String d : p.drop_entry) dropped.add(d.replace('.', '/'));
        Map<String, Boolean> memo = new java.util.HashMap<>();
        Map<String, Object> fmj = openhouse.Json.obj(openhouse.Json.parse(ClientCode.text(z, "fabric.mod.json")));
        if (fmj == null) return;
        for (Object cfg : ClientCode.list(fmj.get("mixins"))) {
            String name = openhouse.Json.str(cfg);
            if (name == null) { Map<String, Object> o = openhouse.Json.obj(cfg); name = o == null ? null : openhouse.Json.str(o.get("config")); }
            String t = name == null ? null : ClientCode.text(z, name);
            Map<String, Object> cj = null;
            if (t != null) try { cj = openhouse.Json.obj(openhouse.Json.parse(t)); } catch (RuntimeException ignored) { }
            if (cj == null) continue;
            String pkg = openhouse.Json.str(cj.get("package"));
            pkg = pkg == null ? "" : pkg.replace('.', '/') + "/";
            List<String> moved = p.mixins.computeIfAbsent(name, k -> new ArrayList<>());
            List<Object> common = new ArrayList<>(ClientCode.list(cj.get("mixins")));
            common.addAll(ClientCode.list(cj.get("server")));
            for (Object m : common) {
                String mn = openhouse.Json.str(m);
                if (mn == null || moved.contains(mn)) continue;
                String cls = pkg + mn.replace('.', '/');
                byte[] b = ClientCode.bytes(z, cls + ".class");
                ClientCode.Pool cp = b == null ? null : ClientCode.pool(b);
                if (cp == null) continue;
                for (int i = 1; i < cp.tag.length; i++) {
                    if (cp.tag[i] != 9 && cp.tag[i] != 10 && cp.tag[i] != 11) continue;
                    String o = ClientCode.className(cp, i);
                    if (o == null || o.equals(cls) || !bad_init(z, o, dropped, memo, 0)) continue;
                    moved.add(mn);
                    break;
                }
            }
            if (moved.isEmpty()) p.mixins.remove(name);
        }
    }

    static boolean bad_init(ZipFile z, String cls, Set<String> dropped, Map<String, Boolean> memo, int depth) throws IOException {
        Boolean known = memo.get(cls);
        if (known != null) return known;
        memo.put(cls, false);
        byte[] b = ClientCode.bytes(z, cls + ".class");
        if (b == null) return false;
        boolean bad = dropped.contains(cls) || cant_load(b);
        if (!bad && depth < 6) {
            ClientCode.Pool p = ClientCode.pool(b);
            byte[] code = p == null ? null : code_of(p, b, "<clinit>");
            if (code != null) for (String o : init_touches(p, code)) if (!o.equals(cls) && bad_init(z, o, dropped, memo, depth + 1)) { bad = true; break; }
        }
        memo.put(cls, bad);
        return bad;
    }

    static Set<String> init_touches(ClientCode.Pool p, byte[] c) {
        Set<String> out = new LinkedHashSet<>();
        for (int i = 0; i < c.length; ) {
            int op = c[i] & 0xFF, len;
            switch (op) {
                case 0x10: case 0x12: case 0xbc: case 0xa9: len = 2; break;
                case 0x11: case 0x13: case 0x14: case 0x84: len = 3; break;
                case 0x15: case 0x16: case 0x17: case 0x18: case 0x19: case 0x36: case 0x37: case 0x38: case 0x39: case 0x3a: len = 2; break;
                case 0x99: case 0x9a: case 0x9b: case 0x9c: case 0x9d: case 0x9e: case 0x9f: case 0xa0: case 0xa1: case 0xa2:
                case 0xa3: case 0xa4: case 0xa5: case 0xa6: case 0xa7: case 0xa8: case 0xc6: case 0xc7: len = 3; break;
                case 0xc8: case 0xc9: len = 5; break;
                case 0xb2: case 0xb3: case 0xb4: case 0xb5: case 0xb6: case 0xb7: case 0xb8: case 0xbb: case 0xbd: case 0xc0: case 0xc1: len = 3; break;
                case 0xb9: case 0xba: len = 5; break;
                case 0xc5: len = 4; break;
                case 0xc4: len = i + 1 < c.length && (c[i + 1] & 0xFF) == 0x84 ? 6 : 4; break;
                case 0xaa: case 0xab: {
                    int q = (i + 4) & ~3;
                    if (q + 12 > c.length) return out;
                    if (op == 0xaa) { long lo = ClientCode.u4(c, q + 4), hi = ClientCode.u4(c, q + 8); len = q - i + 12 + (int) (((int) hi - (int) lo + 1) * 4L); }
                    else len = q - i + 8 + (int) ClientCode.u4(c, q + 4) * 8;
                    if (len <= 0) return out;
                    break;
                }
                default: len = 1;
            }
            if ((op == 0xb2 || op == 0xb3 || op == 0xb8 || op == 0xbb) && i + 2 < c.length) {
                String o = ClientCode.className(p, ClientCode.u2(c, i + 1));
                if (o != null) out.add(o);
            }
            i += len;
        }
        return out;
    }

    static boolean has(byte[] b, String s) {
        byte[] n = s.getBytes(StandardCharsets.UTF_8);
        outer: for (int i = 0; i + n.length <= b.length; i++) {
            for (int k = 0; k < n.length; k++) if (b[i + k] != n[k]) continue outer;
            return true;
        }
        return false;
    }

    interface MethodVisit { boolean at(String name, String desc, int access, int attr_count_at); }

    static int methods(ClientCode.Pool p, byte[] b, MethodVisit v) {
        int i = p.body + 6;
        i += 2 + 2 * ClientCode.u2(b, i);
        for (int pass = 0; pass < 2; pass++) {
            int cnt = ClientCode.u2(b, i);
            i += 2;
            for (int k = 0; k < cnt; k++) {
                int access = ClientCode.u2(b, i), name = ClientCode.u2(b, i + 2), desc = ClientCode.u2(b, i + 4);
                if (pass == 1 && v != null && v.at(p.utf8[name], p.utf8[desc], access, i + 6)) return i;
                i += 6;
                int ac = ClientCode.u2(b, i);
                i += 2;
                for (int j = 0; j < ac; j++) i += 6 + (int) ClientCode.u4(b, i + 2);
            }
        }
        return -1;
    }

    static boolean method_named(ClientCode.Pool p, byte[] b, String n) {
        return methods(p, b, (name, desc, acc, at) -> name.equals(n)) >= 0;
    }

    static byte[] code_of(ClientCode.Pool p, byte[] b, String n) {
        byte[][] out = new byte[1][];
        methods(p, b, (name, desc, acc, at) -> {
            if (!name.equals(n)) return false;
            int ac = ClientCode.u2(b, at), i = at + 2;
            for (int j = 0; j < ac; j++) {
                int len = (int) ClientCode.u4(b, i + 2);
                if ("Code".equals(p.utf8[ClientCode.u2(b, i)])) {
                    int cl = (int) ClientCode.u4(b, i + 10);
                    out[0] = java.util.Arrays.copyOfRange(b, i + 14, i + 14 + cl);
                }
                i += 6 + len;
            }
            return true;
        });
        return out[0];
    }

    static byte[] strip(byte[] b, Set<String> names) throws IOException {
        ClientCode.Pool p = ClientCode.pool(b);
        if (p == null) throw new IOException("not a class file");
        java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream(b.length);
        int i = p.body + 6;
        i += 2 + 2 * ClientCode.u2(b, i);
        int fc = ClientCode.u2(b, i);
        i += 2;
        for (int k = 0; k < fc; k++) { i += 6; int ac = ClientCode.u2(b, i); i += 2; for (int j = 0; j < ac; j++) i += 6 + (int) ClientCode.u4(b, i + 2); }
        o.write(b, 0, i);
        int mc = ClientCode.u2(b, i);
        o.write(b, i, 2);
        i += 2;
        for (int k = 0; k < mc; k++) {
            int start = i, access = ClientCode.u2(b, i);
            String name = p.utf8[ClientCode.u2(b, i + 2)], desc = p.utf8[ClientCode.u2(b, i + 4)];
            i += 6;
            int ac = ClientCode.u2(b, i);
            i += 2;
            if (!names.contains(name) && !names.contains(name + desc) || (access & 0x0500) != 0) {
                for (int j = 0; j < ac; j++) i += 6 + (int) ClientCode.u4(b, i + 2);
                o.write(b, start, i - start);
                continue;
            }
            o.write(b, start, 8);
            for (int j = 0; j < ac; j++) {
                int len = (int) ClientCode.u4(b, i + 2);
                if (!"Code".equals(p.utf8[ClientCode.u2(b, i)])) { o.write(b, i, 6 + len); i += 6 + len; continue; }
                byte[] code = empty_code(desc);
                int locals = args_size(desc) + ((access & 0x0008) != 0 ? 0 : 1);
                java.nio.ByteBuffer nb = java.nio.ByteBuffer.allocate(6 + 12 + code.length);
                nb.put(b, i, 2).putInt(12 + code.length).putShort((short) 2).putShort((short) locals).putInt(code.length).put(code).putShort((short) 0).putShort((short) 0);
                o.write(nb.array());
                i += 6 + len;
            }
        }
        o.write(b, i, b.length - i);
        return o.toByteArray();
    }

    static byte[] empty_code(String desc) {
        char r = desc.charAt(desc.indexOf(')') + 1);
        switch (r) {
            case 'V': return new byte[] { (byte) 0xb1 };
            case 'J': return new byte[] { 0x09, (byte) 0xad };
            case 'F': return new byte[] { 0x0b, (byte) 0xae };
            case 'D': return new byte[] { 0x0e, (byte) 0xaf };
            case 'L': case '[': return new byte[] { 0x01, (byte) 0xb0 };
            default: return new byte[] { 0x03, (byte) 0xac };
        }
    }

    static int args_size(String desc) {
        int n = 0;
        for (int i = 1; desc.charAt(i) != ')'; i++) {
            char c = desc.charAt(i);
            if (c == 'J' || c == 'D') n += 2;
            else { n++; if (c == '[') { while (desc.charAt(i) == '[') i++; if (desc.charAt(i) == 'L') i = desc.indexOf(';', i); }
                   else if (c == 'L') i = desc.indexOf(';', i); }
        }
        return n;
    }

    public static void write(File jar, Plan plan, File to) throws IOException {
        File tmp = new File(to.getPath() + ".tmp");
        to.getParentFile().mkdirs();
        try (ZipFile in = new ZipFile(jar); java.util.zip.ZipOutputStream out = new java.util.zip.ZipOutputStream(new java.io.FileOutputStream(tmp))) {
            Set<String> had = new java.util.HashSet<>();
            for (java.util.Enumeration<? extends ZipEntry> en = in.entries(); en.hasMoreElements(); ) {
                ZipEntry z = en.nextElement();
                if (!had.add(z.getName())) continue;
                byte[] b;
                try (InputStream s = in.getInputStream(z)) { b = s.readAllBytes(); }
                List<String> off = plan.mixins.get(z.getName());
                if (off != null) b = ClientCode.trim_config(new String(b, StandardCharsets.UTF_8), off).getBytes(StandardCharsets.UTF_8);
                if (z.getName().equals("fabric.mod.json") && !plan.drop_entry.isEmpty()) b = drop_entries(new String(b, StandardCharsets.UTF_8), plan.drop_entry).getBytes(StandardCharsets.UTF_8);
                Set<String> cu = plan.cut.get(z.getName()), st = plan.strip.get(z.getName());
                if (cu != null) b = ClientCut.apply(in, z.getName(), b, cu);
                if (st != null) b = strip(b, st);
                ZipEntry n = new ZipEntry(z.getName());
                n.setTime(z.getTime());
                out.putNextEntry(n);
                out.write(b);
                out.closeEntry();
            }
        } catch (IOException | RuntimeException x) {
            tmp.delete();
            throw x instanceof IOException ? (IOException) x : new IOException(x);
        }
        java.nio.file.Files.move(tmp.toPath(), to.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    @SuppressWarnings("unchecked")
    static String drop_entries(String json, Set<String> drop) {
        Map<String, Object> fmj = openhouse.Json.obj(openhouse.Json.parse(json));
        Map<String, Object> eps = fmj == null ? null : openhouse.Json.obj(fmj.get("entrypoints"));
        if (eps == null) return json;
        for (Map.Entry<String, Object> e : eps.entrySet()) {
            if (!(e.getValue() instanceof List)) continue;
            List<Object> l = new ArrayList<>((List<Object>) e.getValue());
            l.removeIf(x -> drop.contains(entry_class(x)));
            e.setValue(l);
        }
        return openhouse.Json.write(fmj);
    }
}
