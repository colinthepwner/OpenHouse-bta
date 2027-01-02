package openhouse.mod;

import openhouse.ModShare;
import openhouse.Rtc;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class DropIn {
    private DropIn() { }

    static final String NAME = "dropin", FOLDER = "other-versions";

    static File folder() {
        String home = System.getProperty("openhouse.home", "");
        return new File(home.isEmpty() ? LocalServer.modsFolder() : new File(home), FOLDER);
    }

    static File pack() { return new File(new File(OpenHouseMod.dataDir(), "packs"), NAME); }

    static File game_jar() throws Exception {
        java.net.URL u = DropIn.class.getClassLoader().getResource("net/minecraft/client/Minecraft.class");
        if (u != null && "jar".equals(u.getProtocol())) {
            String f = u.getFile();
            int bang = f.indexOf("!/");
            if (bang > 0) return new File(new java.net.URI(f.substring(0, bang)));
        }
        return new File(Class.forName("net.minecraft.client.Minecraft", false, DropIn.class.getClassLoader()).getProtectionDomain().getCodeSource().getLocation().toURI());
    }

    static List<File> jars() {
        File[] f = folder().listFiles((d, n) -> n.toLowerCase().endsWith(".jar"));
        List<File> l = new ArrayList<>();
        if (f != null) for (File x : f) if (x.isFile() && !BetaFab.is(x) && JavaFit.sits(x) == 0 && !SortPre.other(x)) l.add(x);
        return l;
    }

    static boolean wanted() {
        SortPre.say();
        if (!OpenHouseMod.PACK.isEmpty() || Boolean.getBoolean("openhouse.nodropin")) return false;
        String c = openhouse.gate.Gate.copy();

        if (!(c.isEmpty() || c.equals("7") || c.equals("731") || c.equals("730") || c.equals("72") || c.equals("71"))) return false;
        java.util.Map<File, File> out = twice();
        List<File> j = jars();
        j.removeAll(out.keySet());

        if (alone() && cant_run().isEmpty()) return out_running(out);
        if (!j.isEmpty() || !strays().isEmpty()) return true;

        return out_running(out);
    }

    static java.util.Map<File, File> twice_was = new java.util.HashMap<>();
    static String twice_key;
    static synchronized java.util.Map<File, File> twice() {
        File ov = folder();
        List<File> all = jars();
        java.util.Collections.sort(all);
        File[] f = LocalServer.modsFolder().listFiles((d, n) -> n.toLowerCase().endsWith(".jar"));
        if (f == null) return new java.util.HashMap<>();
        java.util.Arrays.sort(f);
        File self = null;
        try { self = Rtc.self(); } catch (Exception ignored) { }
        for (File x : f) if (x.isFile() && !x.equals(self)) all.add(x);
        StringBuilder k = new StringBuilder();
        for (File x : all) k.append(x.getPath()).append('|').append(x.length()).append('|').append(x.lastModified()).append(';');
        if (k.toString().equals(twice_key)) return twice_was;
        java.util.Map<File, File> out = new java.util.HashMap<>();
        try {

            all.removeIf(x -> { String[] m = openhouse.vt.Twice.meta(x); return m != null && openhouse.gate.Gate.ours(m[0]); });
            boolean eight = openhouse.gate.Gate.copy().isEmpty();
            Set<File> old = new HashSet<>(eight ? old_in_mods() : new ArrayList<File>());
            out = openhouse.vt.Twice.losers(all, x -> ov.equals(x.getParentFile()) ? eight && fits_here(x) : !old.contains(x), x -> ov.equals(x.getParentFile()));
            for (java.util.Map.Entry<File, File> e : out.entrySet())
                OpenHouseMod.LOG.info("{} and {} are the same mod: {} runs, the other sits this one out", e.getKey().getName(), e.getValue().getName(), e.getValue().getName());
        } catch (Throwable e) {
            OpenHouseMod.LOG.info("couldn't look for mods that are there twice: {}", e.toString());
        }
        twice_key = k.toString();
        twice_was = out;
        return out;
    }

    static boolean fits_here(File x) {
        try {
            openhouse.vt.Live.copy("8");
            List<File> game = new ArrayList<>();
            game.add(game_jar());
            String gv = LocalServer.gameVersion();
            File srv = Rtc.btaServerIfThere(new File(OpenHouseMod.dataDir(), "lib"), gv);
            if (srv != null) game.add(srv);
            openhouse.Bta.V v = openhouse.Bta.byName(gv);
            return why_old(x, game, srv == null, v != null && v.is8() && v.server_sha == null) == null;
        } catch (Throwable e) {
            return true;
        }
    }

    static boolean out_running(java.util.Map<File, File> out) {
        if (out.isEmpty()) return false;
        try {
            for (ServerMods.Entry e : ServerMods.loaded()) for (File x : out.keySet()) if (x.getAbsoluteFile().equals(e.jar)) return true;
        } catch (Throwable ignored) { }
        return false;
    }

    static final java.util.Properties STRAY = new java.util.Properties();
    static boolean stray_read;

    static File stray_notes() { return new File(OpenHouseMod.dataDir(), "strays3.properties"); }

    static String stray_key(File x) {
        String gv = LocalServer.gameVersion(), pre = gv.equals(openhouse.Bta.ALL[0].name) ? "" : gv + "|";
        return pre + x.getName() + "|" + x.length() + "|" + x.lastModified();
    }
    static Boolean stray_was(File x) {
        synchronized (STRAY) {
            read_strays();
            String v = STRAY.getProperty(stray_key(x));
            return v == null ? null : v.equals("y");
        }
    }
    static void stray_put(File x, boolean old) {
        synchronized (STRAY) {
            read_strays();
            STRAY.setProperty(stray_key(x), old ? "y" : "n");
            try (java.io.OutputStream out = Files.newOutputStream(stray_notes().toPath())) { STRAY.store(out, null); } catch (Exception ignored) { }
        }
    }
    private static void read_strays() {
        if (stray_read) return;
        stray_read = true;
        try (java.io.InputStream in = Files.newInputStream(stray_notes().toPath())) { STRAY.load(in); } catch (Exception ignored) { }
    }

    static List<File> strays() {

        if (SortPre.other_here(LocalServer.modsFolder(), false)) return new ArrayList<>();
        List<File> l = old_in_mods();
        l.removeIf(BetaFab::is);
        if (!l.isEmpty()) l.removeAll(twice().keySet());
        return l;
    }

    static List<File> cant_run() {
        if (SortPre.other_here(LocalServer.modsFolder(), false)) return new ArrayList<>();
        List<File> l = old_in_mods();
        l.removeIf(BetaFab::is);
        return l;
    }

    static List<File> old_in_mods() {
        List<File> l = new ArrayList<>();
        if (!openhouse.gate.Gate.copy().isEmpty()) return l;
        File[] f = LocalServer.modsFolder().listFiles((d, n) -> n.toLowerCase().endsWith(".jar"));
        if (f == null) return l;
        synchronized (STRAY) {
            read_strays();
            boolean fresh = false;
            List<File> game = null;
            boolean no_srv = false;
            List<java.util.Set<String>> keys = null;
            File self = null;
            try { self = Rtc.self(); } catch (Exception ignored) { }

            String gv = LocalServer.gameVersion(), pre = gv.equals(openhouse.Bta.ALL[0].name) ? "" : gv + "|";
            openhouse.Bta.V gbv = openhouse.Bta.byName(gv);
            boolean newer = gbv != null && gbv.is8() && gbv.server_sha == null;
            for (File x : f) {
                if (!x.isFile() || x.equals(self)) continue;
                String key = pre + x.getName() + "|" + x.length() + "|" + x.lastModified(), was = STRAY.getProperty(key);
                if (was == null) {
                    try {
                        if (game == null) {
                            openhouse.vt.Live.copy("8");
                            game = new ArrayList<>();
                            game.add(game_jar());

                            File srv = Rtc.btaServerIfThere(new File(OpenHouseMod.dataDir(), "lib"), gv);
                            if (srv != null) game.add(srv); else no_srv = true;
                        }
                        String why = why_old(x, game, no_srv, newer);
                        if (why != null) OpenHouseMod.LOG.info("{} in the mods folder is an older BTA's mod (it uses {})", x.getName(), why);
                        was = why != null ? "y" : "n";
                    } catch (Throwable e) {
                        was = "n";
                    }
                    STRAY.setProperty(key, was);
                    fresh = true;
                }

                if (was.equals("y")) {

                    if (openhouse.gate.Gate.ours(mod_id(x))) continue;
                    if (keys == null) keys = ModShare.bridge_keys(java.util.Arrays.asList(f));
                    if (!ModShare.original_of(x, keys)) l.add(x);
                }
            }
            if (fresh) try (java.io.OutputStream out = Files.newOutputStream(stray_notes().toPath())) { STRAY.store(out, null); } catch (Exception ignored) { }
        }
        return l;
    }

    static String why_old(File x, List<File> game, boolean no_srv, boolean newer) throws Exception {
        if (rubeb(x)) return null;
        String why = openhouse.vt.Live.is_lib(x) ? null : openhouse.vt.Live.why_foreign(x, game, no_srv);
        if (why != null && no_srv && why.startsWith("net/minecraft/server/")) why = null;
        if (why != null && newer && says_8(x)) { OpenHouseMod.LOG.info("{} is an 8.0 mod using {}, which this newer BTA changed: left as it is", x.getName(), why); why = null; }
        return why;
    }

    static boolean rubeb(File jar) {
        String s = mod_json(jar);
        return s != null && java.util.regex.Pattern.compile("\"rubeb\"\\s*:").matcher(s).find();
    }

    static boolean says_8(File jar) {
        String s = mod_json(jar);
        return s != null && java.util.regex.Pattern.compile("\"(version|minecraft)\"\\s*:\\s*\"[^\"]*\\b8\\.0").matcher(s).find();
    }

    static String mod_id(File jar) {
        String s = mod_json(jar);
        if (s == null) return null;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"id\"\\s*:\\s*\"([^\"]+)\"").matcher(s);
        return m.find() ? m.group(1) : null;
    }

    static String mod_name(File jar) {
        try { return openhouse.Json.str(openhouse.Json.obj(openhouse.Json.parse(mod_json(jar))).get("name")); } catch (RuntimeException e) { return null; }
    }

    static String mod_json(File jar) {
        try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(jar)) {
            java.util.zip.ZipEntry e = z.getEntry("fabric.mod.json");
            if (e == null) return null;
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            try (java.io.InputStream in = z.getInputStream(e)) { in.transferTo(bo); }
            return bo.toString("UTF-8");
        } catch (Exception ex) { return null; }
    }

    static boolean dropped(String name) {
        File d = new File(folder(), name);
        if (d.isFile() && !twice().containsKey(d)) return true;
        for (File x : strays()) if (x.getName().equals(name)) return true;
        return false;
    }

    static File at(String name) {
        File f = new File(folder(), name);
        return f.isFile() && !twice().containsKey(f) ? f : new File(LocalServer.modsFolder(), name);
    }

    static File build() throws Exception {
        Set<String> sit = new HashSet<>();
        while (true) {
            try { return build(sit, null, true); }
            catch (Lacking l) {
                Set<String> more = hopeless(l, sit);
                if (more.isEmpty()) throw l;
                sit.addAll(more);
                List<File> on = jars();
                on.addAll(strays());
                on.removeAll(twice().keySet());
                on.removeIf(x -> sit.contains(x.getName()));
                if (on.isEmpty()) { all_out(); throw l; }
                OpenHouseMod.LOG.info("{}: left out, the rest of mods/{} runs without", more, FOLDER);
            }
        }
    }

    static File sit_file() { return new File(OpenHouseMod.dataDir(), "left-out-2.properties"); }
    static void cant_find(File jar, String name, java.util.Collection<String> ids) {
        java.util.Properties p = SortPre.load(sit_file());
        p.setProperty(jar.getName() + "|" + jar.length(), (name == null ? jar.getName() : name) + "\n" + String.join("\n", ids));
        SortPre.save(sit_file(), p);
    }
    private static Set<String> hopeless(Lacking l, Set<String> sit) {
        Set<String> out = new HashSet<>(), gone = new HashSet<>();
        java.util.Properties p = SortPre.load(sit_file());
        for (File f : jars()) if (sit.contains(f.getName())) gone.add(mod_id(f));

        File[] all = folder().listFiles((d, n) -> n.toLowerCase().endsWith(".jar"));
        if (all != null) for (File f : all) if (JavaFit.sits(f) != 0) gone.add(mod_id(f));
        for (java.util.Map.Entry<File, List<String>> e : l.need.entrySet()) {
            String n = e.getKey().getName(), was = p.getProperty(n + "|" + e.getKey().length());
            if (sit.contains(n) || !dropped(n)) continue;
            Set<String> ok = new HashSet<>(gone);
            if (was != null) { String[] w = was.split("\n"); ok.addAll(java.util.Arrays.asList(w).subList(1, w.length)); }
            if (ok.containsAll(e.getValue())) out.add(n);
        }
        return out;
    }

    private static void all_out() {
        java.util.Properties p = SortPre.load(sit_file());
        try { p.setProperty("|alone", build_key()); } catch (Exception e) { return; }
        SortPre.save(sit_file(), p);
    }
    private static boolean alone() {
        if (!sit_file().isFile()) return false;
        try { return build_key().equals(SortPre.load(sit_file()).getProperty("|alone")); } catch (Exception e) { return false; }
    }

    static String sits_out() {
        String fab = BetaFab.said();
        if (fab == null) fab = JavaFit.said();
        if (fab != null) return fab;
        if (!sit_file().isFile()) return null;
        java.util.Properties p = SortPre.load(sit_file());
        for (String k : p.stringPropertyNames()) {
            int at = k.lastIndexOf('|');
            File f = at > 0 ? at(k.substring(0, at)) : null;
            if (f == null || !f.isFile() || !k.endsWith("|" + f.length())) continue;
            String[] w = p.getProperty(k).split("\n");

            Set<String> have = new HashSet<>();
            for (File x : jars()) have.add(mod_id(x));
            for (int i = 1; i < w.length; i++) if (!have.contains(w[i])) return w[0] + " can't run without " + shown(w[i]);
        }
        return null;
    }

    static File lack_file() { return new File(OpenHouseMod.dataDir(), "early-lack.txt"); }
    static File build_less(Lacking l) throws Exception {
        Lacking first = l;
        Set<String> sit = new HashSet<>();
        for (int i = 0; i < 6; i++) {
            int was = sit.size();
            for (File f : l.need.keySet()) if (dropped(f.getName())) sit.add(f.getName());
            if (sit.size() == was) throw first;
            try {
                File pack = build(sit, null, false);
                put_lack(first.getMessage(), first);
                OpenHouseMod.LOG.info("{} sit this start out, short a mod they need: the rest of mods/{} runs", sit, FOLDER);
                return pack;
            } catch (Lacking more) { l = more; }
        }
        throw first;
    }

    static File build_own(String say, Lacking l) throws Exception {
        Set<String> sit = new HashSet<>(), off = new HashSet<>();
        for (File f : jars()) sit.add(f.getName());
        for (File f : cant_run()) sit.add(f.getName());
        while (true) {
            try {
                File pack = build(sit, off, false);
                put_lack(say, l);
                OpenHouseMod.LOG.info("none of the older mods this start{}: {}", off.isEmpty() ? "" : ", nor " + off + " built on them", say);
                return pack;
            } catch (Lacking more) {

                boolean any = false;
                for (File f : more.need.keySet()) any |= off.add(f.getName());
                if (!any) throw more;
            }
        }
    }
    static File died_log() { return new File(OpenHouseMod.dataDir(), "restart-died.log"); }
    private static void put_lack(String say, Lacking l) throws java.io.IOException {
        StringBuilder b = new StringBuilder(String.valueOf(say).replace('\n', ' '));
        if (l != null) for (java.util.Map.Entry<File, List<String>> e : l.need.entrySet()) b.append('\n').append(e.getKey().getAbsolutePath()).append('\t').append(String.join("\t", e.getValue()));
        Files.write(lack_file().toPath(), b.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    static Lacking early_lack() {
        File f = lack_file();
        if (!f.isFile() || !NAME.equals(OpenHouseMod.PACK)) return null;
        try {
            boolean old = System.currentTimeMillis() - f.lastModified() > 600_000L;
            String[] ls = new String(Files.readAllBytes(f.toPath()), java.nio.charset.StandardCharsets.UTF_8).split("\n");
            f.delete();
            if (old) return null;
            Lacking l = new Lacking(ls[0]);
            for (int i = 1; i < ls.length; i++) {
                String[] p = ls[i].split("\t");
                if (p.length > 1) l.need.put(new File(p[0]), new ArrayList<>(java.util.Arrays.asList(p).subList(1, p.length)));
            }
            return ls[0].isEmpty() ? null : l;
        } catch (Exception e) { return null; }
    }

    private static File build(Set<String> sit, Set<String> off, boolean whole) throws Exception {
        File pack = pack();
        pack.mkdirs();

        String key = null;
        File stamp = new File(pack, ".built");
        try {
            key = whole ? build_key() : null;
            if (whole && stamp.isFile()) {
                String[] was = new String(Files.readAllBytes(stamp.toPath()), java.nio.charset.StandardCharsets.UTF_8).split("\n", -1);
                if (was.length >= 2 && was[0].equals(key) && was[1].equals(listing(pack))) {
                    OpenHouseMod.LOG.info("mods/{} is the same as last time: using the pack from then", FOLDER);
                    return pack;
                }
            }
        } catch (Exception e) { key = null; }
        stamp.delete();

        for (openhouse.ModScan.Hit h : openhouse.ModScan.scan(folder())) {
            if (h.file.equals("this computer") || off != null) continue;
            throw new java.io.IOException(h.file + " looks like malware (" + h.why + "). Nothing was started.");
        }
        List<ModShare.Mod> drop = ModShare.scan(folder());

        java.util.Map<File, File> out = twice();
        drop.removeIf(m -> out.containsKey(new File(folder(), m.file)) || sit.contains(m.file) || BetaFab.is(new File(folder(), m.file)) || JavaFit.sits(new File(folder(), m.file)) != 0);
        Set<String> ids = new HashSet<>(), keep = new HashSet<>();

        Set<String> stray = new HashSet<>();
        for (File x : strays()) if (!sit.contains(x.getName())) stray.add(x.getName());
        for (ModShare.Mod m : drop) stray.remove(m.file);
        if (!stray.isEmpty()) for (ModShare.Mod m : ModShare.scan(LocalServer.modsFolder())) if (stray.contains(m.file)) drop.add(m);
        if (off != null) drop.clear();

        for (ModShare.Mod m : drop) {
            if (m.id != null) ids.add(m.id);
            keep.add(m.file);
            if (!ModTranslate.done(pack, m)) Files.copy(at(m.file).toPath(), new File(pack, m.file).toPath(), StandardCopyOption.REPLACE_EXISTING);
        }

        Set<String> cant = new HashSet<>();
        for (File x : cant_run()) cant.add(x.getName());
        for (ModShare.Mod m : ModShare.scan(LocalServer.modsFolder())) {
            if (openhouse.gate.Gate.ours(m.id) || m.id != null && ids.contains(m.id) || keep.contains(m.file) || cant.contains(m.file)) continue;
            File by = out.get(new File(LocalServer.modsFolder(), m.file));
            if (off == null) { if (by != null || sit.contains(m.file)) continue; }

            else if (off.contains(m.file) || by != null && !by.getParentFile().equals(folder())) continue;
            File from = new File(LocalServer.modsFolder(), m.file), to = new File(pack, m.file);
            keep.add(m.file);

            for (File old : new File[] { PackRun.sealed(pack, m.file), ModTranslate.mark(pack, m.file), ModTranslate.orig(pack, m.file) }) if (old.isFile()) PackRun.del(old);
            if (!to.isFile() || to.length() != from.length() || to.lastModified() < from.lastModified()) Files.copy(from.toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
        File self = Rtc.self();
        if (!self.isFile()) throw new java.io.IOException("this game isn't running the mod from a jar (development run)");
        String mine = "openhouse-" + openhouse.Version.VERSION + ".jar";
        keep.add(mine);
        for (String x : new String[] { openhouse.vt.Live.PACK_STUBS, openhouse.vt.Live.PACK_LIBS, openhouse.vt.Live.PACK_LIBS_BTA, openhouse.vt.Live.PACK_ART, openhouse.vt.Live.PACK_LIBS7, openhouse.vt.Live.PACK_DF7 }) keep.add(x);

        File[] all = pack.listFiles();
        if (all != null) for (File f : all) {
            String n = f.getName(), base = n.endsWith(".oh7") || n.endsWith(".oh8") ? n.substring(0, n.length() - 4) : n;
            if (f.isFile() && (n.endsWith(".jar") || n.endsWith(".oh7") || n.endsWith(".oh8")) && !keep.contains(base)) f.delete();
        }
        ModCache.keep(pack, drop);
        if (!openhouse.gate.Gate.copy().isEmpty()) ModTranslate.pack(pack, drop);
        else {

            openhouse.vt.Live.copy("8");
            List<File> game = ModTranslate.back_jars(pack, drop);
            List<ModShare.Mod> fits = new ArrayList<>(), old = new ArrayList<>();
            for (ModShare.Mod m : drop) {

                String why = SortPre.beta(at(m.file)) ? "Beta 1.7.3's ModLoader" : openhouse.vt.Live.why_foreign(at(m.file), game);
                if (why != null) OpenHouseMod.LOG.info("{} is an older BTA's mod (it uses {}): translating it", m.file, why);
                (why != null ? old : fits).add(m);
            }
            built_on(fits, old);
            if (!fits.isEmpty()) ModTranslate.relax(pack, fits);
            if (!old.isEmpty()) ModTranslate.back(pack, old);
        }
        Files.copy(self.toPath(), new File(pack, mine).toPath(), StandardCopyOption.REPLACE_EXISTING);

        Lacking lack = PackRun.with_open(pack, DropIn::lacking);
        if (lack != null) throw lack;
        if (key != null) try { Files.write(stamp.toPath(), (key + "\n" + listing(pack)).getBytes(java.nio.charset.StandardCharsets.UTF_8)); } catch (Exception ignored) { }
        return pack;
    }

    static String build_key() throws Exception {
        StringBuilder b = new StringBuilder(openhouse.Version.VERSION).append("|j").append(JavaFit.HERE).append('|').append(openhouse.gate.Gate.copy());
        File self = Rtc.self();
        b.append('|').append(self.length()).append(':').append(self.lastModified());
        for (File d : new File[] { folder(), LocalServer.modsFolder() }) {
            File[] fs = d.listFiles(File::isFile);
            if (fs == null) continue;
            java.util.Arrays.sort(fs);
            b.append('|').append(d.getName());
            for (File f : fs) b.append('/').append(f.getName()).append(':').append(f.length()).append(':').append(f.lastModified());
        }
        java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
        StringBuilder h = new StringBuilder();
        for (byte x : md.digest(b.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8))) h.append(String.format("%02x", x));
        return h.toString();
    }

    static String listing(File pack) {
        File[] fs = pack.listFiles(f -> f.isFile() && (f.getName().endsWith(".jar") || f.getName().endsWith(".oh7") || f.getName().endsWith(".oh8")));
        if (fs == null) return "";
        java.util.Arrays.sort(fs);
        StringBuilder b = new StringBuilder();
        for (File f : fs) b.append(f.getName()).append(':').append(f.length()).append(':').append(f.lastModified()).append('/');
        return b.toString();
    }

    static void built_on(List<ModShare.Mod> fits, List<ModShare.Mod> old) { built_on(null, fits, old); }
    static void built_on(File dir, List<ModShare.Mod> fits, List<ModShare.Mod> old) {
        if (fits.isEmpty() || old.isEmpty()) return;
        Set<String> theirs = new HashSet<>();
        List<ModShare.Mod> seen = new ArrayList<>();
        for (boolean more = true; more; ) {
            more = false;
            for (ModShare.Mod m : old) if (!seen.contains(m)) {
                seen.add(m);
                try { names(Files.readAllBytes((dir == null ? at(m.file) : new File(dir, m.file)).toPath()), theirs, 0); } catch (Exception ignored) { }
            }
            for (java.util.Iterator<ModShare.Mod> it = fits.iterator(); it.hasNext(); ) {
                ModShare.Mod m = it.next();
                String on = names_one(dir == null ? at(m.file) : new File(dir, m.file), theirs);
                if (on == null) continue;
                OpenHouseMod.LOG.info("{} is built on an older BTA's mod (it uses {}): translating it", m.file, on);
                it.remove(); old.add(m); more = true;
            }
        }
    }

    static String names_one(File jar, Set<String> of) {
        String[] hit = { null };
        org.objectweb.asm.commons.Remapper look = new org.objectweb.asm.commons.Remapper() {
            @Override public String map(String n) { if (hit[0] == null && of.contains(n)) hit[0] = n; return n; }
        };
        try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(jar)) {
            for (java.util.Enumeration<? extends java.util.zip.ZipEntry> en = z.entries(); en.hasMoreElements() && hit[0] == null; ) {
                java.util.zip.ZipEntry e = en.nextElement();
                if (!e.getName().endsWith(".class") || e.getName().startsWith("META-INF/")) continue;
                String own = e.getName().substring(0, e.getName().length() - 6);
                if (of.contains(own)) continue;
                try (java.io.InputStream in = z.getInputStream(e)) {
                    new org.objectweb.asm.ClassReader(in.readAllBytes()).accept(new org.objectweb.asm.commons.ClassRemapper(new org.objectweb.asm.tree.ClassNode(), look), org.objectweb.asm.ClassReader.SKIP_DEBUG | org.objectweb.asm.ClassReader.SKIP_FRAMES);
                }
            }
        } catch (Exception ignored) { }
        return hit[0];
    }

    static void sort_pack(File pack, List<ModShare.Mod> host) throws Exception {
        List<ModShare.Mod> mods = new ArrayList<>();
        for (ModShare.Mod m : host) {
            if (m.file == null || !m.file.endsWith(".jar") || openhouse.gate.Gate.ours(m.id) || ModShare.TEXTURE_PACK.equals(m.id) || ModShare.ORIGINAL.equals(m.id)) continue;
            if (new File(pack, m.file).isFile() && !ModTranslate.done(pack, m)) mods.add(m);
        }
        if (mods.isEmpty()) return;

        String copy = openhouse.gate.Gate.copy();
        if (!copy.isEmpty()) {
            SortPre.G g = SortPre.game(copy, OpenHouseMod.dataDir(), LocalServer.gameVersion());
            if (g == null) return;
            List<ModShare.Mod> old = new ArrayList<>();
            for (ModShare.Mod m : mods) {
                String v = SortPre.verdict(new File(pack, m.file), copy, g);
                if (v == null || v.isEmpty()) continue;
                OpenHouseMod.LOG.info("the room's {} is a mod for BTA {}: translating it", m.file, v);
                old.add(m);
            }
            mods.removeAll(old);
            new_java(pack, mods);
            if (!old.isEmpty()) ModTranslate.pack(pack, old);
            return;
        }
        openhouse.vt.Live.copy("8");
        List<File> game = ModTranslate.back_jars(pack, mods);
        List<ModShare.Mod> fits = new ArrayList<>(), old = new ArrayList<>();
        for (ModShare.Mod m : mods) {
            File f = new File(pack, m.file);

            if (openhouse.vt.Live.is_lib(f) && !openhouse.vt.Live.is_kept_lib(f)) continue;
            String why = SortPre.beta(f) ? "Beta 1.7.3's ModLoader" : openhouse.vt.Live.why_foreign(f, game);
            if (why != null) OpenHouseMod.LOG.info("the room's {} is an older BTA's mod (it uses {}): translating it", m.file, why);
            (why != null ? old : fits).add(m);
        }
        built_on(pack, fits, old);
        new_java(pack, fits);
        if (!old.isEmpty()) ModTranslate.back(pack, old);
    }

    private static void new_java(File pack, List<ModShare.Mod> l) throws Exception {
        List<ModShare.Mod> up = new ArrayList<>(l);
        up.removeIf(m -> !JavaFit.asks(new File(pack, m.file)) || JavaFit.needs(new File(pack, m.file)) != 0);
        if (!up.isEmpty()) ModTranslate.relax(pack, up);

        for (ModShare.Mod m : l) if (!up.contains(m)) for (File old : new File[] { PackRun.sealed(pack, m.file), ModTranslate.mark(pack, m.file), ModTranslate.orig(pack, m.file) }) if (old.isFile()) PackRun.del(old);
    }

    static final Set<String> BUILT_IN = new HashSet<>(java.util.Arrays.asList("minecraft", "fabricloader", "fabric-loader", "fabric", "java"));

    static final class Lacking extends java.io.IOException {
        final java.util.Map<File, List<String>> need = new java.util.LinkedHashMap<>();
        Lacking(String say) { super(say); }
    }
    static Lacking lacking(File pack) {
        File[] jars = pack.listFiles((d, n) -> n.toLowerCase().endsWith(".jar"));
        if (jars == null) return null;
        Set<String> have = new HashSet<>(BUILT_IN);
        java.util.Map<String, java.util.Map<String, Object>> metas = new java.util.LinkedHashMap<>();
        for (File f : jars) {
            try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(f)) {
                java.util.Map<String, Object> m = meta(z, z.getEntry("fabric.mod.json"));
                if (m == null) continue;
                metas.put(f.getName(), m);
                ids(m, have);

                Object nested = m.get("jars");
                if (nested instanceof List) for (Object n : (List<?>) nested) {
                    java.util.Map<String, Object> nm = openhouse.Json.obj(n);
                    String file = nm == null ? null : openhouse.Json.str(nm.get("file"));
                    java.util.zip.ZipEntry ne = file == null ? null : z.getEntry(file);
                    if (ne == null) continue;
                    try (java.util.zip.ZipInputStream zi = new java.util.zip.ZipInputStream(z.getInputStream(ne))) {
                        for (java.util.zip.ZipEntry e; (e = zi.getNextEntry()) != null; ) if (e.getName().equals("fabric.mod.json")) {
                            java.util.Map<String, Object> in = openhouse.Json.obj(openhouse.Json.parse(new String(zi.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8)));
                            if (in != null) ids(in, have);
                        }
                    } catch (Exception ignored) { }
                }
            } catch (Exception ignored) { }
        }
        Lacking out = null;
        Set<String> classes = pack_classes(jars), libs = pack_libs(jars, classes);
        for (java.util.Map.Entry<String, java.util.Map<String, Object>> e : metas.entrySet()) {
            java.util.Map<String, Object> dep = openhouse.Json.obj(e.getValue().get("depends"));
            List<String> gone = new ArrayList<>();
            if (dep != null) for (String id : dep.keySet()) if (!have.contains(id)) gone.add(id);

            if (dropped(e.getKey())) for (String g : class_needs(new File(pack, e.getKey()), e.getValue(), classes, libs)) if (!gone.contains(g)) gone.add(g);

            if (dropped(e.getKey())) for (String g : stale_libs(e.getKey(), e.getValue(), metas, pack)) if (!gone.contains(g)) gone.add(g);

            if (dropped(e.getKey())) for (String g : died_needs(e.getKey(), classes, libs)) if (!gone.contains(g)) gone.add(g);

            for (String[] o : openhouse.vt.Live.OLD_ID) if (gone.contains(o[2])) gone.remove(o[1]);
            if (gone.isEmpty()) continue;
            String name = openhouse.Json.str(e.getValue().get("name"));
            List<String> say = new ArrayList<>();
            for (String g : gone) say.add(said(g));
            if (out == null) out = new Lacking((name == null ? e.getKey() : name) + " also needs " + String.join(", ", say) + ". Add " + (gone.size() == 1 ? "it" : "them") + " to mods/" + FOLDER + " too.");
            File mine = at(e.getKey());
            out.need.put(mine.isFile() ? mine : new File(LocalServer.modsFolder(), e.getKey()), gone);
        }
        return out;
    }

    static final Set<String> ALWAYS = new HashSet<>(java.util.Arrays.asList("main", "client", "server", "preLaunch",
            "beforeGameStart", "afterGameStart", "beforeClientStart", "afterClientStart", "recipesReady"));

    static Set<String> pack_classes(File[] jars) {
        Set<String> s = new HashSet<>();

        for (File f : jars) try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(f)) {
            for (java.util.Enumeration<? extends java.util.zip.ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
                java.util.zip.ZipEntry e = en.nextElement();
                String n = e.getName();
                if (n.endsWith(".class")) s.add(n.substring(0, n.length() - 6));
                else if (n.endsWith(".jar")) try (java.io.InputStream in = z.getInputStream(e)) { names(in.readAllBytes(), s, 1); }
            }
        } catch (Exception ignored) { }
        return s;
    }
    static void names(byte[] jar, Set<String> into, int depth) {
        try (java.util.zip.ZipInputStream z = new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(jar))) {
            for (java.util.zip.ZipEntry e; (e = z.getNextEntry()) != null; ) {
                String n = e.getName();
                if (n.endsWith(".class")) into.add(n.substring(0, n.length() - 6));
                else if (depth < 2 && n.endsWith(".jar")) names(z.readAllBytes(), into, depth + 1);
            }
        } catch (Exception ignored) { }
    }

    static Set<String> pack_libs(File[] jars, Set<String> classes) {
        Set<String> s = new HashSet<>();
        boolean any = false;
        for (String c : classes) any |= lib_id(c) != null;
        if (!any) return s;
        for (File f : jars) try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(f)) {
            Set<String> ids = new HashSet<>(), of = new HashSet<>();
            for (java.util.Enumeration<? extends java.util.zip.ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
                java.util.zip.ZipEntry e = en.nextElement();
                if (e.getName().endsWith(".jar")) try (java.io.InputStream in = z.getInputStream(e)) { jar_libs(in.readAllBytes(), s, 1); }
                else if (lib_part(e.getName(), of)) try (java.io.InputStream in = z.getInputStream(e)) { said_ids(in.readAllBytes(), ids); }
            }

            if (f.getName().equals(openhouse.vt.Live.PACK_LIBS_BTA)) s.addAll(of);
            is_lib(of, ids, s);
        } catch (Exception ignored) { }
        return s;
    }
    private static void jar_libs(byte[] jar, Set<String> into, int depth) {
        Set<String> ids = new HashSet<>(), of = new HashSet<>();
        try (java.util.zip.ZipInputStream z = new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(jar))) {
            for (java.util.zip.ZipEntry e; (e = z.getNextEntry()) != null; ) {
                if (depth < 2 && e.getName().endsWith(".jar")) jar_libs(z.readAllBytes(), into, depth + 1);
                else if (lib_part(e.getName(), of)) said_ids(z.readAllBytes(), ids);
            }
        } catch (Exception ignored) { }
        is_lib(of, ids, into);
    }

    private static boolean lib_part(String n, Set<String> of) {
        String id = n.endsWith(".class") ? lib_id(n) : null;
        if (id != null) of.add(id);
        return n.equals("fabric.mod.json");
    }
    private static void said_ids(byte[] json, Set<String> into) {
        java.util.Map<String, Object> m = null;
        try { m = openhouse.Json.obj(openhouse.Json.parse(new String(json, java.nio.charset.StandardCharsets.UTF_8))); } catch (RuntimeException bad) { }
        if (m != null) ids(m, into);
    }
    private static void is_lib(Set<String> of, Set<String> ids, Set<String> into) {
        for (String id : of) if (ids.contains(id) || ids.contains(own_id(id))) into.add(id);
    }

    private static String own_id(String lib) {
        for (String[] o : openhouse.vt.Live.OLD_ID) if (o[2].equals(lib)) return o[1];
        return lib;
    }

    static List<String> class_needs(File jar, java.util.Map<String, Object> meta, Set<String> classes, Set<String> have) {
        List<String> out = new ArrayList<>();
        if (!jar.isFile()) return out;
        Set<String> roots = new java.util.LinkedHashSet<>(), guesses = new HashSet<>();
        java.util.Map<String, Set<String>> lost = new java.util.LinkedHashMap<>();
        try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(jar)) {
            roots.addAll(start_classes(z, meta));
            ClassLoader cl = DropIn.class.getClassLoader();
            Set<String> optional = optional_ids(z, meta);
            for (String r : roots) {
                java.util.zip.ZipEntry ce = z.getEntry(r + ".class");
                if (ce == null) continue;
                byte[] b;
                try (java.io.InputStream in = z.getInputStream(ce)) { b = in.readAllBytes(); }
                Set<String> refs = new HashSet<>();
                if (!uses(b, refs, classes, cl)) continue;
                for (String ref : refs) {
                    if (classes.contains(ref) || ref.startsWith("net/minecraft/") || ref.startsWith("com/mojang/") || ref.startsWith("openhouse/") || ref.startsWith("rube7/") || lib_id(ref) != null) continue;

                    boolean libs = false;
                    for (String lp : LIB_PREFIX) libs |= ref.startsWith(lp);
                    if (libs) continue;
                    boolean lib = false;
                    for (String[] l : openhouse.vt.Live.LIBS7) lib |= ref.startsWith(l[0]);
                    if (lib || cl.getResource(ref + ".class") != null) continue;
                    lost.computeIfAbsent(root(ref), k -> new java.util.TreeSet<>()).add(ref);
                }
            }

            Set<String> asked = asked_ids(z);
            for (String id : lib_needs(z, roots, classes, have)) if (!asked.contains(id.startsWith("dragonfly") ? "dragonfly" : id)) out.add(id);

            for (Set<String> l : lost.values()) {
                String g = guess(shared(l));

                if (optional.contains(g.toLowerCase(java.util.Locale.ROOT))) continue;
                if (guesses.add(g)) out.add(g + "@" + String.join(",", l));
            }
        } catch (Exception ignored) { }
        return out;
    }

    static List<String> stale_libs(String name, java.util.Map<String, Object> meta, java.util.Map<String, java.util.Map<String, Object>> metas, File pack) {
        List<String> out = new ArrayList<>();
        if (openhouse.gate.Gate.copy().isEmpty()) return out;
        File mine = at(name);
        if (!mine.isFile() || BetaFab.is(mine)) return out;
        ClassLoader cl = DropIn.class.getClassLoader();
        List<java.util.zip.ZipFile> open = new ArrayList<>();
        List<String> open_n = new ArrayList<>();
        try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(mine)) {

            java.util.Map<String, Set<String>> asked = new java.util.LinkedHashMap<>();
            Set<String> seen = new HashSet<>(start_classes(z, meta));
            java.util.ArrayDeque<String> q = new java.util.ArrayDeque<>(seen);
            while (!q.isEmpty()) {
                java.util.zip.ZipEntry ce = z.getEntry(q.poll() + ".class");
                if (ce == null) continue;
                org.objectweb.asm.tree.ClassNode c = new org.objectweb.asm.tree.ClassNode();
                try (java.io.InputStream in = z.getInputStream(ce)) { new org.objectweb.asm.ClassReader(in.readAllBytes()).accept(c, org.objectweb.asm.ClassReader.SKIP_DEBUG | org.objectweb.asm.ClassReader.SKIP_FRAMES); }
                catch (RuntimeException e) { continue; }
                for (org.objectweb.asm.tree.MethodNode m : c.methods) for (org.objectweb.asm.tree.AbstractInsnNode x : m.instructions) {
                    String o, k;
                    if (x instanceof org.objectweb.asm.tree.MethodInsnNode) { o = ((org.objectweb.asm.tree.MethodInsnNode) x).owner; k = ((org.objectweb.asm.tree.MethodInsnNode) x).name + ((org.objectweb.asm.tree.MethodInsnNode) x).desc; }
                    else if (x instanceof org.objectweb.asm.tree.FieldInsnNode) { o = ((org.objectweb.asm.tree.FieldInsnNode) x).owner; k = ((org.objectweb.asm.tree.FieldInsnNode) x).name + ":" + ((org.objectweb.asm.tree.FieldInsnNode) x).desc; }
                    else continue;
                    if (o.startsWith("[")) continue;
                    if (z.getEntry(o + ".class") != null) { if (seen.add(o)) q.add(o); }
                    else if (!not_a_mods(o)) asked.computeIfAbsent(o, kk -> new java.util.TreeSet<>()).add(k);
                }
            }
            if (asked.isEmpty()) return out;
            for (String n : metas.keySet()) {
                if (n.equals(name)) continue;
                File f = at(n);
                if (!f.isFile()) f = new File(pack, n);
                try { open.add(new java.util.zip.ZipFile(f)); open_n.add(n); } catch (Exception ignored) { }
            }
            java.util.Map<String, org.objectweb.asm.tree.ClassNode> nodes = new java.util.HashMap<>();
            java.util.Map<String, List<String>> lost = new java.util.LinkedHashMap<>();
            for (java.util.Map.Entry<String, Set<String>> e : asked.entrySet()) {
                String home = null;
                for (int i = 0; i < open.size() && home == null; i++) if (open.get(i).getEntry(e.getKey() + ".class") != null) home = open_n.get(i);
                String id = home == null ? null : openhouse.Json.str(metas.get(home).get("id"));
                if (id == null) continue;
                for (String k : e.getValue()) if (Boolean.FALSE.equals(has_member(e.getKey(), k, open, nodes, 0))) lost.computeIfAbsent(id, kk -> new ArrayList<>()).add(e.getKey() + "#" + k);
            }
            if (lost.isEmpty()) return out;
            Set<String> optional = optional_ids(z, meta);

            if (openhouse.vt.Up.source(Files.readAllBytes(mine.toPath()), n -> cl.getResource(n + ".class") != null) != null) return out;
            for (java.util.Map.Entry<String, List<String>> e : lost.entrySet()) {
                if (optional.contains(e.getKey().toLowerCase(java.util.Locale.ROOT))) continue;
                List<String> l = e.getValue();
                out.add(e.getKey() + "@" + String.join(",", l.subList(0, Math.min(3, l.size()))));
            }
        } catch (Exception | LinkageError ignored) { }
        finally { for (java.util.zip.ZipFile o : open) try { o.close(); } catch (Exception ignored) { } }
        return out;
    }

    static boolean not_a_mods(String c) {
        if (c.startsWith("net/minecraft/") || c.startsWith("com/mojang/") || c.startsWith("openhouse/") || c.startsWith("rube7/")) return true;
        for (String lp : LIB_PREFIX) if (c.startsWith(lp)) return true;
        for (String[] l : openhouse.vt.Live.LIBS7) if (c.startsWith(l[0])) return true;
        return false;
    }

    static Boolean has_member(String owner, String k, List<java.util.zip.ZipFile> jars, java.util.Map<String, org.objectweb.asm.tree.ClassNode> nodes, int depth) {
        org.objectweb.asm.tree.ClassNode c = nodes.get(owner);
        if (c == null && !nodes.containsKey(owner)) {
            for (java.util.zip.ZipFile z : jars) {
                java.util.zip.ZipEntry e = z.getEntry(owner + ".class");
                if (e == null) continue;
                try (java.io.InputStream in = z.getInputStream(e)) { c = new org.objectweb.asm.tree.ClassNode(); new org.objectweb.asm.ClassReader(in.readAllBytes()).accept(c, org.objectweb.asm.ClassReader.SKIP_CODE | org.objectweb.asm.ClassReader.SKIP_DEBUG); }
                catch (Exception bad) { c = null; }
                break;
            }

            if (c == null && !owner.startsWith("net/minecraft/") && !owner.startsWith("com/mojang/")) try (java.io.InputStream in = DropIn.class.getClassLoader().getResourceAsStream(owner + ".class")) {
                if (in != null) { c = new org.objectweb.asm.tree.ClassNode(); new org.objectweb.asm.ClassReader(in.readAllBytes()).accept(c, org.objectweb.asm.ClassReader.SKIP_CODE | org.objectweb.asm.ClassReader.SKIP_DEBUG); }
            } catch (Exception bad) { c = null; }
            nodes.put(owner, c);
        }
        if (c == null || depth > 12) return null;
        boolean field = k.indexOf('(') < 0, loose = k.contains("Lnet/minecraft/") || k.contains("Lcom/mojang/");
        String nm = field ? k.substring(0, k.indexOf(':')) : k.substring(0, k.indexOf('('));
        if (field) { for (org.objectweb.asm.tree.FieldNode f : c.fields) if (loose ? f.name.equals(nm) : (f.name + ":" + f.desc).equals(k)) return true; }
        else for (org.objectweb.asm.tree.MethodNode m : c.methods) if (loose ? m.name.equals(nm) : (m.name + m.desc).equals(k)) return true;
        List<String> up = new ArrayList<>(c.interfaces);
        if (c.superName != null) up.add(c.superName);
        boolean all = true;
        for (String u : up) {
            if (u.equals("java/lang/Object")) continue;
            Boolean r = has_member(u, k, jars, nodes, depth + 1);
            if (Boolean.TRUE.equals(r)) return true;
            if (r == null) all = false;
        }
        return all ? Boolean.FALSE : null;
    }

    static boolean jar_has(byte[] jar, String[] asks) {
        java.util.Map<String, org.objectweb.asm.tree.ClassNode> nodes = new java.util.HashMap<>();
        try (java.util.zip.ZipInputStream z = new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(jar))) {
            for (java.util.zip.ZipEntry e; (e = z.getNextEntry()) != null; ) {
                String n = e.getName();
                if (!n.endsWith(".class") || n.startsWith("META-INF/")) continue;
                org.objectweb.asm.tree.ClassNode c = new org.objectweb.asm.tree.ClassNode();
                try { new org.objectweb.asm.ClassReader(z.readAllBytes()).accept(c, org.objectweb.asm.ClassReader.SKIP_CODE | org.objectweb.asm.ClassReader.SKIP_DEBUG); } catch (RuntimeException bad) { continue; }
                nodes.put(c.name, c);
            }
        } catch (Exception e) { return false; }
        for (String a : asks) {
            int h = a.indexOf('#');
            if (h < 0 || !nodes.containsKey(a.substring(0, h)) || Boolean.FALSE.equals(has_member(a.substring(0, h), a.substring(h + 1), new ArrayList<>(), nodes, 0))) return false;
        }
        return true;
    }

    static Set<String> start_classes(java.util.zip.ZipFile z, java.util.Map<String, Object> meta) throws java.io.IOException {
        Set<String> roots = new java.util.LinkedHashSet<>();
        java.util.Map<String, Object> ep = openhouse.Json.obj(meta.get("entrypoints"));
        if (ep != null) for (java.util.Map.Entry<String, Object> st : ep.entrySet()) {
            if (!ALWAYS.contains(st.getKey()) || !(st.getValue() instanceof List)) continue;
            for (Object o : (List<?>) st.getValue()) {
                java.util.Map<String, Object> om = openhouse.Json.obj(o);
                String v = o instanceof String ? (String) o : om == null ? null : openhouse.Json.str(om.get("value"));
                if (v != null) roots.add(v.split("::")[0].replace('.', '/'));
            }
        }
        Object mx = meta.get("mixins");
        if (mx instanceof List) for (Object o : (List<?>) mx) {
            java.util.Map<String, Object> om = openhouse.Json.obj(o);
            String cfg = o instanceof String ? (String) o : om == null ? null : openhouse.Json.str(om.get("config"));
            java.util.zip.ZipEntry ce = cfg == null ? null : z.getEntry(cfg);
            if (ce == null) continue;
            java.util.Map<String, Object> c = meta(z, ce);

            if (c == null || c.get("plugin") != null) continue;
            String pkg = openhouse.Json.str(c.get("package"));
            if (pkg == null) continue;
            for (String side : new String[] { "mixins", "client", "server" }) if (c.get(side) instanceof List)
                for (Object m : (List<?>) c.get(side)) if (m instanceof String) roots.add((pkg + "." + m).replace('.', '/'));
        }
        return roots;
    }

    static Set<String> optional_ids(java.util.zip.ZipFile z, java.util.Map<String, Object> meta) {
        Set<String> optional = new HashSet<>();
        for (String k : new String[] { "suggests", "recommends" }) { java.util.Map<String, Object> o = openhouse.Json.obj(meta.get(k)); if (o != null) for (String id : o.keySet()) optional.add(id.toLowerCase(java.util.Locale.ROOT)); }
        optional.addAll(asked_ids(z));
        return optional;
    }

    static Set<String> asked_ids(java.util.zip.ZipFile z) {
        Set<String> asked = new HashSet<>();
        for (java.util.Enumeration<? extends java.util.zip.ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
            java.util.zip.ZipEntry ze = en.nextElement();
            if (!ze.getName().endsWith(".class")) continue;
            try (java.io.InputStream in = z.getInputStream(ze)) { checked_ids(in.readAllBytes(), asked); } catch (Exception ignored) { }
        }
        return asked;
    }

    static String lib_id(String cls) {
        String[] o = openhouse.vt.Live.old_of(cls);
        if (o != null) return o[2];
        for (String[] w : openhouse.vt.Vt.OWN_COPY) if (cls.startsWith(w[0] + "dragonfly/") || cls.startsWith(w[1] + "dragonfly/")) return w[2];
        return null;
    }

    static Set<String> lib_needs(java.util.zip.ZipFile z, Set<String> roots, Set<String> classes, Set<String> libs) {
        Set<String> out = new java.util.TreeSet<>(), seen = new HashSet<>(roots);
        java.util.ArrayDeque<String> q = new java.util.ArrayDeque<>(roots);
        while (!q.isEmpty()) {
            java.util.zip.ZipEntry ce = z.getEntry(q.poll() + ".class");
            if (ce == null) continue;
            Set<String> refs = new HashSet<>();
            try (java.io.InputStream in = z.getInputStream(ce)) { if (!uses(in.readAllBytes(), refs, classes, DropIn.class.getClassLoader())) continue; }
            catch (Exception e) { continue; }
            for (String r : refs) {
                String id = lib_id(r);
                if (z.getEntry(r + ".class") != null) { if (!classes.isEmpty() && seen.add(r)) q.add(r); }
                else if (id != null && !libs.contains(id) && !classes.contains(r) && DropIn.class.getClassLoader().getResource(r + ".class") == null) out.add(id);
            }
        }
        return out;
    }

    static boolean uses(byte[] b, Set<String> refs, Set<String> classes, ClassLoader cl) {
        org.objectweb.asm.tree.ClassNode c = new org.objectweb.asm.tree.ClassNode();
        new org.objectweb.asm.ClassReader(b).accept(c, org.objectweb.asm.ClassReader.SKIP_DEBUG | org.objectweb.asm.ClassReader.SKIP_FRAMES);
        List<String> targets = new ArrayList<>();
        boolean mixin = false;
        if (c.invisibleAnnotations != null) for (org.objectweb.asm.tree.AnnotationNode a : c.invisibleAnnotations) {
            if (!a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;") || a.values == null) continue;
            mixin = true;
            for (int i = 0; i + 1 < a.values.size(); i += 2) if (a.values.get(i + 1) instanceof List) for (Object v : (List<?>) a.values.get(i + 1)) {
                if (v instanceof org.objectweb.asm.Type) targets.add(((org.objectweb.asm.Type) v).getInternalName());
                else if (v instanceof String) targets.add(((String) v).replace('.', '/'));
            }
        }
        if (mixin) {
            boolean any = false;
            for (String t : targets) any |= classes.contains(t) || cl.getResource(t + ".class") != null;
            if (!any) return false;
        }

        java.util.function.Consumer<org.objectweb.asm.Type> ty = x -> { while (x.getSort() == org.objectweb.asm.Type.ARRAY) x = x.getElementType(); if (x.getSort() == org.objectweb.asm.Type.OBJECT) refs.add(x.getInternalName()); };
        java.util.function.Consumer<String> t = n -> { if (n != null) ty.accept(n.startsWith("[") ? org.objectweb.asm.Type.getType(n) : org.objectweb.asm.Type.getObjectType(n)); };
        java.util.function.Consumer<String> d = desc -> {
            org.objectweb.asm.Type x = org.objectweb.asm.Type.getType(desc);
            if (x.getSort() == org.objectweb.asm.Type.METHOD) { for (org.objectweb.asm.Type a : x.getArgumentTypes()) ty.accept(a); ty.accept(x.getReturnType()); }
            else ty.accept(x);
        };
        t.accept(c.superName);
        for (String i : c.interfaces) t.accept(i);
        for (org.objectweb.asm.tree.FieldNode f : c.fields) d.accept(f.desc);
        for (org.objectweb.asm.tree.MethodNode m : c.methods) {
            d.accept(m.desc);
            for (org.objectweb.asm.tree.AbstractInsnNode x : m.instructions) {
                if (x instanceof org.objectweb.asm.tree.MethodInsnNode) { t.accept(((org.objectweb.asm.tree.MethodInsnNode) x).owner); d.accept(((org.objectweb.asm.tree.MethodInsnNode) x).desc); }
                else if (x instanceof org.objectweb.asm.tree.FieldInsnNode) { t.accept(((org.objectweb.asm.tree.FieldInsnNode) x).owner); d.accept(((org.objectweb.asm.tree.FieldInsnNode) x).desc); }
                else if (x instanceof org.objectweb.asm.tree.TypeInsnNode) t.accept(((org.objectweb.asm.tree.TypeInsnNode) x).desc);
                else if (x instanceof org.objectweb.asm.tree.LdcInsnNode && ((org.objectweb.asm.tree.LdcInsnNode) x).cst instanceof org.objectweb.asm.Type && ((org.objectweb.asm.Type) ((org.objectweb.asm.tree.LdcInsnNode) x).cst).getSort() != org.objectweb.asm.Type.METHOD) ty.accept((org.objectweb.asm.Type) ((org.objectweb.asm.tree.LdcInsnNode) x).cst);
                else if (x instanceof org.objectweb.asm.tree.MultiANewArrayInsnNode) t.accept(((org.objectweb.asm.tree.MultiANewArrayInsnNode) x).desc);
            }
            for (org.objectweb.asm.tree.TryCatchBlockNode tc : m.tryCatchBlocks) t.accept(tc.type);
        }
        refs.remove(c.name);
        return true;
    }

    static void checked_ids(byte[] b, Set<String> into) {
        org.objectweb.asm.tree.ClassNode c = new org.objectweb.asm.tree.ClassNode();
        new org.objectweb.asm.ClassReader(b).accept(c, org.objectweb.asm.ClassReader.SKIP_DEBUG | org.objectweb.asm.ClassReader.SKIP_FRAMES);
        for (org.objectweb.asm.tree.MethodNode m : c.methods) if (m.instructions != null) for (org.objectweb.asm.tree.AbstractInsnNode x : m.instructions)
            if (x instanceof org.objectweb.asm.tree.MethodInsnNode mi && mi.name.equals("isModLoaded")) {
                org.objectweb.asm.tree.AbstractInsnNode p = x.getPrevious();
                while (p != null && p.getOpcode() < 0) p = p.getPrevious();
                if (p instanceof org.objectweb.asm.tree.LdcInsnNode l && l.cst instanceof String id) into.add(id.toLowerCase(java.util.Locale.ROOT));
            }
    }

    static final String[] LIB_PREFIX = { "java/", "javax/", "jdk/", "sun/", "kotlin/", "org/apache/", "com/google/", "org/slf4j/", "it/unimi/",
            "org/joml/", "org/lwjgl/", "org/spongepowered/", "com/llamalad7/", "net/fabricmc/", "org/objectweb/", "org/jetbrains/", "org/intellij/", "com/formdev/" };

    static final Set<String> PLAIN = new HashSet<>(java.util.Arrays.asList("api", "common", "core", "impl", "util", "utils", "client", "server",
            "mixin", "mixins", "block", "blocks", "item", "items", "lib", "internal", "main", "mod", "event", "events", "entity", "gui", "render",
            "com", "org", "net", "me", "io", "dev", "xyz", "fr", "de", "uk", "co", "github", "gitlab"));

    static String root(String cls) {
        String[] p = cls.split("/");
        int n = 2;
        if (p[0].length() <= 3) n = 3;
        if (p.length > 1 && (p[1].equals("github") || p[1].equals("gitlab"))) n = 4;
        return String.join("/", java.util.Arrays.copyOf(p, Math.min(n, Math.max(1, p.length - 1))));
    }

    static String shared(Set<String> l) {
        String[] a = null;
        int n = 0;
        for (String c : l) {
            String[] p = c.split("/");
            if (a == null) { a = p; n = p.length - 1; continue; }
            int i = 0;
            while (i < n && i < p.length - 1 && p[i].equals(a[i])) i++;
            n = i;
        }
        return n == 0 ? l.iterator().next() : String.join("/", java.util.Arrays.copyOf(a, n)) + "/X";
    }
    static String guess(String cls) {
        String[] p = cls.split("/");
        for (int i = p.length - 2; i >= 0; i--) if (!PLAIN.contains(p[i].toLowerCase(java.util.Locale.ROOT)) && p[i].length() > 2) return p[i];
        return p.length > 1 ? p[p.length - 2] : cls;
    }

    static String shown(String need) {
        for (String[] o : openhouse.vt.Live.OLD_ID) if (o[2].equals(need)) return o[1];
        int at = need.indexOf('@');
        return at < 0 ? need : need.substring(0, at);
    }

    static String said(String need) {
        for (String[] o : openhouse.vt.Live.OLD_ID) if (o[2].equals(need)) return o[1] + " for BTA " + o[3];
        return need.indexOf('#') >= 0 ? "a newer " + shown(need) : shown(need);
    }

    static final java.util.regex.Pattern NO_CLS = java.util.regex.Pattern.compile("(?:NoClassDefFoundError|ClassNotFoundException): ([\\w$]+(?:[./][\\w$]+)+)");
    static final java.util.regex.Pattern BY_MOD = java.util.regex.Pattern.compile("provided by '([^']+)'");
    static final java.util.regex.Pattern FRAME = java.util.regex.Pattern.compile("^\\s*at (?:knot//)?([\\w$.]+)\\.[\\w$<>]+\\(");
    static File died_file() { return new File(OpenHouseMod.dataDir(), "died-needing.properties"); }

    static boolean died_needing(List<String> log, File pack) {
        try {
            File[] jars = pack == null ? null : pack.listFiles((d, n) -> n.toLowerCase().endsWith(".jar"));
            int at = CrashReports.died_at(log);
            if (jars == null || at < 0) return false;
            String cls = null, by = null;
            List<String> frames = new ArrayList<>();
            for (int i = at; i < log.size(); i++) {
                String l = log.get(i);
                if (l.contains("Error loading class")) continue;
                java.util.regex.Matcher m = BY_MOD.matcher(l);
                if (by == null && m.find()) by = m.group(1);
                m = FRAME.matcher(l);
                if (m.find()) frames.add(m.group(1).replace('.', '/'));
                m = NO_CLS.matcher(l);
                if (cls == null && m.find()) cls = m.group(1).replace('.', '/');
            }
            if (cls == null || DropIn.class.getClassLoader().getResource(cls + ".class") != null) return false;
            String id = lib_id(cls);
            if (id == null) {

                if (cls.startsWith("net/minecraft/") || cls.startsWith("com/mojang/") || cls.startsWith("openhouse/") || cls.startsWith("rube")) return false;
                for (String lp : LIB_PREFIX) if (cls.startsWith(lp)) return false;
                for (String[] l7 : openhouse.vt.Live.LIBS7) if (cls.startsWith(l7[0])) return false;
            }
            if (pack_classes(jars).contains(cls)) return false;

            List<File> drops = new ArrayList<>(strays());
            File[] in = folder().listFiles((d, n) -> n.toLowerCase().endsWith(".jar"));
            if (in != null) for (File f : in) if (dropped(f.getName()) && !drops.contains(f)) drops.add(f);
            File who = null;
            java.util.Map<File, Set<String>> has = new java.util.LinkedHashMap<>();
            for (File f : drops) {
                Set<String> s = pack_classes(new File[] { f });
                if (s.contains(cls)) return false;
                has.put(f, s);
            }
            if (by != null) for (File f : has.keySet()) if (by.equals(mod_id(f))) who = f;
            if (who == null) for (String fr : frames) { for (java.util.Map.Entry<File, Set<String>> e : has.entrySet()) if (e.getValue().contains(fr)) { who = e.getKey(); break; } if (who != null) break; }
            if (who == null) return false;
            File mine = at(who.getName());
            String need = id != null ? id : guess(cls) + "@" + cls, k = who.getName() + "|" + mine.length();
            java.util.Properties p = SortPre.load(died_file());
            String was = p.getProperty(k, "");

            if (java.util.Arrays.asList(was.split("\n")).contains(need)) return false;
            p.setProperty(k, was.isEmpty() ? need : was + "\n" + need);
            SortPre.save(died_file(), p);

            new File(pack, ".built").delete();
            OpenHouseMod.LOG.info("{} died on {}: asking for {}", who.getName(), cls, said(need));
            return true;
        } catch (Throwable t) { return false; }
    }

    static List<String> died_needs(String name, Set<String> classes, Set<String> libs) {
        List<String> out = new ArrayList<>();
        if (!died_file().isFile()) return out;
        String was = SortPre.load(died_file()).getProperty(name + "|" + at(name).length());
        if (was == null) return out;
        for (String need : was.split("\n")) {
            int a = need.indexOf('@');
            boolean there = a >= 0 ? classes.contains(need.substring(a + 1)) : libs.contains(need);
            if (!there && !need.isEmpty()) out.add(need);
        }
        return out;
    }

    static java.util.Map<String, Object> meta(java.util.zip.ZipFile z, java.util.zip.ZipEntry e) throws java.io.IOException {
        if (e == null) return null;
        try (java.io.InputStream in = z.getInputStream(e)) { return openhouse.Json.obj(openhouse.Json.parse(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8))); }
        catch (RuntimeException bad) { return null; }
    }
    static void ids(java.util.Map<String, Object> m, Set<String> into) {
        String id = openhouse.Json.str(m.get("id"));
        if (id != null) into.add(id);
        Object pv = m.get("provides");
        if (pv instanceof List) for (Object o : (List<?>) pv) if (o instanceof String) into.add((String) o);
    }
}
