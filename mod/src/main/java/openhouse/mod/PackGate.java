package openhouse.mod;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import openhouse.rubeboot.Boot;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

public final class PackGate {
    private PackGate() { }

    static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("OpenHouse");

    public static void check(File jar) {
        if (jar == null) throw new IllegalStateException("A translated mod couldn't tell where it was loaded from.");
        Properties st = Boot.stamp(jar);
        if (st == null) return;
        File data = data();
        String why = why_not(jar, st, data, server());
        if (why == null) { passed(jar, data); return; }
        LOG.warn("{} can't run here: {}", jar.getName(), why);
        foreign(jar, data);
    }

    static boolean server() {
        try { return FabricLoader.getInstance().getEnvironmentType() != EnvType.CLIENT; } catch (Throwable t) { return false; }
    }

    static File data() {
        String d = System.getProperty("openhouse.dataDir", "");
        return d.isEmpty() ? new File(FabricLoader.getInstance().getGameDir().toFile(), "openhouse") : new File(d);
    }

    static String why_not(File jar, Properties st, File data, boolean server) {
        try {
            if (!PackSeal.install(data).equals(st.getProperty("install"))) return "it was translated by another OpenHouse install";
            if (!stamp_mac(data, st).equals(st.getProperty("mac"))) return "its stamp doesn't check out";
        } catch (IOException e) {
            return "openhouse/seal.key can't be read (" + e.getMessage() + ")";
        }
        File dir = jar.getAbsoluteFile().getParentFile();
        String par = System.getProperty("openhouse.parentPid", "");
        if (server) return !par.isEmpty() && server_ok(data, jar, par) ? null : "it isn't in a server a pack start of this game opened";
        String tok = System.getProperty("openhouse.run", "");
        if (tok.isEmpty()) return "this start of the game isn't one OpenHouse made for these mods";
        return is_run(data, dir, tok, ProcessHandle.current().pid()) ? null : "it isn't this start's copy";
    }

    static String stamp_mac(File data, Properties p) throws IOException { return PackSeal.stamp_mac(data, p); }

    static boolean is_run(File data, File dir, String tok, long pid) {
        try {
            File run = new File(data, PackRun.RUN).getCanonicalFile();
            if (dir == null || !run.equals(dir.getCanonicalFile().getParentFile())) return false;
            if (!proof_ok(data, dir, tok)) return false;

            File p = new File(dir, PackRun.PID);
            for (int i = 0; i < 50 && !p.isFile(); i++) Thread.sleep(100);
            return PackRun.pid_of(dir) == pid;
        } catch (IOException | InterruptedException e) {
            return false;
        }
    }

    static boolean proof_ok(File data, File dir, String tok) throws IOException {
        File f = new File(dir, PackRun.PROOF);
        if (!f.isFile()) return false;
        List<String> l = Files.readAllLines(f.toPath(), StandardCharsets.UTF_8);
        return l.size() >= 2 && (tok == null || l.get(0).equals(tok)) && l.get(1).equals(PackSeal.sign(data, "run", l.get(0)));
    }

    static boolean server_ok(File data, File jar, String par) {
        try {
            if (!jar.getCanonicalFile().toPath().startsWith(data.getCanonicalFile().toPath())) return false;
            long pp = Long.parseLong(par.trim());
            if (!ProcessHandle.of(pp).map(ProcessHandle::isAlive).orElse(false)) return false;

            java.nio.file.Path jp = jar.getCanonicalFile().toPath();
            File[] ds = new File(data, PackRun.RUN).listFiles(File::isDirectory);
            if (ds != null) for (File d : ds) if (PackRun.pid_of(d) == pp && jp.startsWith(d.getCanonicalFile().toPath()) && proof_ok(data, d, null)) return true;
        } catch (IOException | NumberFormatException e) { return false; }
        return false;
    }

