package openhouse.mod;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModOrigin;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

final class SortPre {
    private SortPre() { }

    static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("OpenHouse");
    static final String GUARD = "openhouse.sorted", OWN = "openhouse";

    static File notes_file(File data) { return new File(data, "sort.properties"); }

    static void run() throws Exception {
        if (!System.getProperty("openhouse.pack", "").isEmpty() || Boolean.getBoolean("openhouse.nodropin")) return;
        String copy = openhouse.gate.Gate.copy();
        File gd = FabricLoader.getInstance().getGameDir().toFile(), data = new File(gd, OWN), nf = notes_file(data);
        String prop = System.getProperty("fabric.modsFolder", "");
        File mods = prop.isEmpty() ? new File(gd, "mods") : new File(prop), ov = new File(mods, DropIn.FOLDER);
        Properties notes = load(nf), was = (Properties) notes.clone();
        List<File> aside = new ArrayList<>();
        try {
            sources(mods, ov, data, notes, aside);

            if (copy.isEmpty() || copy.equals("7") || copy.equals("731") || copy.equals("730")) sort(mods, ov, data, copy, notes, aside);
        }
        finally { if (!notes.equals(was)) save(nf, notes); }
        if (!aside.isEmpty()) restart(aside, data);
    }

    static void sources(File mods, File ov, File data, Properties notes, List<File> aside) {
        for (File d : new File[]{ mods, ov }) {
            File[] f = d.listFiles((x, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".jar"));
            if (f != null) for (File x : f) {
                if (!openhouse.vt.Twice.no_code(x)) continue;
                String n = x.getName(), id = DropIn.mod_id(x);
                give_back(mods, data, id);
                boolean real = false;
                for (File o : new File[]{ mods, ov }) {
                    File[] l = o.listFiles((y, m) -> m.toLowerCase(java.util.Locale.ROOT).endsWith(".jar"));
                    if (l != null) for (File y : l) real |= id != null && id.equals(DropIn.mod_id(y)) && !openhouse.vt.Twice.no_code(y);
                }
                if (!real) notes.setProperty("src|" + n, "1");
                try {
                    Files.move(x.toPath(), new File(x.getPath() + ".disabled").toPath(), StandardCopyOption.REPLACE_EXISTING);
                    LOG.info("{} is only a mod's source code, there's nothing in it to run: set aside as {}.disabled", n, n);
                    continue;
                } catch (Exception busy) { }
                boolean can = false;
                try { can = openhouse.Rtc.self().isFile(); } catch (Exception ignored) { }
                if ("tried".equals(System.getProperty(GUARD)) || !can) { LOG.warn("{} is only a mod's source code and couldn't be set aside: take it out of mods/", n); continue; }
                LOG.info("{} is only a mod's source code, there's nothing in it to run: setting it aside. the game starts again for it", n);
                aside.add(x);
            }
        }
    }

