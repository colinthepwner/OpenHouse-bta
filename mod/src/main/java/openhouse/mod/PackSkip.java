package openhouse.mod;

import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

final class PackSkip {
    private PackSkip() { }

    static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("OpenHouse");

    static final class Jar {
        final File f; String id; final Set<String> deps = new HashSet<>(), provides = new HashSet<>(); Map<String, Object> want;
        String ver;

        File src; boolean sealed;
        Jar(File f) { this.f = f; this.src = f; }
    }

    static String name(Jar j) { String n = j.f.getName(); return j.sealed ? n.substring(0, n.length() - PackSeal.EXT.length()) : n; }

    static File skipped(File pack) { return new File(pack.getParentFile(), pack.getName() + "-skipped"); }

    static File note(File pack) { return new File(skipped(pack), "skipped.txt"); }

    static List<Jar> read(File pack, File look, File data) {
        List<Jar> out = new ArrayList<>();
        File[] fs = pack.listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".jar") || n.endsWith(PackSeal.EXT));
        if (fs == null) return out;
        java.util.Arrays.sort(fs);
        for (File f : fs) {
            Jar j = new Jar(f);
            if (f.getName().endsWith(PackSeal.EXT)) {
                j.sealed = true;
                String base = name(j);

                if (!PackRun.is_lib(base) && !ModTranslate.mark(pack, base).isFile()) continue;
                out.add(j);

                if (look == null) { j.src = null; continue; }
                j.src = new File(look, base);
                try { PackSeal.unseal(data, f, j.src); }
                catch (java.io.IOException bad) { j.src = null; j.id = "\u0000broken"; continue; }
            } else {

                if (PackRun.sealed(pack, f.getName()).isFile()) continue;
                out.add(j);
            }
            try (ZipFile z = new ZipFile(j.src)) {
                ZipEntry e = z.getEntry("fabric.mod.json");
                if (e == null) continue;
                String txt;
                try (InputStream in = z.getInputStream(e)) { txt = new String(in.readAllBytes(), StandardCharsets.UTF_8); }
                Map<String, Object> m = openhouse.Json.obj(openhouse.Json.parse(txt));
                if (m == null) continue;
                j.id = openhouse.Json.str(m.get("id"));
                j.ver = openhouse.Json.str(m.get("version"));
                Map<String, Object> dep = openhouse.Json.obj(m.get("depends"));
                if (dep != null) { j.deps.addAll(dep.keySet()); j.want = dep; }
                Object pv = m.get("provides");
                if (pv instanceof List) for (Object o : (List<?>) pv) j.provides.add(String.valueOf(o));
            } catch (Exception bad) {
                j.id = "\u0000broken";
            }
        }
        return out;
    }

    static boolean needed(Jar j, List<Jar> all, Set<Jar> going) {
        if (j.id == null || j.id.startsWith("\u0000")) return false;
        for (Jar o : all) if (o != j && !going.contains(o) && (j.id.equals(o.id) || o.provides.contains(j.id))) return false;
        return !needers(j, all, going).isEmpty();
    }

    static List<Jar> needers(Jar j, List<Jar> all, Set<Jar> going) {
        List<Jar> out = new ArrayList<>();
        if (j.id == null || j.id.startsWith("\u0000")) return out;
        for (Jar o : all) {
            if (o == j || going.contains(o)) continue;
            boolean n = o.deps.contains(j.id);
            for (String p : j.provides) n |= o.deps.contains(p);
            if (n) out.add(o);
        }
        return out;
    }

    static String wrong_game(Jar j) {
        if (j.want == null) return null;
        for (String id : new String[] { "minecraft", "fabricloader", "java" }) {
            Object w = j.want.get(id);
            if (w == null) continue;
            net.fabricmc.loader.api.Version have = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(id).map(c -> c.getMetadata().getVersion()).orElse(null);
            if (have == null) continue;
            List<String> any = new ArrayList<>();
            if (w instanceof List) for (Object o : (List<?>) w) any.add(String.valueOf(o)); else any.add(String.valueOf(w));
            boolean ok = false;
            try { for (String s : any) ok |= net.fabricmc.loader.api.metadata.version.VersionPredicate.parse(s).test(have); }
            catch (Exception unreadable) { ok = true; }
            if (!ok) return id + " " + any + ", this game has " + have.getFriendlyString();
        }
        return null;
    }

    static boolean mine(Jar j) { return OpenHouseMod.MOD_ID.equals(j.id); }

    static List<String> up_front(File pack) { return up_front(pack, PackRun.data()); }
    static List<String> up_front(File pack, File data) {
        File look = null;
        try {
            look = PackRun.any_sealed(pack) ? PackRun.look_dir(data) : null;
            return up_front(pack, look, data);
        } catch (java.io.IOException e) {
            LOG.warn("couldn't look at the room's translated mods: {}", e.toString());
            return up_front(pack, null, data);
        } finally {
            if (look != null) OpenHousePreLaunch.deleteTree(look);
        }
    }

    static List<String> up_front(File pack, File look, File data) {
        Map<String, String> before = notes(pack);
        note(pack).delete();
        List<Jar> all = read(pack, look, data);
        Map<Jar, String> go = new java.util.LinkedHashMap<>();
        Map<String, Jar> newest = new HashMap<>();
        Set<Jar> sure = new HashSet<>();
        for (Jar j : all) {
            if (mine(j)) continue;

            File last = new File(skipped(pack), ident(pack, j)), now = new File(pack, ident(pack, j));
            if (before.containsKey(name(j)) && last.isFile() && last.length() == now.length()) { go.put(j, before.get(name(j))); continue; }
            if ("\u0000broken".equals(j.id)) { go.put(j, "not a readable jar"); sure.add(j); continue; }
            String why = wrong_game(j);

            int up = why == null && j.src != null ? JavaFit.needs(j.src) : 0;
            if (up != 0) why = "java " + up + ", this game has " + JavaFit.HERE;
            if (why != null) { go.put(j, "made for " + why); sure.add(j); continue; }
            if (j.id == null) continue;

            Jar was = newest.get(j.id);
            if (was == null) { newest.put(j.id, j); continue; }
            boolean j_newer;
            try { j_newer = net.fabricmc.loader.api.Version.parse(j.ver).compareTo(net.fabricmc.loader.api.Version.parse(was.ver)) > 0; }
            catch (Exception e) { j_newer = j.f.lastModified() > was.f.lastModified(); }
            Jar old = j_newer ? was : j;
            if (j_newer) newest.put(j.id, j);
            go.put(old, "an older copy of " + j.id);
        }
        return move(pack, all, go, sure);
    }

    static List<String> after_crash(File pack, File log) { return after_crash(pack, log, PackRun.data()); }
    static List<String> after_crash(File pack, File log, File data) {
        List<String> lines;
        try { lines = Files.readAllLines(log.toPath(), StandardCharsets.ISO_8859_1); } catch (Exception e) { return new ArrayList<>(); }
        File look = null;
        try {
            look = PackRun.any_sealed(pack) ? PackRun.look_dir(data) : null;
            List<Jar> all = read(pack, look, data);

            List<File> jars = new ArrayList<>();
            for (Jar j : all) if (!mine(j) && j.src != null) jars.add(j.src);
            Set<String> blamed = ModCrash.culprits(lines, ModCrash.idsOf(jars), new HashSet<>());
            Map<Jar, String> go = new java.util.LinkedHashMap<>();
            for (Jar j : all) if (j.id != null && !mine(j) && blamed.contains(j.id)) go.put(j, "it stopped the game starting");
            for (Jar j : all) if (!mine(j) && !go.containsKey(j) && unreadable(lines, name(j))) go.put(j, "the game couldn't read it");
            return move(pack, all, go, new HashSet<>());
        } catch (java.io.IOException e) {
            LOG.warn("couldn't look at the room's translated mods: {}", e.toString());
            return new ArrayList<>();
        } finally {
            if (look != null) OpenHousePreLaunch.deleteTree(look);
        }
    }

    static boolean unreadable(List<String> lines, String jar) {
        for (String l : lines) {
            int at = l.indexOf("Error analyzing ");
            if (at < 0) continue;
            for (int i = l.indexOf(jar, at); i >= 0; i = l.indexOf(jar, i + 1)) {
                char b = l.charAt(i - 1);
                int e = i + jar.length();
                boolean whole = (b == '/' || b == '\\' || b == '[' || b == ' ') && (e == l.length() || ":] ".indexOf(l.charAt(e)) >= 0);
                if (whole) return true;
            }
        }
        return false;
    }

    static String ident(File pack, Jar j) {
        return j.sealed && ModTranslate.orig(pack, name(j)).isFile() ? ModTranslate.orig(pack, name(j)).getName() : j.f.getName();
    }

    static final Map<String, String> kept = new java.util.LinkedHashMap<>();

    static List<String> move(File pack, List<Jar> all, Map<Jar, String> go, Set<Jar> sure) {
        List<String> out = new ArrayList<>();
        for (boolean more = true; more; ) {
            more = false;
            for (Jar j : new ArrayList<>(sure)) for (Jar o : needers(j, all, go.keySet())) {
                if (mine(o)) continue;
                go.put(o, "needs " + j.id + ", which can't load here"); sure.add(o); more = true;
            }
        }

        kept.clear();
        boolean again = true;
        while (again) {
            again = false;
            for (Jar j : new ArrayList<>(go.keySet())) if (!sure.contains(j) && needed(j, all, go.keySet())) {
                List<String> by = new ArrayList<>();
                for (Jar o : needers(j, all, go.keySet())) by.add(o.id == null ? o.f.getName() : o.id);
                kept.put(j.id, String.join(", ", by));
                go.remove(j); again = true;
            }
        }
        if (go.isEmpty()) return out;
        File to = skipped(pack);
        to.mkdirs();
        StringBuilder nb = new StringBuilder();
        for (Map.Entry<Jar, String> e : go.entrySet()) {
            Jar j = e.getKey();
            try {
                mv(j.f, new File(to, j.f.getName()));

                if (j.sealed) for (File c : new File[] { ModTranslate.mark(pack, name(j)), ModTranslate.orig(pack, name(j)) })
                    if (c.isFile()) mv(c, new File(to, c.getName()));
                out.add(name(j) + ": " + e.getValue());
                nb.append(name(j)).append('\t').append(j.id == null || j.id.startsWith("\u0000") ? "" : j.id).append('\t').append(e.getValue()).append('\n');
                LOG.warn("left {} out of the room's mods: {}", name(j), e.getValue());
            } catch (Exception x) {
                LOG.warn("couldn't set {} aside: {}", name(j), x.toString());
            }
        }
        try { Files.write(note(pack).toPath(), nb.toString().getBytes(StandardCharsets.UTF_8), java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND); } catch (Exception ignored) { }
        return out;
    }

    static void mv(File f, File to) throws Exception {
        for (int i = 0; ; i++) {
            try {

                if (to.exists() && Files.isSameFile(f.toPath(), to.toPath())) Files.delete(f.toPath());
                else Files.move(f.toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING);
                return;
            }
            catch (java.nio.file.FileSystemException x) {
                if (i >= 15 || x instanceof java.nio.file.NoSuchFileException) throw x;
                Thread.sleep(200);
            }
        }
    }

    static Map<String, String> notes(File pack) {
        Map<String, String> m = new java.util.LinkedHashMap<>();
        try { for (String l : Files.readAllLines(note(pack).toPath(), StandardCharsets.UTF_8)) { String[] p = l.split("\t", 3); if (p.length == 3) m.put(p[0], p[2]); } }
        catch (Exception none) { }
        return m;
    }

    static boolean told;
    static String said() {
        if (told) return null;
        told = true;

        String pk = System.getProperty("fabric.modsFolder");
        if (System.getProperty("openhouse.pack") == null || pk == null) return null;

        File pd = PackRun.this_run() != null ? new File(new File(PackRun.data(), "packs"), System.getProperty("openhouse.pack")) : new File(pk);
        List<String> names = new ArrayList<>();
        try {
            for (String l : Files.readAllLines(note(pd).toPath(), StandardCharsets.UTF_8)) {
                String[] p = l.split("\t", 3);
                if (p.length == 3) names.add(p[1].isEmpty() ? p[0] : p[1]);
            }
        } catch (Exception none) { return null; }
        if (names.isEmpty()) return null;
        return net.minecraft.core.lang.I18n.getInstance().translateKeyAndFormat("gui.openhouse.mods.leftout", names.size(), String.join(", ", names));
    }
}