    static void passed(File jar, File data) {
        if (System.getProperties().putIfAbsent("openhouse.run.passed", "1") != null || server()) return;
        File dir = jar.getAbsoluteFile().getParentFile();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> OpenHousePreLaunch.deleteTree(dir), "OpenHouse run dir"));
        Thread t = new Thread(() -> { try { PackRun.sweep(data); } catch (Throwable ignored) { } }, "OpenHouse run sweep");
        t.setDaemon(true);
        t.start();
    }

    static void foreign(File jar, File data) {
        boolean server = server();
        try {
            if (jar.getCanonicalFile().toPath().startsWith(new File(data, PackRun.RUN).getCanonicalFile().toPath()))
                throw new IllegalStateException(jar.getName() + " is OpenHouse's copy for another start of the game. Close every game window and start again.");
        } catch (IOException ignored) { }

        Map<File, Properties> bad = new LinkedHashMap<>();
        for (File f : Boot.stamped_in(jar.getAbsoluteFile().getParentFile())) {
            Properties s = Boot.stamp(f);
            if (s != null && why_not(f, s, data, server) != null) bad.put(f, s);
        }
        if (!bad.containsKey(jar.getAbsoluteFile())) bad.put(jar.getAbsoluteFile(), Boot.stamp(jar));
        List<String> lost = new ArrayList<>();
        if (!server) {
            File ov = other_versions();
            for (Map.Entry<File, Properties> e : bad.entrySet()) {
                Properties s = e.getValue();
                if (!"mod".equals(s.getProperty("kind"))) continue;
                String got = null;
                try { got = Orig.get(s, ov, data); } catch (Exception x) { LOG.warn("couldn't get the original of {}: {}", e.getKey().getName(), x.toString()); }
                if (got == null) lost.add(s.getProperty("file", e.getKey().getName()));
                else LOG.info("the original of {} is in {} now", e.getKey().getName(), got);
            }
        }
        List<File> stuck = Boot.disable(new ArrayList<>(bad.keySet()));
        StringBuilder say = new StringBuilder("These mods are translated copies that only run in the OpenHouse install that made them, so they were set aside (renamed to .disabled):");
        for (File f : bad.keySet()) say.append("\n  ").append(f.getName());
        if (server) say.append("\nPut the original mods in mods/ and start the server again.");
        else if (lost.isEmpty()) say.append("\nThe original mods are in mods/other-versions now. OpenHouse translates its own copies from those.");
        else { say.append("\nGet these original mods and put them in mods/other-versions:"); for (String l : lost) say.append("\n  ").append(l); }
        LOG.warn(say.toString());
        if (server) {
            if (!stuck.isEmpty()) { say.append("\nThese couldn't be renamed, do it by hand:"); for (File f : stuck) say.append("\n  ").append(f.getName()); }
            throw new IllegalStateException(say.toString());
        }
        List<String> cmd = Boot.relaunch_cmd();
        if (!lost.isEmpty() || cmd == null) Boot.tell(say + (cmd == null ? "\nStart the game again." : ""));
        try {
            if (!stuck.isEmpty()) Boot.after_exit(stuck, cmd == null ? new ArrayList<String>() : cmd);
            else if (cmd != null) Boot.start(cmd);
        } catch (IOException e) {
            StringBuilder b = new StringBuilder("These couldn't be renamed, do it by hand (to end in .disabled), then start the game again:");
            for (File f : stuck) b.append("\n  ").append(f.getName());
            Boot.tell(b.toString());
        }
        System.exit(0);
    }

    static File other_versions() {
        String home = System.getProperty("openhouse.home", ""), mf = System.getProperty("fabric.modsFolder", "");
        File mods = !home.isEmpty() ? new File(home) : !mf.isEmpty() ? new File(mf) : new File(FabricLoader.getInstance().getGameDir().toFile(), "mods");
        return new File(mods, "other-versions");
    }

    static final class Orig {
    static String get(Properties st, File ov, File data) throws IOException {
        String sha1 = st.getProperty("sha1", ""), sha256 = st.getProperty("sha256", ""), sha512 = st.getProperty("sha512", "");
        if (!sha1.matches("[0-9a-f]{40}")) return null;
        File[] have = ov.listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".jar"));
        if (have != null) for (File f : have) if (sha1.equals(DropGet.hex(DropGet.digest(Files.readAllBytes(f.toPath()), "SHA-1")))) return f.getName();
        String name = st.getProperty("file", "");
        if (!name.matches("[A-Za-z0-9._+()\\- ]{1,120}") || !name.toLowerCase(java.util.Locale.ROOT).endsWith(".jar")) name = sha1 + ".jar";
        File shelf = new File(new File(new File(data, "cache"), "mods"), sha256 + ".jar");
        if (sha256.matches("[0-9a-f]{64}") && shelf.isFile() && sha256.equals(openhouse.Rtc.sha256(shelf))) {
            ov.mkdirs();
            Files.copy(shelf.toPath(), new File(ov, name).toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            return name;
        }
        com.google.gson.JsonObject ver = DropGet.obj(DropGet.json(DropGet.API + "version_file/" + sha1 + "?algorithm=sha1"));
        if (ver == null || !ver.has("files") || !ver.get("files").isJsonArray()) return null;
        for (com.google.gson.JsonElement x : ver.getAsJsonArray("files")) {
            com.google.gson.JsonObject f = DropGet.obj(x);
            String url = DropGet.str(f, "url"), fn = DropGet.str(f, "filename");
            String h1 = DropGet.str(DropGet.obj(f == null ? null : f.get("hashes")), "sha1"), h512 = DropGet.str(DropGet.obj(f == null ? null : f.get("hashes")), "sha512");
            if (url == null || fn == null || !sha1.equalsIgnoreCase(h1) || !sha512.equalsIgnoreCase(h512) || !url.startsWith(DropGet.CDN) || !fn.matches("[A-Za-z0-9._+()\\- ]{1,120}")) continue;
            byte[] jar = DropGet.get(url, DropGet.JAR_MAX);
            if (jar == null || !sha512.equalsIgnoreCase(DropGet.hex(DropGet.digest(jar, "SHA-512")))) continue;
            ov.mkdirs();
            Files.write(new File(ov, fn).toPath(), jar);
            return fn;
        }
        return null;
    }
    }
}
