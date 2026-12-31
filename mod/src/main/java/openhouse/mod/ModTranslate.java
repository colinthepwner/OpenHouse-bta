package openhouse.mod;

import openhouse.ModShare;
import openhouse.Rtc;
import openhouse.Version;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

final class ModTranslate {
    private ModTranslate() { }

    static volatile String now = "";

    static volatile int step, steps;

    static boolean wanted(int host_proto) {
        int me = OpenHouseMod.protocol();
        if (host_proto == me || host_proto == 0) return false;
        int fm = openhouse.Bta.fam(me), fh = openhouse.Bta.fam(host_proto);

        String c = openhouse.gate.Gate.copy();

        if (fh == 8 && (c.equals("72") || c.equals("71"))) return true;
        return (fm == 7 && fh == 8 && (c.equals("7") || c.equals("731") || c.equals("730"))) || (fm != 0 && fm == fh);
    }

    static boolean relax_only(int host_proto) {
        return host_proto != OpenHouseMod.protocol() && openhouse.Bta.fam(host_proto) == openhouse.Bta.fam(OpenHouseMod.protocol());
    }

    static void relax(File pack, List<ModShare.Mod> host) throws Exception {
        for (ModShare.Mod m : host) {
            if (m.file == null || OpenHouseMod.MOD_ID.equals(m.id) || ModShare.TEXTURE_PACK.equals(m.id) || ModShare.ORIGINAL.equals(m.id)) continue;
            File f = new File(pack, m.file);
            if (!m.file.endsWith(".jar") || done(pack, m) || !f.isFile() && !kept_orig(pack, m)) continue;
            now = m.file;
            if (f.isFile()) Files.copy(f.toPath(), orig(pack, m.file).toPath(), StandardCopyOption.REPLACE_EXISTING);
            String bad = ModShare.malware(orig(pack, m.file));
            if (!bad.isEmpty()) throw new java.io.IOException(m.file + " looks like malware (" + bad + "). Nothing was started.");
            File tmp = new File(pack, m.file + ".part");
            try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(orig(pack, m.file));
                 java.util.zip.ZipOutputStream o = new java.util.zip.ZipOutputStream(new java.io.FileOutputStream(tmp))) {
                java.util.Enumeration<? extends java.util.zip.ZipEntry> es = z.entries();
                java.util.Set<String> in = new java.util.HashSet<>();
                while (es.hasMoreElements()) {
                    java.util.zip.ZipEntry e = es.nextElement();
                    if (!in.add(e.getName())) continue;
                    byte[] b = z.getInputStream(e).readAllBytes();
                    if (e.getName().equals("fabric.mod.json")) b = any_bta(new String(b, StandardCharsets.UTF_8)).getBytes(StandardCharsets.UTF_8);
                    else if (e.getName().startsWith("META-INF/jars/") && e.getName().endsWith(".jar")) b = relax_inner(b, 0);
                    o.putNextEntry(new java.util.zip.ZipEntry(e.getName()));
                    o.write(b);
                    o.closeEntry();
                }
            }

            try { PackRun.seal_out(pack, tmp, m.file, orig(pack, m.file)); } finally { del_tmp(tmp); }

            if (!PackRun.del(f)) throw new java.io.IOException("couldn't remove " + f.getName() + ", something has it open");
            Files.write(mark(pack, m.file).toPath(), stamp(m.sha256).getBytes(StandardCharsets.UTF_8));
        }
        now = "";
    }

    static boolean kept_orig(File pack, ModShare.Mod m) {
        File o = orig(pack, m.file);
        try { return o.isFile() && m.sha256 != null && m.sha256.equals(Rtc.sha256(o)); } catch (java.io.IOException e) { return false; }
    }

    static byte[] relax_inner(byte[] jar, int depth) throws java.io.IOException {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream(jar.length);
        try (java.util.zip.ZipInputStream zi = new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(jar));
             java.util.zip.ZipOutputStream o = new java.util.zip.ZipOutputStream(out)) {
            java.util.Set<String> in = new java.util.HashSet<>();
            for (java.util.zip.ZipEntry e; (e = zi.getNextEntry()) != null; ) {
                if (!in.add(e.getName())) continue;
                byte[] b = zi.readAllBytes();
                if (e.getName().equals("fabric.mod.json")) b = any_bta(new String(b, StandardCharsets.UTF_8)).getBytes(StandardCharsets.UTF_8);
                else if (e.getName().startsWith("META-INF/jars/") && e.getName().endsWith(".jar") && depth < 3) b = relax_inner(b, depth + 1);
                o.putNextEntry(new java.util.zip.ZipEntry(e.getName()));
                o.write(b);
                o.closeEntry();
            }
        }
        return out.toByteArray();
    }

    static String any_bta(String js) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\"(?:depends|recommends)\"\\s*:\\s*\\{)([^{}]*)(\\})").matcher(js);
        StringBuffer out = new StringBuffer();
        while (m.find()) {
            String inner = m.group(2).replaceAll("(\"minecraft\"\\s*:\\s*)(\"[^\"]*\"|\\[[^\\]]*\\])", "$1\"*\"");
            m.appendReplacement(out, java.util.regex.Matcher.quoteReplacement(m.group(1) + inner + m.group(3)));
        }
        m.appendTail(out);
        return out.toString();
    }

    static File mark(File pack, String file) { return new File(pack, file + ".oh7"); }
    static String stamp(String sha) { return sha + " " + Version.VERSION + " " + vt_print() + " " + install(); }

    static String install() {
        try { return PackSeal.install(OpenHouseMod.dataDir()); } catch (Exception e) { return "?"; }
    }

    private static String vt_print;
    static String vt_print() {
        String v = vt_print;
        if (v == null) {

            try {
                java.io.File me = new java.io.File(openhouse.vt.Vt.class.getProtectionDomain().getCodeSource().getLocation().toURI());
                v = me.isFile() ? Rtc.sha256(me).substring(0, 16) : null;
            } catch (Exception e) { v = null; }
            if (v == null) try (java.io.InputStream in = openhouse.vt.Vt.class.getResourceAsStream("Vt.class")) {
                v = Integer.toHexString(java.util.Arrays.hashCode(in.readAllBytes()));
            } catch (Exception e) { v = "?"; }

            v += " " + LocalServer.gameVersion() + " j" + JavaFit.HERE;
            vt_print = v;
        }
        return v;
    }

    static boolean done(File pack, ModShare.Mod m) {
        try {
            File k = mark(pack, m.file);
            return k.isFile() && PackRun.sealed(pack, m.file).isFile() && new String(Files.readAllBytes(k.toPath()), StandardCharsets.UTF_8).trim().equals(stamp(m.sha256));
        } catch (Exception e) {
            return false;
        }
    }

    static File orig(File pack, String file) { return new File(pack, file + ".oh8"); }

    static void del_tmp(File f) {
        if (PackRun.del(f)) return;
        f.deleteOnExit();
        OpenHouseMod.LOG.warn("couldn't delete {} yet, it goes when the game closes", f.getName());
    }
    static File stubs(File pack) { return new File(pack, openhouse.vt.Live.PACK_STUBS); }

    static void pack(File pack, List<ModShare.Mod> host, int host_proto) throws Exception {
        if (relax_only(host_proto)) { relax(pack, host); return; }
        pack(pack, host);
    }

    static void pack(File pack, List<ModShare.Mod> host) throws Exception { translate(pack, host, false); }

    static void back(File pack, List<ModShare.Mod> mods) throws Exception { translate(pack, mods, true); }

    private static void translate(File pack, List<ModShare.Mod> host, boolean back) throws Exception {
        File lk = new File(OpenHouseMod.dataDir(), "translating-" + pack.getName() + ".lock");
        lk.getParentFile().mkdirs();
        synchronized (pack.getCanonicalPath().intern()) {
            try (java.nio.channels.FileChannel ch = java.nio.channels.FileChannel.open(lk.toPath(), java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.WRITE);
                 java.nio.channels.FileLock l = ch.lock()) {
                translate_one(pack, host, back);
            }
        }
    }

    private static void translate_one(File pack, List<ModShare.Mod> host, boolean back) throws Exception {
        List<ModShare.Mod> mods = new ArrayList<>();
        boolean any = false;
        for (ModShare.Mod m : host) {
            if (m.file == null || OpenHouseMod.MOD_ID.equals(m.id) || ModShare.TEXTURE_PACK.equals(m.id) || ModShare.ORIGINAL.equals(m.id)) continue;
            File f = new File(pack, m.file);
            boolean d = done(pack, m);
            if (!m.file.endsWith(".jar") || !d && !f.isFile() && !kept_orig(pack, m)) continue;
            mods.add(m);
            if (!d) {

                if (f.isFile()) Files.copy(f.toPath(), orig(pack, m.file).toPath(), StandardCopyOption.REPLACE_EXISTING);

                String bad = ModShare.malware(orig(pack, m.file));
                if (!bad.isEmpty()) throw new java.io.IOException(m.file + " looks like malware (" + bad + "). Nothing was started.");
                any = true;
            } else if (!orig(pack, m.file).isFile()) throw new java.io.IOException(m.file + " was translated without its original kept");
        }
        if (!any && PackRun.sealed(pack, openhouse.vt.Live.PACK_STUBS).isFile()) { drop_plain(pack, mods); return; }

        List<String> outs = new ArrayList<>();
        String[] libs = back ? new String[] { openhouse.vt.Live.PACK_STUBS, openhouse.vt.Live.PACK_LIBS7 } : new String[] { openhouse.vt.Live.PACK_STUBS, openhouse.vt.Live.PACK_LIBS, openhouse.vt.Live.PACK_LIBS_BTA, openhouse.vt.Live.PACK_ART, openhouse.vt.Live.PACK_DF7 };
        for (ModShare.Mod m : mods) { outs.add(PackRun.sealed(pack, m.file).getName()); outs.add(mark(pack, m.file).getName()); }
        for (String x : libs) outs.add(PackRun.sealed(pack, x).getName());

        StringBuilder with = new StringBuilder();
        if (back) for (File f : back_libs(pack, mods)) with.append(' ').append(f.getName()).append(':').append(f.length());
        String ck = ModCache.key(mods, Version.VERSION + " " + vt_print() + " " + install() + (back ? " back" + with : ""));
        if (ModCache.fill_pack(pack, ck, outs)) { drop_plain(pack, mods); OpenHouseMod.LOG.info("room's mods were translated before: used those"); return; }
        step = 0; steps = mods.size() + (back ? 0 : 3); HookFeed.clear();
        openhouse.vt.Live.copy(back ? "8" : openhouse.gate.Gate.copy());
        List<File> game = back ? back_jars(pack, mods) : game_jars();
        List<File> origs = new ArrayList<>();
        for (ModShare.Mod m : mods) origs.add(orig(pack, m.file));

        boolean sealed = false;
        try {
        if (!back) for (File o : origs) if (SortPre.beta(o)) { now = "BTA 8.0.1"; openhouse.vt.BetaIn.game8(game8(new File(OpenHouseMod.dataDir(), "lib"))); break; }
        openhouse.vt.Live.begin(origs);
        try {
            for (ModShare.Mod m : mods) {
                now = m.file;
                File tmp = new File(pack, m.file + ".part");
                String shown = m.name != null && !m.name.isEmpty() ? m.name : m.file;
                openhouse.vt.Live.Result res;
                try { res = openhouse.vt.Live.mod(orig(pack, m.file), tmp, game, s -> OpenHouseMod.LOG.info(s)); }
                catch (Exception | LinkageError e) { HookFeed.mod(shown, null); throw e; }
                HookFeed.mod(shown, res.hooks);
                ModStatus.note(tmp, res.hooks);
                step++;
            }

            List<File> parts = new ArrayList<>(), of = new ArrayList<>();
            for (ModShare.Mod m : mods) {
                File p = new File(pack, m.file + ".part");
                if (p.isFile()) { parts.add(p); of.add(orig(pack, m.file)); }
            }
            openhouse.vt.Lend.pack(parts, of, game, new File(OpenHouseMod.dataDir(), "lib"), s -> OpenHouseMod.LOG.info(s));
            HookFeed.all_in();
            if (!back) { from_8(pack, game); df7(pack); }
            else {

                now = openhouse.vt.Live.PACK_LIBS7;
                try { openhouse.vt.Live.libs7(openhouse.vt.Live.libs7_plan(), new File(OpenHouseMod.dataDir(), "lib"), new File(pack, openhouse.vt.Live.PACK_LIBS7), s -> now = s); }
                catch (java.io.IOException e) { OpenHouseMod.LOG.warn("7.3's libraries couldn't be got: {}", e.toString()); }
            }
            now = openhouse.vt.Live.PACK_STUBS;
        } finally {
            openhouse.vt.Live.end(stubs(pack));
        }
        for (ModShare.Mod m : mods) {
            File tmp = new File(pack, m.file + ".part");
            PackRun.seal_out(pack, tmp, m.file, orig(pack, m.file));
            del_tmp(tmp);
            Files.write(mark(pack, m.file).toPath(), stamp(m.sha256).getBytes(StandardCharsets.UTF_8));
        }
        for (String x : libs) {
            File p = new File(pack, x);
            if (p.isFile()) { PackRun.seal_out(pack, p, x, null); del_tmp(p); }
            else Files.deleteIfExists(PackRun.sealed(pack, x).toPath());
        }
        drop_plain(pack, mods);
        sealed = true;
        } finally {
            if (!sealed) {
                for (ModShare.Mod m : mods) new File(pack, m.file + ".part").delete();
                for (String x : libs) new File(pack, x).delete();
            }
        }
        now = "";
        ModCache.keep_pack(pack, ck, outs);
    }

    static void drop_plain(File pack, List<ModShare.Mod> mods) throws java.io.IOException {
        for (ModShare.Mod m : mods) if (PackRun.sealed(pack, m.file).isFile() && orig(pack, m.file).isFile()) Files.deleteIfExists(new File(pack, m.file).toPath());
        for (String x : PackRun.LIBS) if (PackRun.sealed(pack, x).isFile()) Files.deleteIfExists(new File(pack, x).toPath());
    }

    private static void from_8(File pack, List<File> game) throws Exception {
        openhouse.vt.Live.LibPlan lp = openhouse.vt.Live.lib_plan();
        File lib = new File(OpenHouseMod.dataDir(), "lib");

        openhouse.vt.Live.Src client8 = null;
        try {
            client8 = client_src(lib);
            now = openhouse.vt.Live.PACK_ART;
            openhouse.vt.Live.art(client8, new File(pack, openhouse.vt.Live.PACK_ART), game);
        } catch (Exception e) {
            OpenHouseMod.LOG.info("BTA 8.0.1's pictures in parts failed ({}), getting the whole jar", e.toString());
            try {
                client8 = openhouse.vt.Live.zip_src(Rtc.btaClient(lib, s -> now = s));
                openhouse.vt.Live.art(client8, new File(pack, openhouse.vt.Live.PACK_ART), game);
            } catch (Exception e2) {
                client8 = null;
                OpenHouseMod.LOG.info("no BTA 8.0.1 block pictures ({}): its blocks get look-alikes", e2.toString());
            }
        }
        step++;
        if (lp.pkgs.isEmpty()) { libs(pack).delete(); libs_bta(pack).delete(); }
        else {

            now = openhouse.vt.Live.PACK_LIBS;
            try {
                openhouse.vt.Live.libs(lp, server_src(lib), lp.client ? (client8 != null ? client8 : client_src(lib)) : null, libs(pack), libs_bta(pack), game, s -> OpenHouseMod.LOG.info(s));
            } catch (Exception e) {
                OpenHouseMod.LOG.info("BTA 8.0.1's libraries in parts failed ({}), getting the whole jars", e.toString());
                openhouse.vt.Live.libs(lp, openhouse.vt.Live.zip_src(Rtc.btaServer(lib, s -> now = s)), lp.client ? openhouse.vt.Live.zip_src(Rtc.btaClient(lib, s -> now = s)) : null,
                        libs(pack), libs_bta(pack), game, s -> OpenHouseMod.LOG.info(s));
            }
            OpenHouseMod.LOG.info("room {}'s mods use {} packages of BTA 8.0.1's libraries this game hasn't got", pack.getName(), lp.pkgs.size());
        }
        step++;
    }

    private static void df7(File pack) {
        File out = new File(pack, openhouse.vt.Live.PACK_DF7);
        List<File> look = new ArrayList<>();
        File[] all = pack.listFiles();
        if (all != null) for (File f : all) {
            String n = f.getName();
            if ((n.endsWith(".jar") || n.endsWith(".oh8")) && !PackRun.is_lib(n)) look.add(f);
        }
        look.add(libs(pack)); look.add(libs_bta(pack));
        if (!openhouse.vt.Live.df7_wanted(look)) { out.delete(); return; }
        now = openhouse.vt.Live.PACK_DF7;
        try { openhouse.vt.Live.df7(new File(OpenHouseMod.dataDir(), "lib"), out, s -> now = s); }
        catch (java.io.IOException e) { out.delete(); OpenHouseMod.LOG.warn("DragonFly 1.7 couldn't be got, 7.1 DragonFly models draw as plain cubes: {}", e.toString()); }
    }

    static File game8(File lib) throws java.io.IOException {
        File f = Rtc.btaClientIfThere(lib), g = new File(lib, "bta-8.0.1-classes.jar");
        if (f != null) return f;
        if (g.isFile()) return g;
        File part = new File(lib, g.getName() + "." + ProcessHandle.current().pid() + ".part");
        try {
            openhouse.vt.Live.Src s = client_src(lib);
            List<String> want = new ArrayList<>();
            for (String n : s.names()) if (n.startsWith("net/minecraft/") && n.endsWith(".class")) want.add(n);
            java.util.Map<String, byte[]> got = s.read(want);
            if (want.isEmpty() || got.size() < want.size()) throw new java.io.IOException(got.size() + " of " + want.size() + " classes");
            try (java.util.zip.ZipOutputStream z = new java.util.zip.ZipOutputStream(new java.io.FileOutputStream(part))) {
                for (java.util.Map.Entry<String, byte[]> e : got.entrySet()) { z.putNextEntry(new java.util.zip.ZipEntry(e.getKey())); z.write(e.getValue()); z.closeEntry(); }
            }
            Files.move(part.toPath(), g.toPath(), StandardCopyOption.REPLACE_EXISTING);
            return g;
        } catch (Exception e) {
            OpenHouseMod.LOG.info("BTA 8.0.1's classes in parts failed ({}), getting the whole jar", e.toString());
            return Rtc.btaClient(lib, s -> now = s);
        } finally { part.delete(); }
    }

    static openhouse.vt.Live.Src client_src(File lib) throws java.io.IOException {
        File f = Rtc.btaClientIfThere(lib);
        if (f != null) return openhouse.vt.Live.zip_src(f);
        openhouse.vt.Parts p = openhouse.vt.Parts.open(Rtc.btaClientUrl(), "C", s -> now = s);
        return p != null ? p : openhouse.vt.Live.zip_src(Rtc.btaClient(lib, s -> now = s));
    }

    static openhouse.vt.Live.Src server_src(File lib) throws java.io.IOException {
        File f = Rtc.btaServerIfThere(lib);
        if (f != null) return openhouse.vt.Live.zip_src(f);
        openhouse.vt.Parts p = openhouse.vt.Parts.open(Rtc.btaServerUrl(), "S", s -> now = s);
        return p != null ? p : openhouse.vt.Live.zip_src(Rtc.btaServer(lib, s -> now = s));
    }

    static File libs(File pack) { return new File(pack, openhouse.vt.Live.PACK_LIBS); }
    static File libs_bta(File pack) { return new File(pack, openhouse.vt.Live.PACK_LIBS_BTA); }

    static List<File> back_jars(File pack, List<ModShare.Mod> mods) throws Exception {
        List<File> l = game_jars();
        l.addAll(back_libs(pack, mods));
        return l;
    }
    static List<File> back_libs(File pack, List<ModShare.Mod> mods) {
        List<File> l = new ArrayList<>();
        File[] in_pack = pack.listFiles((d, n) -> n.toLowerCase().endsWith(".jar"));
        if (in_pack != null) for (File f : in_pack) {
            boolean one = false;
            for (ModShare.Mod m : mods) one |= f.getName().equals(m.file);
            if (!one) l.add(f);
        }
        return openhouse.vt.Live.own_libs(l, new File(OpenHouseMod.dataDir(), "cache/libs"));
    }

    static List<File> game_jars() throws Exception {
        List<File> l = new ArrayList<>();
        l.add(DropIn.game_jar());
        try {
            l.add(Rtc.btaServer(new File(OpenHouseMod.dataDir(), "lib"), LocalServer.gameVersion(), s -> now = s));
        } catch (Exception e) {
            OpenHouseMod.LOG.info("translating without the BTA server's classes ({}): mods' server code may not work if you host", e.toString());
        }
        return l;
    }
}
