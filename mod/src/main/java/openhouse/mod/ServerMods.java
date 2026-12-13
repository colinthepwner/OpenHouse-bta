package openhouse.mod;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModEnvironment;
import net.fabricmc.loader.api.metadata.ModOrigin;

public final class ServerMods {
    private ServerMods() { }

    static final Set<String> BUILTIN = new HashSet<>(java.util.Arrays.asList("minecraft", "java", "fabricloader", "mixinextras"));

    static final class Entry {
        final String id, version, name;
        final File jar;
        final boolean clientOnly;

        ServerCopy.Plan plan;
        Entry(String id, String version, String name, File jar, boolean clientOnly) {
            this.id = id; this.version = version; this.name = name; this.jar = jar; this.clientOnly = clientOnly;
        }
    }

    static List<Entry> loaded() {
        File folder = LocalServer.modsFolder().getAbsoluteFile();
        List<Entry> out = new ArrayList<>();
        Set<File> seen = new HashSet<>();
        for (ModContainer c : FabricLoader.getInstance().getAllMods()) {
            String id = c.getMetadata().getId();
            if (BUILTIN.contains(id) || "builtin".equals(c.getMetadata().getType())) continue;
            ModOrigin o;
            try { o = c.getOrigin(); } catch (Throwable t) { continue; }
            if (o.getKind() != ModOrigin.Kind.PATH) continue;
            for (java.nio.file.Path p : o.getPaths()) {
                File f = p.toFile().getAbsoluteFile();
                if (!f.isFile() || !f.getName().toLowerCase().endsWith(".jar") || !folder.equals(f.getParentFile()) || !seen.add(f)) continue;
                out.add(new Entry(id, c.getMetadata().getVersion().getFriendlyString(), c.getMetadata().getName(), f,
                        c.getMetadata().getEnvironment() == ModEnvironment.CLIENT));
            }
        }
        return out;
    }

    static List<File> plain() {
        List<File> out = new ArrayList<>();
        File[] fs = LocalServer.modsFolder().getAbsoluteFile().listFiles((d, n) -> n.toLowerCase().endsWith(".jar"));
        if (fs == null) return out;
        java.util.Arrays.sort(fs);
        Map<String, File> art = openhouse.ModShare.stamped(FabricLoader.getInstance().getGameDir().toFile());
        List<File> mods = new ArrayList<>(), maybe = new ArrayList<>();
        for (File f : fs) {
            if (!f.isFile() || art.containsKey(f.getAbsolutePath())) continue;
            try (ZipFile z = new ZipFile(f)) { (z.getEntry("fabric.mod.json") == null ? maybe : mods).add(f); }
            catch (IOException | RuntimeException e) {  }
        }

        List<java.util.Set<String>> keys = openhouse.ModShare.bridge_keys(mods);
        for (File f : maybe) if (!openhouse.ModShare.original_of(f, keys)) out.add(f);
        return out;
    }

