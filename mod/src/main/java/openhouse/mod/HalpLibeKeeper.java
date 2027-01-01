package openhouse.mod;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.metadata.version.VersionPredicate;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public final class HalpLibeKeeper {
    private HalpLibeKeeper() { }

    static final String PROJECT = "IIu8YulV";
    static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("OpenHouse");

    static boolean off() { return "off".equals(System.getProperty("openhouse.halplibe")); }

    static final class Cand { String version, url, file, sha512; }

    static List<Cand> releases() throws IOException {
        JsonArray a = JsonParser.parseString(new String(get("https://api.modrinth.com/v2/project/" + PROJECT + "/version", 1 << 20), StandardCharsets.UTF_8)).getAsJsonArray();
        List<Cand> out = new ArrayList<>();
        for (JsonElement e : a) {
            JsonObject v = e.getAsJsonObject();
            if (!"release".equals(str(v, "version_type"))) continue;
            JsonArray fs = v.getAsJsonArray("files");
            if (fs == null || fs.size() == 0) continue;
            JsonObject f = fs.get(0).getAsJsonObject();
            for (JsonElement fe : fs) if (fe.getAsJsonObject().has("primary") && fe.getAsJsonObject().get("primary").getAsBoolean()) f = fe.getAsJsonObject();
            Cand c = new Cand();
            c.version = str(v, "version_number"); c.url = str(f, "url"); c.file = str(f, "filename");
            c.sha512 = f.has("hashes") ? str(f.getAsJsonObject("hashes"), "sha512") : null;
            if (c.version != null && c.url != null && c.file != null && c.file.endsWith(".jar")) out.add(c);
        }
        return out;
    }

    static boolean tag_fits(String version, String bta) {
        int p = version.indexOf('+');
        if (p < 0) return true;
        String t = version.substring(p + 1);
        int dash = t.indexOf('-');
        if (dash > 0) t = t.substring(0, dash);
        return bta.equals(t) || bta.startsWith(t + ".") || bta.startsWith(t + "_");
    }

    static boolean jar_fits(byte[] jar) {
        try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(jar))) {
            for (ZipEntry e; (e = z.getNextEntry()) != null; ) {
                if (!e.getName().equals("fabric.mod.json")) continue;
                JsonObject m = JsonParser.parseString(new String(z.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
                if (!"halplibe".equals(str(m, "id"))) return false;
                JsonObject dep = m.getAsJsonObject("depends");
                if (dep == null) return true;
                Version loader = FabricLoader.getInstance().getModContainer("fabricloader").map(c -> c.getMetadata().getVersion()).orElse(null);
                if (loader != null && dep.has("fabricloader") && !VersionPredicate.parse(dep.get("fabricloader").getAsString()).test(loader)) return false;
                if (dep.has("java") && !VersionPredicate.parse(dep.get("java").getAsString()).test(Version.parse(String.valueOf(Runtime.version().feature())))) return false;
                return true;
            }
        } catch (Exception e) { return false; }
        return false;
    }

    static final String MIXIN = "Lorg/spongepowered/asm/mixin/Mixin;", SHADOW = "Lorg/spongepowered/asm/mixin/Shadow;";
    static int misfits(byte[] jar) {
        java.util.Map<String, byte[]> files = new java.util.HashMap<>();
        try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(jar))) {
            for (ZipEntry e; (e = z.getNextEntry()) != null; ) if (!e.isDirectory()) files.put(e.getName(), z.readAllBytes());
        } catch (Exception e) { return 999; }
        List<String> mix = new ArrayList<>();
        java.util.Map<String, Integer> req_of = new java.util.HashMap<>();
        java.util.Map<String, JsonObject> ref_of = new java.util.HashMap<>();
        try {
            JsonObject m = JsonParser.parseString(new String(files.get("fabric.mod.json"), StandardCharsets.UTF_8)).getAsJsonObject();
            if (m.has("mixins")) for (JsonElement ce : m.getAsJsonArray("mixins")) {
                String cfg = ce.isJsonObject() ? str(ce.getAsJsonObject(), "config") : ce.getAsString();
                byte[] cb = cfg == null ? null : files.get(cfg);
                if (cb == null) continue;
                JsonObject c = JsonParser.parseString(new String(cb, StandardCharsets.UTF_8)).getAsJsonObject();
                String pkg = str(c, "package");
                int req = 0; JsonObject ref = null;
                try { req = c.getAsJsonObject("injectors").get("defaultRequire").getAsInt(); } catch (Exception ignored) { }
                try { ref = JsonParser.parseString(new String(files.get(str(c, "refmap")), StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("mappings"); } catch (Exception ignored) { }
                for (String k : new String[] { "mixins", "client", "server" }) if (c.has(k) && pkg != null)
                    for (JsonElement n : c.getAsJsonArray(k)) {
                        String mn = (pkg + "." + n.getAsString()).replace('.', '/');
                        mix.add(mn); req_of.put(mn, req);
                        if (ref != null && ref.has(mn) && ref.get(mn).isJsonObject()) ref_of.put(mn, ref.getAsJsonObject(mn));
                    }
            }
        } catch (Exception e) { return 999; }
        int bad = 0;
        for (String mc : mix) {
            byte[] b = files.get(mc + ".class");
            if (b == null) continue;
            org.objectweb.asm.tree.ClassNode cn = new org.objectweb.asm.tree.ClassNode();
            new org.objectweb.asm.ClassReader(b).accept(cn, org.objectweb.asm.ClassReader.SKIP_CODE);
            List<String> tgts = new ArrayList<>();
            List<String> shadows = new ArrayList<>();
            for (org.objectweb.asm.tree.AnnotationNode a : anns(cn.invisibleAnnotations, cn.visibleAnnotations)) {
                if (!MIXIN.equals(a.desc) || a.values == null) continue;
                for (int i = 0; i + 1 < a.values.size(); i += 2) {
                    Object v = a.values.get(i + 1);
                    if (!(v instanceof List)) continue;
                    for (Object o : (List<?>) v) {
                        if (o instanceof org.objectweb.asm.Type) tgts.add(((org.objectweb.asm.Type) o).getInternalName());
                        else if (o instanceof String) tgts.add(((String) o).replace('.', '/'));
                    }
                }
            }
            for (org.objectweb.asm.tree.MethodNode mn : cn.methods) if (has(SHADOW, mn.invisibleAnnotations, mn.visibleAnnotations)) shadows.add(mn.name.replace("shadow$", ""));
            for (org.objectweb.asm.tree.FieldNode fn : cn.fields) if (has(SHADOW, fn.invisibleAnnotations, fn.visibleAnnotations)) shadows.add(fn.name.replace("shadow$", ""));
            boolean ok = true;
            for (String t : tgts) {
                if (game_class(t) == null) { ok = false; break; }
                for (String s : shadows) if (!has_member(t, s, 0)) { ok = false; break; }
                if (!ok) break;
            }
            if (ok) {
                String lost = lost_hook(cn, tgts, req_of.getOrDefault(mc, 0), ref_of.get(mc));
                if (lost != null) { ok = false; LOG.info("its hook {} has nowhere to land in this game", lost); }
            }
            if (!ok) bad++;
        }
        return bad;
    }

    static final String INJ = "Lorg/spongepowered/asm/mixin/injection/", MEX = "Lcom/llamalad7/mixinextras/injector/";
    static final java.util.Map<String, org.objectweb.asm.tree.ClassNode> CODE = new java.util.HashMap<>();
    static org.objectweb.asm.tree.ClassNode game_code(String internal) {
        if (CODE.containsKey(internal)) return CODE.get(internal);
        org.objectweb.asm.tree.ClassNode cn = null;
        try (InputStream in = HalpLibeKeeper.class.getClassLoader().getResourceAsStream(internal + ".class")) {
            if (in != null) { cn = new org.objectweb.asm.tree.ClassNode(); new org.objectweb.asm.ClassReader(in.readAllBytes()).accept(cn, org.objectweb.asm.ClassReader.SKIP_DEBUG | org.objectweb.asm.ClassReader.SKIP_FRAMES); }
        } catch (Exception e) { cn = null; }
        CODE.put(internal, cn);
        return cn;
    }

    static String lost_hook(org.objectweb.asm.tree.ClassNode mixin, List<String> tgts, int def_req, JsonObject ref) {
        for (org.objectweb.asm.tree.MethodNode mn : mixin.methods) for (org.objectweb.asm.tree.AnnotationNode a : anns(mn.invisibleAnnotations, mn.visibleAnnotations)) {
            if (a.values == null || !(a.desc.startsWith(INJ) || a.desc.startsWith(MEX))) continue;
            List<String> sels = new ArrayList<>();
            List<org.objectweb.asm.tree.AnnotationNode> ats = new ArrayList<>();
            int req = def_req; boolean odd = false;
            for (int i = 0; i + 1 < a.values.size(); i += 2) {
                String k = String.valueOf(a.values.get(i)); Object v = a.values.get(i + 1);
                if (k.equals("method") && v instanceof List) for (Object o : (List<?>) v) sels.add(String.valueOf(o));
                else if (k.equals("at") && v instanceof org.objectweb.asm.tree.AnnotationNode) ats.add((org.objectweb.asm.tree.AnnotationNode) v);
                else if (k.equals("at") && v instanceof List) { for (Object o : (List<?>) v) if (o instanceof org.objectweb.asm.tree.AnnotationNode) ats.add((org.objectweb.asm.tree.AnnotationNode) o); }
                else if (k.equals("require") && v instanceof Integer) req = (Integer) v;
                else if (k.equals("slice") || k.equals("target")) odd = true;
            }
            if (req < 1 || odd || sels.isEmpty()) continue;
            for (String t : tgts) {
                org.objectweb.asm.tree.ClassNode g = game_code(t);
                if (g == null) continue;
                int n = 0;
                for (String s : sels) { int c = spots(g, refd(ref, s), ats, ref); if (c < 0) { n = -1; break; } n += c; }
                if (n == 0) return mixin.name.substring(mixin.name.lastIndexOf('/') + 1) + "." + mn.name + " in " + t.substring(t.lastIndexOf('/') + 1);
            }
        }
        return null;
    }
    static String refd(JsonObject ref, String s) { try { return ref != null && ref.has(s) ? ref.get(s).getAsString() : s; } catch (Exception e) { return s; } }

    static String[] member(String s) {
        s = s.trim();
        if (s.isEmpty() || s.startsWith("/") || s.startsWith("@") || s.contains("*") || s.contains("+") || s.contains("{") || s.contains(" ")) return null;
        String owner = null, desc = null;
        int semi = s.indexOf(';'), par = s.indexOf('('), col = s.indexOf(':');
        if (s.startsWith("L") && semi > 0 && (par < 0 || semi < par) && (col < 0 || semi < col)) { owner = s.substring(1, semi); s = s.substring(semi + 1); }
        par = s.indexOf('('); col = s.indexOf(':');
        if (par >= 0) { desc = s.substring(par); s = s.substring(0, par); }
        else if (col >= 0) { desc = s.substring(col + 1); s = s.substring(0, col); }
        int dot = s.lastIndexOf('.');
        if (dot >= 0) { owner = s.substring(0, dot).replace('.', '/'); s = s.substring(dot + 1); }
        return s.isEmpty() ? null : new String[] { owner, s, desc };
    }

    static int spots(org.objectweb.asm.tree.ClassNode g, String sel, List<org.objectweb.asm.tree.AnnotationNode> ats, JsonObject ref) {
        String[] m = member(sel);
        if (m == null) return -1;
        int n = 0;
        for (org.objectweb.asm.tree.MethodNode gm : g.methods) {
            if (!gm.name.equals(m[1]) || m[2] != null && !gm.desc.startsWith(m[2])) continue;
            if (ats.isEmpty()) { n++; continue; }
            for (org.objectweb.asm.tree.AnnotationNode at : ats) { int c = at_spots(gm, at, ref); if (c < 0) return -1; n += c; }
        }
        return n;
    }
    static int at_spots(org.objectweb.asm.tree.MethodNode gm, org.objectweb.asm.tree.AnnotationNode at, JsonObject ref) {
        String val = "", tgt = null; int ord = -1, op = -1;
        if (at.values != null) for (int i = 0; i + 1 < at.values.size(); i += 2) {
            String k = String.valueOf(at.values.get(i)); Object v = at.values.get(i + 1);
            if (k.equals("value")) val = String.valueOf(v);
            else if (k.equals("target")) tgt = String.valueOf(v);
            else if (k.equals("ordinal") && v instanceof Integer) ord = (Integer) v;
            else if (k.equals("opcode") && v instanceof Integer) op = (Integer) v;
            else if (k.equals("slice") && !String.valueOf(v).isEmpty() || k.equals("desc") || k.equals("args")) return -1;
        }
        if (val.equals("HEAD") || val.equals("TAIL") || val.equals("RETURN")) return 1;
        boolean inv = val.equals("INVOKE") || val.equals("INVOKE_ASSIGN"), fld = val.equals("FIELD");
        if (!inv && !fld || tgt == null) return -1;
        String[] m = member(refd(ref, tgt));
        if (m == null) return -1;
        int n = 0;
        for (org.objectweb.asm.tree.AbstractInsnNode in : gm.instructions) {
            if (op >= 0 && in.getOpcode() != op) continue;
            String o, nm, d;
            if (inv && in instanceof org.objectweb.asm.tree.MethodInsnNode) { org.objectweb.asm.tree.MethodInsnNode x = (org.objectweb.asm.tree.MethodInsnNode) in; o = x.owner; nm = x.name; d = x.desc; }
            else if (fld && in instanceof org.objectweb.asm.tree.FieldInsnNode) { org.objectweb.asm.tree.FieldInsnNode x = (org.objectweb.asm.tree.FieldInsnNode) in; o = x.owner; nm = x.name; d = x.desc; }
            else continue;
            if (nm.equals(m[1]) && (m[0] == null || m[0].equals(o)) && (m[2] == null || m[2].equals(d))) n++;
        }
        return ord >= 0 ? (n > ord ? 1 : 0) : n;
    }

    static int missing_statics(byte[] jar) {
        int bad = 0;
        try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(jar))) {
            for (ZipEntry e; (e = z.getNextEntry()) != null; ) {
                if (!e.getName().endsWith(".class")) continue;
                org.objectweb.asm.tree.ClassNode cn = new org.objectweb.asm.tree.ClassNode();
                new org.objectweb.asm.ClassReader(z.readAllBytes()).accept(cn, org.objectweb.asm.ClassReader.SKIP_DEBUG | org.objectweb.asm.ClassReader.SKIP_FRAMES);
                outer:
                for (org.objectweb.asm.tree.MethodNode mn : cn.methods) for (org.objectweb.asm.tree.AbstractInsnNode in : mn.instructions) {
                    if (in.getOpcode() != org.objectweb.asm.Opcodes.INVOKESTATIC) continue;
                    org.objectweb.asm.tree.MethodInsnNode mi = (org.objectweb.asm.tree.MethodInsnNode) in;

                    if (!mi.owner.startsWith("net/minecraft/") || game_class(mi.owner) == null || has_method(mi.owner, mi.name, mi.desc, 0)) continue;
                    LOG.info("HalpLibe calls {}.{}{}, not in BTA {}", mi.owner, mi.name, mi.desc, bta());
                    bad++;
                    break outer;
                }
            }
        } catch (Exception e) { return 0; }
        return bad;
    }
    static boolean has_method(String internal, String name, String desc, int depth) {
        org.objectweb.asm.tree.ClassNode cn = depth > 10 ? null : game_class(internal);
        if (cn == null) return false;
        for (org.objectweb.asm.tree.MethodNode m : cn.methods) if (m.name.equals(name) && m.desc.equals(desc)) return true;
        return cn.superName != null && !cn.superName.startsWith("java/") && has_method(cn.superName, name, desc, depth + 1);
    }
    @SafeVarargs static List<org.objectweb.asm.tree.AnnotationNode> anns(List<org.objectweb.asm.tree.AnnotationNode>... ls) {
        List<org.objectweb.asm.tree.AnnotationNode> out = new ArrayList<>();
        for (List<org.objectweb.asm.tree.AnnotationNode> l : ls) if (l != null) out.addAll(l);
        return out;
    }
    @SafeVarargs static boolean has(String desc, List<org.objectweb.asm.tree.AnnotationNode>... ls) {
        for (org.objectweb.asm.tree.AnnotationNode a : anns(ls)) if (desc.equals(a.desc)) return true;
        return false;
    }
    static final java.util.Map<String, org.objectweb.asm.tree.ClassNode> GAME = new java.util.HashMap<>();
    static org.objectweb.asm.tree.ClassNode game_class(String internal) {
        if (GAME.containsKey(internal)) return GAME.get(internal);
        org.objectweb.asm.tree.ClassNode cn = null;
        try (InputStream in = HalpLibeKeeper.class.getClassLoader().getResourceAsStream(internal + ".class")) {
            if (in != null) { cn = new org.objectweb.asm.tree.ClassNode(); new org.objectweb.asm.ClassReader(in.readAllBytes()).accept(cn, org.objectweb.asm.ClassReader.SKIP_CODE); }
        } catch (Exception e) { cn = null; }
        GAME.put(internal, cn);
        return cn;
    }

    static boolean has_member(String internal, String name, int depth) {
        org.objectweb.asm.tree.ClassNode cn = depth > 10 ? null : game_class(internal);
        if (cn == null) return false;
        for (org.objectweb.asm.tree.MethodNode m : cn.methods) if (m.name.equals(name)) return true;
        for (org.objectweb.asm.tree.FieldNode f : cn.fields) if (f.name.equals(name)) return true;
        return cn.superName != null && !cn.superName.startsWith("java/") && has_member(cn.superName, name, depth + 1);
    }

    static Object[] pick(Set<String> bad) throws IOException {
        String bta = bta();
        int tries = 0, best_n = Integer.MAX_VALUE;
        Object[] best = null;
        Set<String> lines_out = new java.util.HashSet<>();
        for (Cand c : releases()) {
            if (bad.contains(c.version) || !tag_fits(c.version, bta) || lines_out.contains(line(c.version))) continue;
            if (++tries > 20) break;
            byte[] jar = get(c.url, 16 << 20);
            if (c.sha512 != null && !c.sha512.equalsIgnoreCase(sha512(jar))) { LOG.warn("HalpLibe {}: the download doesn't match Modrinth's hash, skipped", c.version); continue; }
            if (!jar_fits(jar)) { lines_out.add(line(c.version)); continue; }
            int n = misfits(jar);

            int ms = n == 0 ? missing_statics(jar) : 0;
            if (n == 0 && ms == 0) return new Object[] { c, jar };
            if (ms > 0) { if (best == null) { best_n = ms + 1000; best = new Object[] { c, jar }; } continue; }
            LOG.info("HalpLibe {}: {} of its mixins don't fit BTA {}, looking further back", c.version, n, bta);
            if (n < best_n) { best_n = n; best = new Object[] { c, jar }; }
            lines_out.add(line(c.version));
        }
        return best;
    }
    static String line(String v) { String[] p = v.split("[.+-]"); return p.length >= 2 ? p[0] + "." + p[1] : v; }

    static File mods() {
        String home = System.getProperty("openhouse.home");
        if (home != null && !home.isEmpty()) return new File(home);
        return CrashReports.mods();
    }

    static List<File> installed() {
        List<File> out = new ArrayList<>();
        File[] js = mods().listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".jar"));
        if (js == null) return out;
        java.util.Map<String, List<File>> by = ModCrash.idsOf(java.util.Arrays.asList(js));
        if (by.containsKey("halplibe")) out.addAll(by.get("halplibe"));
        return out;
    }

    static String version_of(File jar) {
        try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(jar)) {
            ZipEntry e = z.getEntry("fabric.mod.json");
            if (e == null) return null;
            try (InputStream in = z.getInputStream(e)) { return str(JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject(), "version"); }
        } catch (Exception e) { return null; }
    }

    static File state_file() { return new File(OpenHouseMod.dataDir(), "halplibe.properties"); }
    static Properties state() {
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(state_file().toPath())) { p.load(in); } catch (Exception ignored) { }
        return p;
    }
    static Set<String> bad(Properties p) {
        Set<String> s = new LinkedHashSet<>();
        for (String v : p.getProperty("bad", "").split(",")) if (!v.trim().isEmpty()) s.add(v.trim());
        return s;
    }
    static void save(Properties p) {
        try { state_file().getParentFile().mkdirs(); try (java.io.OutputStream o = Files.newOutputStream(state_file().toPath())) { p.store(o, "OpenHouse's HalpLibe keeper (HalpLibeKeeper)"); } }
        catch (Exception e) { LOG.warn("couldn't save the HalpLibe notes: {}", e.toString()); }
    }

    static void put(Cand c, byte[] jar, List<File> old) throws IOException {
        File backups = new File(OpenHouseMod.dataDir(), "backups/halplibe");
        for (File f : old) {
            backups.mkdirs();
            File to = new File(backups, f.getName());
            if (to.exists()) to = new File(backups, System.currentTimeMillis() + "-" + f.getName());
            Files.move(f.toPath(), to.toPath());
        }
        File dst = new File(mods(), c.file);
        File tmp = new File(mods(), c.file + ".part");
        Files.write(tmp.toPath(), jar);
        Files.move(tmp.toPath(), dst.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    static void ensure() {
        if (off() || beta()) return;
        recheck_ours();
        if (FabricLoader.getInstance().isModLoaded("halplibe") || !installed().isEmpty()) return;

        if ("tried".equals(System.getProperty("openhouse.halplibe"))) return;
        try {
            Properties st = state();
            Object[] got = pick(bad(st));
            if (got == null) { LOG.info("no HalpLibe made for BTA {} found to put in", bta()); return; }
            Cand c = (Cand) got[0];
            put(c, (byte[]) got[1], new ArrayList<>());
            st.setProperty("installed", c.version);
            save(st);
            LOG.info("put HalpLibe {} in (the library most BTA mods need), starting the game again with it", c.version);
            again();
        } catch (Throwable t) { LOG.info("couldn't put HalpLibe in this time: {}", t.toString()); }
    }
    static void again() throws IOException {
        List<String> cmd = Relaunch.command(null, null);
        cmd.add(cmd.indexOf("-cp"), "-Dopenhouse.halplibe=tried");
        new ProcessBuilder(cmd).directory(new File(System.getProperty("user.dir"))).redirectErrorStream(true)
                .redirectOutput(new File(OpenHouseMod.dataDir(), "restart.log")).start();
        SortPre.swapping = true;
        System.exit(0);
    }

    static void recheck_ours() {
        if ("tried".equals(System.getProperty("openhouse.halplibe")) || !OpenHouseMod.PACK.isEmpty()) return;
        try {
            List<File> have = installed();
            if (have.size() != 1) return;
            String now = version_of(have.get(0));
            Properties st = state();
            String key = now + "@" + bta();
            if (now == null || !now.equals(st.getProperty("installed")) || key.equals(st.getProperty("checked"))) return;
            if (missing_statics(Files.readAllBytes(have.get(0).toPath())) == 0) { st.setProperty("checked", key); save(st); return; }
            Set<String> bad = bad(st);
            bad.add(now);
            Object[] got = pick(bad);
            if (got == null || ((Cand) got[0]).version.equals(now)) return;
            Cand c = (Cand) got[0];
            st.setProperty("installed", c.version);
            st.setProperty("bad", String.join(",", bad));
            save(st);
            LOG.info("HalpLibe {} can't run on BTA {}: {} goes in instead, starting the game again with it", now, bta(), c.version);
            swap_later(have.get(0), c, (byte[]) got[1]);
        } catch (Throwable t) { LOG.info("couldn't look HalpLibe over: {}", t.toString()); }
    }

    static void swap_later(File old, Cand c, byte[] jar) throws Exception {
        File self = openhouse.Rtc.self();
        if (!self.isFile()) return;
        File next = new File(OpenHouseMod.dataDir(), "halplibe-next");
        next.mkdirs();
        File neu = new File(next, c.file);
        Files.write(neu.toPath(), jar);
        File work = new File(OpenHouseMod.dataDir(), "openhouse-modswap.jar");
        Files.copy(self.toPath(), work.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        List<String> again = Relaunch.command(null, null);
        int at = again.indexOf("-cp");
        again.add(at < 0 ? 1 : at, "-Dopenhouse.halplibe=tried");
        List<String> cmd = new ArrayList<>(java.util.Arrays.asList(
                new File(new File(System.getProperty("java.home"), "bin"), "java").getAbsolutePath(), "-Xmx64m", "-Djava.awt.headless=true",
                "-cp", work.getAbsolutePath(), "openhouse.ModSwap",
                new File(OpenHouseMod.dataDir(), "update.log").getAbsolutePath(), new File(OpenHouseMod.dataDir(), "restart.log").getAbsolutePath(),
                new File(System.getProperty("user.dir")).getAbsolutePath(), new File(OpenHouseMod.dataDir(), "backups/halplibe").getAbsolutePath(),
                old.getAbsolutePath(), neu.getAbsolutePath(), "--"));
        cmd.addAll(again);
        new ProcessBuilder(cmd).redirectErrorStream(true).redirectOutput(new File(OpenHouseMod.dataDir(), "modswap.out")).start();
        SortPre.swapping = true;
        System.exit(0);
    }

    static final String[] LINKAGE = { "NoSuchMethodError", "NoSuchFieldError", "NoClassDefFoundError", "AbstractMethodError", "IncompatibleClassChangeError" };
    static String after_crash(List<String> lines, String blamed) {
        if (off() || beta() || !OpenHouseMod.PACK.isEmpty()) return null;
        boolean wants = false;
        for (String l : lines) {

            if (l.contains("halplibe") && (l.contains("requires") || l.contains("which is missing") || l.contains("Incompatible mod set"))) { wants = true; break; }
            if (!l.contains("turniplabs/halplibe") && !l.contains("turniplabs.halplibe")) continue;
            for (String k : LINKAGE) if (l.contains(k)) { wants = true; break; }
            if (wants) break;
        }
        boolean broke = blamed != null && java.util.Arrays.asList(blamed.split(",\\s*")).contains("halplibe");
        if (!wants && !broke) return null;
        try {
            List<File> have = installed();
            String now = have.isEmpty() ? null : version_of(have.get(0));
            Properties st = state();
            Set<String> bad = bad(st);

            if (broke && now != null && now.equals(st.getProperty("installed"))) bad.add(now);
            Object[] got = pick(bad);
            if (got == null) return null;
            Cand c = (Cand) got[0];
            if (c.version.equals(now)) return null;
            put(c, (byte[]) got[1], have);
            st.setProperty("installed", c.version);
            st.setProperty("bad", String.join(",", bad));
            save(st);
            LOG.info("the game died starting over HalpLibe ({}): put HalpLibe {} in instead of {}, it's used from the next start", wants ? "a mod wants a newer one" : "it broke", c.version, now);
            String what = "HalpLibe " + now + " -> " + c.version + (wants ? " (a mod needed a newer one)" : " (it broke)") + ", from the next start";
            openhouse.OhCrash.note(what);
            return what;
        } catch (Throwable t) { LOG.info("couldn't change HalpLibe: {}", t.toString()); return null; }
    }

    static boolean beta() { return "173".equals(openhouse.gate.Gate.copy()); }
    static String bta() {
        return FabricLoader.getInstance().getModContainer("minecraft").map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("");
    }
    static String str(JsonObject o, String k) { JsonElement e = o == null ? null : o.get(k); return e == null || e.isJsonNull() ? null : e.getAsString(); }
    static byte[] get(String url, int cap) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(4000);
        c.setReadTimeout(10000);
        c.setRequestProperty("User-Agent", "openhouse/" + openhouse.Version.VERSION);
        if (c.getResponseCode() != 200) throw new IOException(url + ": HTTP " + c.getResponseCode());
        try (InputStream in = c.getInputStream()) {
            byte[] b = in.readNBytes(cap + 1);
            if (b.length > cap) throw new IOException(url + ": too big");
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