    private static void give_back(File mods, File data, String id) {
        File[] off = mods.listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".jar.disabled"));
        File log = new File(data, "update.log");
        if (id == null || off == null || off.length == 0 || !log.isFile()) return;
        try {
            String was = new String(Files.readAllBytes(log.toPath()), java.nio.charset.StandardCharsets.UTF_8);
            for (File x : off) {
                String n = x.getName().substring(0, x.getName().length() - ".disabled".length());
                File to = new File(mods, n);
                if (to.exists() || !was.contains("set " + n + " aside as ") || !id.equals(DropIn.mod_id(x)) || openhouse.vt.Twice.no_code(x)) continue;
                Files.move(x.toPath(), to.toPath());
                LOG.info("{} is back in mods/: it was set aside for a jar with no code in it", n);
            }
        } catch (Exception e) { LOG.info("couldn't put a mod back that was set aside for its source code: {}", e.toString()); }
    }

    static final Set<String> OTHER = Set.of("legacybridge");
    static boolean other(File jar) { String id = DropIn.mod_id(jar); return id != null && OTHER.contains(id); }
    static boolean other_here(File mods, boolean look) {
        for (String id : OTHER) if (FabricLoader.getInstance().isModLoaded(id)) return true;
        if (!look) return false;
        File[] f = mods.listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".jar"));
        if (f != null) for (File x : f) if (other(x)) return true;
        return false;
    }

    static boolean other_back(File mods, File ov, Properties notes) {
        File[] f = ov.listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".jar"));
        boolean any = false;
        if (f != null) for (File x : f) {
            if (!other(x)) continue;
            File to = new File(mods, x.getName());
            try {
                if (to.exists()) to = new File(ov, x.getName() + ".disabled");
                Files.move(x.toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING);
                notes.remove("moved|" + x.getName());
                any = true;
                LOG.info("{} was moved to mods/{} by mistake: it's back in {}", x.getName(), DropIn.FOLDER, to.getParentFile().equals(mods) ? "mods/" : "there, set aside");
            } catch (Exception e) { LOG.warn("couldn't move {} back to mods/: {}. move it there yourself", x.getName(), e.toString()); }
        }
        return any;
    }

    static String other_pick(File mods, File data, List<File> aside) {
        File[] f = mods.listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".jar"));
        List<File> its = new ArrayList<>();
        if (f != null) for (File x : f) if (x.isFile() && other(x)) its.add(x);
        if (its.isEmpty()) return null;
        boolean can = false;
        try { can = openhouse.Rtc.self().isFile(); } catch (Exception ignored) { }
        String pick = OtherAsk.pick(its.get(0), data, "tried".equals(System.getProperty(GUARD)) || !can);
        if (!OtherAsk.IN.equals(pick)) return pick;
        Set<File> running = running();
        for (File x : its) {
            if (running != null && !running.contains(x.toPath().toAbsolutePath().normalize().toFile())) {
                try { Files.move(x.toPath(), new File(x.getPath() + ".disabled").toPath(), StandardCopyOption.REPLACE_EXISTING); continue; }
                catch (Exception busy) { }
            }
            LOG.info("{} is set aside, RUBE runs the old mods from here on. the game starts again for it", x.getName());
            aside.add(x);
        }
        return pick;
    }

    static void sort(File mods, File ov, File data, String copy, Properties notes, List<File> aside) {
        finish(mods, ov, notes);
        damaged(mods, ov, notes);
        boolean back = copy.isEmpty() && other_back(mods, ov, notes);
        if (takes_beta(copy)) { libs(mods, ov); zips(ov); }
        Properties both = null;
        if (copy.isEmpty() && other_here(mods, back)) {
            String pick = other_pick(mods, data, aside);
            if (OtherAsk.IN.equals(pick)) return;
            if (!OtherAsk.BOTH.equals(pick)) { LOG.info("another loader for old mods is in: mods/ is left to it, mods/{} is still read", DropIn.FOLDER); return; }
            both = OtherAsk.before(mods, data, new File(data.getParentFile(), "logs"));
            LOG.info("another loader for old mods is in and so is RUBE: it gets first go at mods/, RUBE takes what it couldn't run");
        } else if (copy.isEmpty()) OtherAsk.gone(data);
        File[] f = mods.listFiles((d, n) -> { String l = n.toLowerCase(java.util.Locale.ROOT); return l.endsWith(".jar") || l.endsWith(".zip") && (LIBS.contains(new File(d, n)) || beta(new File(d, n))); });
        if (f == null) return;
        java.util.Arrays.sort(f);
        File self = null;
        try { self = openhouse.Rtc.self().getAbsoluteFile(); } catch (Exception ignored) { }
        List<File> jars = new ArrayList<>();
        for (File x : f) if (x.isFile() && !x.getAbsoluteFile().equals(self) && !aside.contains(x) && !other(x)) jars.add(x);
        String gv = FabricLoader.getInstance().getModContainer("minecraft").map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("");
        Set<String> used = new HashSet<>();
        Map<File, String> go = pick(jars, ov, copy, openhouse.Version.VERSION + "|" + gv + "|", notes, used, () -> {
            try { return game(copy, data, gv); }
            catch (Throwable t) { LOG.info("couldn't read this game's jars to sort mods/: {}", t.toString()); return null; }
        });
        notes.keySet().removeIf(k -> ((String) k).startsWith("v|") && !used.contains(k));
        if (both != null) OtherAsk.share(go, both, data);
        if (go.isEmpty()) return;
        Set<File> running = running();
        List<File> held = new ArrayList<>();
        for (Map.Entry<File, String> e : go.entrySet()) {
            File x = e.getKey();
            String sz = String.valueOf(x.length());

            if (running != null && !running.contains(x.toPath().toAbsolutePath().normalize().toFile())) {
                try { ov.mkdirs(); Files.move(x.toPath(), new File(ov, ov_name(x.getName())).toPath()); moved(notes, x.getName(), sz, e.getValue()); continue; }
                catch (Exception busy) { }
            }
            held.add(x);
        }
        if (held.isEmpty()) return;
        boolean can = false;
        try { can = openhouse.Rtc.self().isFile(); } catch (Exception ignored) { }
        if ("tried".equals(System.getProperty(GUARD)) || !can) {
            for (File x : held) LOG.warn("{} {} and couldn't be moved to mods/{} this start: move it there yourself", x.getName(), what(go.get(x)), DropIn.FOLDER);
            return;
        }
        for (File x : held) {
            String pv = notes.getProperty("pending|" + x.getName());
            notes.setProperty("pending|" + x.getName(), x.length() + "|" + (pv == null ? "0" : pv.split("\\|")[1]) + "|" + go.get(x));
            LOG.info("{} {}: moving it to mods/{}. the game starts again for it", x.getName(), what(go.get(x)), DropIn.FOLDER);
        }
        aside.addAll(held);
    }

    static Map<File, String> pick(List<File> jars, File ov, String copy, String pre, Properties notes, Set<String> used, java.util.function.Supplier<G> game) {
        Map<File, String> out = new LinkedHashMap<>();
        G g = null;
        boolean asked = false;
        for (File x : jars) {
            String n = x.getName(), sz = String.valueOf(x.length()), kept = notes.getProperty("keep|" + n);
            if (kept != null) { if (kept.equals(sz)) continue; notes.remove("keep|" + n); }

            if (sz.equals(notes.getProperty("moved|" + n))) {
                notes.remove("moved|" + n);
                notes.setProperty("keep|" + n, sz);
                LOG.info("{} is back in mods/ after it was moved to mods/{}: left where you put it from now on", n, DropIn.FOLDER);
                continue;
            }

            if (new File(ov, ov_name(n)).exists() || new File(x.getPath() + ".disabled").exists()) continue;
            if (LIBS.contains(x)) { out.put(x, "b1.7.3"); continue; }
            String k = "v|" + pre + n + "|" + sz + "|" + x.lastModified(), v = notes.getProperty(k);
            if (v == null) {
                if (!asked) { asked = true; g = game.get(); }
                if (g == null) continue;
                v = verdict(x, copy, g);
                if (v == null) continue;
                notes.setProperty(k, v.isEmpty() ? "-" : v);
            } else if (v.equals("-")) v = "";
            used.add(k);
            if (!v.isEmpty()) out.put(x, v);
        }
        if (out.isEmpty()) return out;

        if (copy.isEmpty()) {
            Map<String, Integer> cnt = new HashMap<>();
            Map<File, String> ids = new HashMap<>();
            for (File x : jars) { String id = DropIn.mod_id(x); if (id != null) { ids.put(x, id); cnt.merge(id, 1, Integer::sum); } }
            out.keySet().removeIf(x -> ids.get(x) != null && cnt.get(ids.get(x)) > 1);
        }

        if (!out.isEmpty()) {
            List<Set<String>> keys = openhouse.ModShare.bridge_keys(jars);
            out.keySet().removeIf(x -> openhouse.ModShare.original_of(x, keys));
        }
        return out;
    }

    static String verdict(File x, String copy, G g) {
        try {

            if (beta(x)) return takes_beta(copy) ? "b1.7.3" : "";
            String id = DropIn.mod_id(x);

            if (id == null || openhouse.gate.Gate.ours(id) || OTHER.contains(id) || openhouse.vt.Live.is_lib(x)) return "";
            if (copy.isEmpty() && DropIn.rubeb(x)) return "";
            String up = openhouse.vt.Up.source(Files.readAllBytes(x.toPath()), g::has);
            if (up != null) return up.equals("71") ? "7.1" : "7.2";
            if (copy.isEmpty()) {
                if (DropIn.why_old(x, g.jars, g.no_srv, g.newer) != null) return "7.3";

                return lacks(x) ? NEEDS : "";
            }
            String why = openhouse.vt.Live.why_foreign(x, g.jars, g.no_srv);
            if (why != null && g.no_srv && why.startsWith("net/minecraft/server/")) why = null;
            return why != null ? "8.0" : "";
        } catch (Throwable t) {
            LOG.info("couldn't tell which BTA {} is for: {}", x.getName(), t.toString());
            return null;
        }
    }

    static final String NEEDS = "needs";
    static String what(String bta) { return NEEDS.equals(bta) ? "needs a mod that isn't here" : "is a mod for BTA " + bta; }

    static Set<String> late;
    static Set<String> late_names() {
        if (late != null) return late;
        Set<String> out = new HashSet<>(), seen = new HashSet<>();
        try {
            for (net.fabricmc.loader.api.ModContainer c : net.fabricmc.loader.api.FabricLoader.getInstance().getAllMods())
                for (java.nio.file.Path p : c.getOrigin().getKind() == net.fabricmc.loader.api.metadata.ModOrigin.Kind.PATH ? c.getOrigin().getPaths() : java.util.Collections.<java.nio.file.Path>emptyList())
                    seen.add(p.toAbsolutePath().normalize().toString().toLowerCase(java.util.Locale.ROOT));
            File[] fs = HalpLibeKeeper.mods().listFiles();
            if (fs != null) for (File f : fs) {
                if (!f.isFile() || !f.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".jar")) continue;
                if (seen.contains(f.toPath().toAbsolutePath().normalize().toString().toLowerCase(java.util.Locale.ROOT))) continue;
                DropIn.names(Files.readAllBytes(f.toPath()), out, 0);
            }
        } catch (Throwable t) { LOG.info("couldn't list the jars that came in this start: {}", t.toString()); }
        return late = out;
    }
    static boolean lacks(File x) {
        try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(x)) {
            java.util.zip.ZipEntry e = z.getEntry("fabric.mod.json");
            Map<String, Object> m = e == null ? null : DropIn.meta(z, e);
            if (m == null) return false;
            List<String> l = DropIn.class_needs(x, m, new HashSet<>(late_names()), new HashSet<>());
            if (!l.isEmpty()) LOG.info("{} can't start without {}: nothing here has it", x.getName(), l);
            return !l.isEmpty();
        } catch (Throwable t) { return false; }
    }

    static boolean takes_beta(String copy) { return copy.isEmpty() || copy.equals("7"); }

    static Properties beta_memo;
    static File beta_file() { return new File(new File(FabricLoader.getInstance().getGameDir().toFile(), OWN), "beta-memo.properties"); }
    static synchronized boolean beta(File x) {
        try {
            if (!x.isFile() || x.length() >= 64L << 20) return false;
            String pre = openhouse.Version.VERSION + "|";
            if (beta_memo == null) {
                beta_memo = load(beta_file());
                beta_memo.keySet().removeIf(k -> !((String) k).startsWith(pre));
                if (beta_memo.size() > 400) beta_memo.clear();
            }
            String k = pre + x.getAbsolutePath() + "|" + x.length() + "|" + x.lastModified(), v = beta_memo.getProperty(k);
            if (v != null) return v.equals("1");
            boolean b = openhouse.vt.BetaIn.is_beta(Files.readAllBytes(x.toPath()));
            beta_memo.setProperty(k, b ? "1" : "0");
            try { save(beta_file(), beta_memo); } catch (Throwable ignored) { }
            return b;
        }
        catch (Throwable t) { return false; }
    }
    static boolean has(File jar, String entry) {
        try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(jar)) { return z.getEntry(entry) != null; } catch (Exception e) { return false; }
    }

    static void damaged(File mods, File ov, Properties notes) {
        Set<String> is = new HashSet<>();
        for (File d : new File[]{ mods, ov }) {
            File[] f = d.listFiles((x, n) -> { String l = n.toLowerCase(java.util.Locale.ROOT); return l.endsWith(".zip") || l.endsWith(".jar"); });
            if (f != null) for (File x : f) {
                String k = "torn|" + x.getName(), sz = String.valueOf(x.length());
                if (!torn(x)) continue;
                is.add(k);
                if (sz.equals(notes.getProperty(k))) continue;
                notes.setProperty(k, sz);
                LOG.warn("{} is damaged (its download got cut off?): get it again", x.getName());
            }
        }
        notes.keySet().removeIf(k -> ((String) k).startsWith("torn|") && !is.contains(k));
    }
    static boolean torn(File x) {
        if (!x.isFile() || x.length() == 0) return false;
        try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(x)) { return false; }
        catch (java.util.zip.ZipException e) { return true; }
        catch (Exception e) { return false; }
    }

    static final Set<File> LIBS = new HashSet<>();
    static void libs(File mods, File ov) {
        LIBS.clear();
        List<File> odd = new ArrayList<>(), all = new ArrayList<>();
        for (File d : new File[]{ mods, ov }) {
            File[] f = d.listFiles((x, n) -> { String l = n.toLowerCase(java.util.Locale.ROOT); return l.endsWith(".zip") || l.endsWith(".jar"); });
            if (f != null) for (File x : f) {
                if (beta(x)) all.add(x);
                else if (x.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".zip")) odd.add(x);
            }
        }
        if (odd.isEmpty() || all.isEmpty()) return;
        all.addAll(odd);

        List<String> ids = new ArrayList<>();
        for (File x : all) ids.add(x.getAbsolutePath() + "|" + x.length() + "|" + x.lastModified());
        java.util.Collections.sort(ids);
        String k = openhouse.Version.VERSION + "|libs|" + java.util.UUID.nameUUIDFromBytes(String.join("\n", ids).getBytes(java.nio.charset.StandardCharsets.UTF_8)), v;
        synchronized (SortPre.class) { v = beta_memo == null ? null : beta_memo.getProperty(k); }
        if (v != null) {
            Set<String> is = new HashSet<>(java.util.Arrays.asList(v.split("\\|")));
            for (File x : all) if (is.contains(x.getAbsolutePath())) LIBS.add(x);
            return;
        }
        Set<File> r = openhouse.vt.BetaSet.lib_files(all);
        LIBS.addAll(r);
        StringBuilder o = new StringBuilder();
        for (File x : r) o.append(x.getAbsolutePath()).append('|');
        synchronized (SortPre.class) {
            if (beta_memo == null) return;
            beta_memo.keySet().removeIf(q -> ((String) q).contains("|libs|"));
            beta_memo.setProperty(k, o.toString());
            try { save(beta_file(), beta_memo); } catch (Throwable ignored) { }
        }
    }
    static String ov_name(String n) { return n.toLowerCase(java.util.Locale.ROOT).endsWith(".zip") ? n.substring(0, n.length() - 4) + ".jar" : n; }

    static void zips(File ov) {
        File[] z = ov.listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".zip"));
        if (z != null) for (File x : z) {
            File to = new File(ov, ov_name(x.getName()));
            if (to.exists() || !LIBS.contains(x) && !beta(x)) continue;
            try { Files.move(x.toPath(), to.toPath()); LOG.info("{} is a Beta 1.7.3 mod: it runs as {}", x.getName(), to.getName()); }
            catch (Exception e) { LOG.info("couldn't take {} in: {}", x.getName(), e.toString()); }
        }
    }

    static final class G {
        final List<File> jars = new ArrayList<>();
        boolean no_srv, newer;
        private Set<String> names;

        boolean has(String cls) {
            if (names == null) {
                names = new HashSet<>();
                for (File j : jars) try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(j)) {
                    for (java.util.Enumeration<? extends java.util.zip.ZipEntry> e = z.entries(); e.hasMoreElements(); ) {
                        String n = e.nextElement().getName();
                        if (n.endsWith(".class")) names.add(n.substring(0, n.length() - 6));
                    }
                } catch (Exception ignored) { }
            }
            return names.contains(cls);
        }
    }

    static G prep(String copy, List<File> jars, boolean no_srv, boolean newer) throws java.io.IOException {

        openhouse.vt.Live.copy(copy.isEmpty() ? "8" : copy);
        G g = new G();
        g.jars.addAll(jars);
        g.no_srv = no_srv;
        g.newer = newer;
        return g;
    }

    static G game(String copy, File data, String gv) throws Exception {
        List<File> l = new ArrayList<>();
        try {
            ModContainer mc = FabricLoader.getInstance().getModContainer("minecraft").orElse(null);
            if (mc != null) for (java.nio.file.Path p : mc.getOrigin().getPaths()) {
                try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(p.toFile())) { if (z.getEntry("net/minecraft/client/Minecraft.class") != null) { l.add(p.toFile()); break; } }
                catch (Exception notajar) { }
            }
        } catch (Throwable old_loader) { }
        if (l.isEmpty()) {
            java.net.URL u = SortPre.class.getClassLoader().getResource("net/minecraft/client/Minecraft.class");
            String s = u == null ? "" : u.toString();
            if (s.startsWith("jar:file:") && s.contains("!/")) l.add(new File(new java.net.URI(s.substring(4, s.indexOf("!/")))));
        }
        if (l.isEmpty()) return null;
        File srv = openhouse.Rtc.btaServerIfThere(new File(data, "lib"), gv);
        if (srv != null) l.add(srv);
        openhouse.Bta.V v = openhouse.Bta.byName(gv);
        return prep(copy, l, srv == null, v != null && v.is8() && v.server_sha == null);
    }

    static Set<File> running() {
        try {
            Set<File> s = new HashSet<>();
            for (ModContainer c : FabricLoader.getInstance().getAllMods()) {
                ModOrigin o = c.getOrigin();
                if (o.getKind() == ModOrigin.Kind.PATH) for (java.nio.file.Path p : o.getPaths()) s.add(p.toAbsolutePath().normalize().toFile());
            }
            return s;
        } catch (Throwable t) {
            return null;
        }
    }

    static void finish(File mods, File ov, Properties notes) {
        for (String k : notes.stringPropertyNames()) {
            if (!k.startsWith("pending|")) continue;
            String n = k.substring(8);
            String[] p = notes.getProperty(k).split("\\|");
            if (p.length < 3) { notes.remove(k); continue; }
            File off = new File(mods, n + ".disabled"), x = new File(mods, n), to = new File(ov, ov_name(n));
            if (off.isFile() && String.valueOf(off.length()).equals(p[0])) {
                notes.remove(k);
                if (to.exists()) { LOG.info("{} is in mods/{} already: the copy from mods/ stays set aside as {}", n, DropIn.FOLDER, off.getName()); continue; }
                try { ov.mkdirs(); Files.move(off.toPath(), to.toPath()); moved(notes, n, p[0], p[2]); }
                catch (Exception e) { LOG.warn("couldn't move {} on to mods/{}: {}. it's set aside as {}", n, DropIn.FOLDER, e.toString(), off.getName()); }
                continue;
            }
            if (x.isFile() && String.valueOf(x.length()).equals(p[0])) {

                int t = 1;
                try { t = Integer.parseInt(p[1]) + 1; } catch (NumberFormatException ignored) { }
                if (t < 2) { notes.setProperty(k, p[0] + "|" + t + "|" + p[2]); continue; }
                notes.remove(k);
                notes.setProperty("keep|" + n, p[0]);
                LOG.warn("{} is a mod for BTA {} and couldn't be moved out of mods/ twice now: left there. move it to mods/{} yourself", n, p[2], DropIn.FOLDER);
                continue;
            }
            notes.remove(k);
        }
    }

    static void moved(Properties notes, String n, String sz, String bta) {
        notes.setProperty("moved|" + n, sz);
        notes.setProperty("tell|" + n, bta);
        LOG.info("{} {}: moved it to mods/{}", n, what(bta), DropIn.FOLDER);
    }

    static volatile boolean swapping;

    static void restart(List<File> aside, File data) throws Exception {
        File work = new File(data, "openhouse-modswap.jar");
        work.getParentFile().mkdirs();
        Files.copy(openhouse.Rtc.self().toPath(), work.toPath(), StandardCopyOption.REPLACE_EXISTING);
        List<String> again = Relaunch.command(null, null);
        int at = again.indexOf("-cp");
        again.add(at < 0 ? 1 : at, "-D" + GUARD + "=tried");
        List<String> cmd = new ArrayList<>(java.util.Arrays.asList(
                new File(new File(System.getProperty("java.home"), "bin"), "java").getAbsolutePath(), "-Xmx64m", "-Djava.awt.headless=true",
                "-cp", work.getAbsolutePath(), "openhouse.ModSwap",
                new File(data, "update.log").getAbsolutePath(), new File(data, "restart.log").getAbsolutePath(),
                new File(System.getProperty("user.dir")).getAbsolutePath(), new File(data, "backups/mods").getAbsolutePath()));
        for (File x : aside) { cmd.add(x.getAbsolutePath()); cmd.add("-"); }
        cmd.add("--");
        cmd.addAll(again);
        new ProcessBuilder(cmd).redirectErrorStream(true).redirectOutput(new File(data, "modswap.out")).start();
        swapping = true;
        System.exit(0);
    }

    static void say() {
        try {
            File nf = notes_file(OpenHouseMod.dataDir());
            Properties p = load(nf);
            List<String> n = new ArrayList<>(), bta = new ArrayList<>();
            for (String k : p.stringPropertyNames()) if (k.startsWith("tell|")) { n.add(k.substring(5)); bta.add(p.getProperty(k)); }
            if (BackupSpace.notice != null) return;
            for (String k : p.stringPropertyNames()) if (k.startsWith("torn|")) { BackupSpace.notice = k.substring(5) + " is damaged, so it can't run. Download it again"; return; }
            for (String k : p.stringPropertyNames()) if (k.startsWith("src|")) {
                BackupSpace.notice = k.substring(4) + " is source code, not the mod";
                p.remove(k);
                save(nf, p);
                return;
            }
            if (n.isEmpty()) { lonely(); if (BackupSpace.notice == null) BackupSpace.notice = DropIn.sits_out(); }
            if (n.isEmpty() || OpenHouseMod.PACK.isEmpty()) return;
            BackupSpace.notice = n.size() == 1 ? "Moved " + n.get(0) + (NEEDS.equals(bta.get(0)) ? " to mods/" + DropIn.FOLDER + ": it needs a mod that isn't here"
                    : (bta.get(0).startsWith("b") ? " (a Beta 1.7.3 mod)" : " (a mod for BTA " + bta.get(0) + ")") + " to mods/" + DropIn.FOLDER + ": it runs translated")
                    : bta.contains(NEEDS) ? "Moved " + n.size() + " mods to mods/" + DropIn.FOLDER + ": they need other mods or another BTA"
                    : "Moved " + n.size() + " mods made for other BTA versions to mods/" + DropIn.FOLDER + ": they run translated";
            p.keySet().removeIf(k -> ((String) k).startsWith("tell|"));
            save(nf, p);
        } catch (Throwable ignored) { }
    }

    private static void lonely() {
        Map<String, String> l = openhouse.mod.beta.ml.Boot.NEEDS;
        if (l.isEmpty()) return;
        String id = l.keySet().iterator().next();
        String name = FabricLoader.getInstance().getModContainer("beta_" + id).map(m -> m.getMetadata().getName()).orElse(id);
        BackupSpace.notice = name + " needs " + l.get(id) + " to work. Add it to your mods" + (l.size() > 1 ? " (" + (l.size() - 1) + " more like it)" : "");
    }

    static Properties load(File f) {
        Properties p = new Properties();
        try (java.io.InputStream in = Files.newInputStream(f.toPath())) { p.load(in); } catch (Exception ignored) { }
        return p;
    }

    static void save(File f, Properties p) {
        try {
            f.getParentFile().mkdirs();
            try (java.io.OutputStream o = Files.newOutputStream(f.toPath())) { p.store(o, null); }
        } catch (Exception e) { LOG.info("couldn't keep {}: {}", f.getName(), e.toString()); }
    }
}