    static String game_jars(File server_jar, List<Entry> all, File tmp) {
        StringBuilder sb = new StringBuilder(server_jar.getAbsolutePath());
        Set<File> mine = new HashSet<>();
        for (Entry e : all) mine.add(e.jar.getAbsoluteFile());
        for (ModContainer c : FabricLoader.getInstance().getAllMods()) {
            String id = c.getMetadata().getId();
            if (id.equals("openhouse") || BUILTIN.contains(id) || "builtin".equals(c.getMetadata().getType())) continue;
            try {
                ModOrigin o = c.getOrigin();
                if (o.getKind() == ModOrigin.Kind.NESTED) {
                    ModContainer par = FabricLoader.getInstance().getModContainer(o.getParentModId()).orElse(null);
                    if (par == null || par.getOrigin().getKind() != ModOrigin.Kind.PATH) continue;
                    String sub = o.getParentSubLocation();
                    for (java.nio.file.Path pp : par.getOrigin().getPaths()) {
                        File pf = pp.toFile();
                        if (!pf.isFile()) continue;
                        try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(pf)) {
                            java.util.zip.ZipEntry ze = z.getEntry(sub);
                            if (ze == null) continue;
                            File to = new File(tmp, new File(sub).getName());
                            try (java.io.InputStream in = z.getInputStream(ze)) { Files.copy(in, to.toPath(), StandardCopyOption.REPLACE_EXISTING); }
                            sb.append(File.pathSeparator).append(to.getAbsolutePath());
                        }
                    }
                    continue;
                }
                if (o.getKind() != ModOrigin.Kind.PATH) continue;
                for (java.nio.file.Path p : o.getPaths()) {
                    File f = p.toFile().getAbsoluteFile();
                    if (f.isFile() && f.getName().toLowerCase().endsWith(".jar") && !mine.contains(f) && !openhouse.ModShare.translated(f))
                        sb.append(File.pathSeparator).append(f.getAbsolutePath());
                }
            } catch (Throwable ignored) { }
        }
        return sb.toString();
    }

    static List<Entry> for_server_bta(List<Entry> all, File server_jar, String ver) {
        File run = PackRun.this_run();
        if (run == null || ver == null || !ver.startsWith("8") || "false".equals(System.getProperty("openhouse.sortMods"))) return all;
        Map<String, Entry> by_name = new LinkedHashMap<>();
        boolean any = false;
        for (Entry e : all) {
            if (e.clientOnly || e.id.equals("openhouse")) continue;
            by_name.put(e.jar.getName(), e);
            any |= new File(e.jar.getPath() + ".oh8").isFile();
        }
        if (!any) return all;
        File data = OpenHouseMod.dataDir(), in = new File(run, "server-vt-in"), opened = new File(run, "server-vt");
        OpenHousePreLaunch.deleteTree(in);
        OpenHousePreLaunch.deleteTree(opened);
        in.mkdirs(); opened.mkdirs();
        File self;
        try { self = new File(HostRun.class.getProtectionDomain().getCodeSource().getLocation().toURI()); }
        catch (Exception x) { OpenHouseMod.LOG.warn("older BTA mods: can't find OpenHouse's own jar ({}), the server gets the game's copies", x.toString()); return all; }
        List<String> cmd = new ArrayList<>();
        cmd.add(new File(new File(System.getProperty("java.home"), "bin"), "java").getAbsolutePath());
        cmd.add("-Xmx1G");
        cmd.add("-cp");
        StringBuilder cp = new StringBuilder(self.getAbsolutePath());
        for (File f : LocalServer.loaderClasspath()) if (f.getName().startsWith("asm")) cp.append(File.pathSeparator).append(f.getAbsolutePath());
        cmd.add(cp.toString());
        cmd.add("-Dopenhouse.dataDir=" + data.getAbsolutePath());
        cmd.add("openhouse.mod.HostRun");
        cmd.add(new File(new File(data, "server"), "mods-for-this-bta").getAbsolutePath());
        cmd.add(new File(data, "lib").getAbsolutePath());
        cmd.add(openhouse.Version.VERSION + " " + self.length() + " " + self.lastModified());
        File nested = new File(run, "server-vt-lib");
        OpenHousePreLaunch.deleteTree(nested);
        nested.mkdirs();
        cmd.add(game_jars(server_jar, all, nested));

        Map<File, Entry> from_of = new HashMap<>();
        try {
            for (Entry e : by_name.values()) {
                File o = new File(e.jar.getPath() + ".oh8"), j = e.jar;
                if (o.isFile()) {
                    j = new File(in, e.jar.getName());
                    Files.copy(o.toPath(), j.toPath(), StandardCopyOption.COPY_ATTRIBUTES);
                } else if (openhouse.ModShare.translated(e.jar)) continue;
                from_of.put(j.getAbsoluteFile(), e);
                cmd.add(j.getAbsolutePath());
            }
        } catch (IOException x) { OpenHouseMod.LOG.warn("older BTA mods: {}, the server gets the game's copies", x.toString()); return all; }
        Map<Entry, File> swap = new HashMap<>();
        Set<Entry> drop = new HashSet<>();
        List<File> also = new ArrayList<>(), sealed = new ArrayList<>();
        File from = null;
        try {
            Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
            try (java.io.BufferedReader r = new java.io.BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                for (String l; (l = r.readLine()) != null; ) {
                    if (l.startsWith("@from ")) from = new File(l.substring(6)).getAbsoluteFile();
                    else if (l.startsWith("@use ")) {
                        File u = new File(l.substring(5));
                        sealed.add(u);
                        Entry e = from == null ? null : from_of.get(from);
                        if (e != null) swap.put(e, u); else also.add(u);
                        from = null;
                    }
                    else if (l.startsWith("@drop ")) { Entry e = from_of.get(new File(l.substring(6)).getAbsoluteFile()); if (e != null) drop.add(e); }
                    else if (l.startsWith("@say ")) OpenHouseMod.LOG.info("Open to Friends: {}", l.substring(5).replace("mods/", ""));
                    else if (l.startsWith("@fail ")) OpenHouseMod.LOG.warn("older BTA mods couldn't be made for the server ({}), it gets the game's copies", l.substring(6));
                }
            }
            if (p.waitFor() != 0) return all;
        } catch (IOException x) {
            OpenHouseMod.LOG.warn("older BTA mods couldn't be made for the server ({}), it gets the game's copies", x.toString());
            return all;
        } catch (InterruptedException x) { Thread.currentThread().interrupt(); return all; }
        if (swap.isEmpty() && also.isEmpty() && drop.isEmpty()) return all;

        Map<File, File> plain = new HashMap<>();
        try {
            for (File s : sealed) {
                String n = s.getName();
                File to = new File(opened, n.endsWith(PackSeal.EXT) ? n.substring(0, n.length() - PackSeal.EXT.length()) : n);
                PackSeal.unseal(data, s, to);
                plain.put(s, to);
            }
        } catch (IOException x) { OpenHouseMod.LOG.warn("older BTA mods: {}, the server gets the game's copies", x.toString()); return all; }
        List<Entry> out = new ArrayList<>();
        for (Entry e : all) {
            if (drop.contains(e)) continue;
            File s = swap.get(e);
            if (s != null) { out.add(new Entry(e.id, e.version, e.name, plain.get(s), false)); continue; }

            if (!also.isEmpty() && !e.clientOnly && openhouse.ModShare.translated(e.jar) && !new File(e.jar.getPath() + ".oh8").isFile()) continue;
            out.add(e);
        }
        for (File s : also) {
            File f = plain.get(s);
            String[] iv = ServerCopy.id_version(f);
            if (iv != null) out.add(new Entry(iv[0], iv[1], iv[0], f, false));
        }
        OpenHouseMod.LOG.info("Open to Friends: {} older BTA mod(s) get copies made for the server", swap.size());
        return out;
    }

    static File memoryFile() {
        return new File(new File(OpenHouseMod.dataDir(), "server"), "client-side-mods.properties");
    }

    static Map<String, String> remembered() {
        Map<String, String> out = new LinkedHashMap<>();
        Properties p = new Properties();
        File f = memoryFile();
        if (f.isFile() && !ServerCopy.stale(f)) {
            try (InputStreamReader in = new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8)) { p.load(in); } catch (IOException ignored) { }
        }
        for (String k : p.stringPropertyNames()) out.put(k, p.getProperty(k));
        return out;
    }

    static void remember(Map<String, String> idToVersion) {
        Map<String, String> all = remembered();
        all.putAll(idToVersion);
        File f = memoryFile();
        f.getParentFile().mkdirs();
        try (OutputStreamWriter w = new OutputStreamWriter(new FileOutputStream(f), StandardCharsets.UTF_8)) {
            w.write("# Mods that stopped the Open to Friends server from starting. OpenHouse leaves them out of\n"
                    + "# it (they still run in the game). mod id = version; a newer version gets tried again.\n"
                    + "# Delete a line (or this file) to try a mod on the server again.\n" + ServerCopy.STAMP + openhouse.Version.VERSION + "\n");
            for (Map.Entry<String, String> e : all.entrySet()) w.write(e.getKey() + "=" + e.getValue() + "\n");
        } catch (IOException e) {
            OpenHouseMod.LOG.warn("can't save {}: {}", f, e.toString());
        }
    }

    static Map<String, String> serverCrashers(List<Entry> all) {
        Map<String, String> out = new LinkedHashMap<>();
        if (Boolean.getBoolean("openhouse.allServerMods")) return out;
        boolean trim = !"false".equals(System.getProperty("openhouse.trimMods"));
        ServerCopy.CACHE = new File(new File(OpenHouseMod.dataDir(), "server"), "server-copies-cache.txt");
        Map<String, Set<String>> learned = ServerCopy.learned(learnFile());
        for (Entry e : all) {
            if (e.clientOnly) continue;
            String why = ClientCode.serverCrasher(e.jar);

            ServerCopy.Plan p = trim ? ServerCopy.plan(e.jar, learned.get(e.id + "@" + e.version)) : null;
            if (p != null && (why == null || !p.mixins.isEmpty())) {
                e.plan = p;
                OpenHouseMod.LOG.info("{} goes to the Open to Friends server without what only players' games can run ({})", e.id, p.describe());
                continue;
            }
            if (why != null) out.put(e.id, why);
        }
        return out;
    }

    static File learnFile() { return new File(new File(OpenHouseMod.dataDir(), "server"), "server-copies.properties"); }

    static boolean learn(Entry e, Set<String> classes) {
        if ("false".equals(System.getProperty("openhouse.trimMods")) || !ServerCopy.learn(learnFile(), e.id, e.version, classes)) return false;
        e.plan = ServerCopy.plan(e.jar, ServerCopy.learned(learnFile()).get(e.id + "@" + e.version));
        return e.plan != null;
    }

    static void trim(Entry e, File to) throws IOException { ServerCopy.write(e.jar, e.plan, to); }

    static List<Entry> forServer(List<Entry> all, Map<String, String> skip, Map<String, String> crashers, List<Entry> leftOut) {
        List<Entry> in = new ArrayList<>();
        for (Entry e : all) {
            if (e.clientOnly) continue;

            if (!e.id.equals("openhouse") && (e.version.equals(skip.get(e.id)) || crashers.containsKey(e.id))) { leftOut.add(e); continue; }
            in.add(e);
        }
        return in;
    }

    static File sync(List<Entry> in, List<File> plain) throws IOException {
        File legacy = new File(new File(OpenHouseMod.dataDir(), "server"), "mods"), run = PackRun.this_run();
        if (run != null) drop_translated(legacy);
        return sync(in, plain, run != null ? new File(run, "server-mods") : legacy, run != null);
    }

    static void drop_translated(File dir) {
        File[] fs = dir.listFiles((d, n) -> n.toLowerCase().endsWith(".jar"));
        if (fs != null) for (File f : fs) if (openhouse.ModShare.translated(f)) f.delete();
    }

    static File sync(List<Entry> in, List<File> plain, File dir, boolean in_run) throws IOException {
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("can't create " + dir);
        Set<String> names = new HashSet<>();
        for (Entry e : in) {

            if (!in_run && openhouse.ModShare.translated(e.jar)) {
                OpenHouseMod.LOG.warn("{} is a translated copy outside a pack start, so it stays out of the server", e.jar.getName());
                continue;
            }
            File to = new File(dir, e.jar.getName());
            names.add(to.getName());
            if (e.plan != null) {

                try { trim(e, to); continue; }
                catch (IOException x) {

                    OpenHouseMod.LOG.warn("couldn't make {} without its client-only parts ({}), so it stays out of the server", e.jar.getName(), x.toString());
                    to.delete();
                    names.remove(to.getName());
                    continue;
                }
            }
            if (to.isFile() && to.length() == e.jar.length() && to.lastModified() == e.jar.lastModified()) continue;
            Files.copy(e.jar.toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
        }
        for (File f : plain) {
            File to = new File(dir, f.getName());
            if (!names.add(to.getName()) || (to.isFile() && to.length() == f.length() && to.lastModified() == f.lastModified())) continue;
            Files.copy(f.toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
        }
        File[] old = dir.listFiles();
        if (old != null) for (File f : old) if (f.isFile() && !names.contains(f.getName())) f.delete();
        return dir;
    }

    static Set<String> culprits(List<String> lines, List<Entry> in, Set<String> leftOutIds, Map<String, String> why) {
        return ModCrash.culprits(lines, jarsOf(in), leftOutIds, why);
    }

    static Map<String, List<File>> jarsOf(List<Entry> in) {
        Map<String, List<File>> out = new LinkedHashMap<>();
        for (Entry x : in) out.computeIfAbsent(x.id, k -> new ArrayList<>()).add(x.jar);
        return out;
    }

    static String crashMod(List<String> lines, List<Entry> in) {
        return ModCrash.crashMod(lines, jarsOf(in));
    }

    static Map<String, String> classIndex(List<Entry> in) {
        return ModCrash.classIndex(jarsOf(in));
    }
}
