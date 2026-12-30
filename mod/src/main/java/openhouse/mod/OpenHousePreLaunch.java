package openhouse.mod;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

public final class OpenHousePreLaunch implements PreLaunchEntrypoint {

    static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("OpenHouse");

    private static volatile java.nio.file.Path configRoot;
    private static boolean unpacked;

    public static synchronized java.nio.file.Path configRoot() {
        if (!unpacked) {
            unpacked = true;
            try { roomConfigs(); } catch (Exception e) { LOG.warn("couldn't unpack the host's mod settings: {}", e.toString()); }
        }
        return configRoot;
    }

    static void roomConfigs() throws Exception {
        String pack = System.getProperty("openhouse.pack", "");
        String modsFolder = System.getProperty("fabric.modsFolder", "");
        File numbers = new File(System.getProperty("openhouse.numbers", ""));
        if (new File(numbers, "config").isDirectory()) { use(numbers); return; }
        if (pack.isEmpty() || modsFolder.isEmpty()) return;
        File packDir = new File(modsFolder);
        File zip = new File(packDir, "share-config.zip");
        if (!zip.isFile()) return;
        File cfg = new File(packDir, "config");
        deleteTree(cfg);
        unzip(zip, cfg);
        use(packDir);
    }

    static void use(File dir) throws Exception {
        File cfg = new File(dir, "config");
        Object loader = Class.forName("net.fabricmc.loader.impl.FabricLoaderImpl").getField("INSTANCE").get(null);
        Field f = loader.getClass().getDeclaredField("configDir");
        f.setAccessible(true);
        f.set(loader, cfg.toPath());
        configRoot = dir.toPath();
        LOG.info("using the host's mod settings ({})", cfg);
    }

    static void older_copies() throws Exception {

        if (!System.getProperty("openhouse.pack", "").isEmpty()) return;
        net.fabricmc.loader.api.ModContainer me = FabricLoader.getInstance().getModContainer(OpenHouseMod.MOD_ID).orElse(null);
        if (me == null) return;
        java.util.Set<java.nio.file.Path> mine = new java.util.HashSet<>();
        for (java.nio.file.Path p : me.getOrigin().getPaths()) mine.add(p.toAbsolutePath().normalize());
        File mods = new File(FabricLoader.getInstance().getGameDir().toFile(), "mods");
        File[] jars = mods.listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".jar"));
        if (jars == null) return;
        for (File j : jars) {
            if (mine.contains(j.toPath().toAbsolutePath().normalize())) continue;
            String id;
            try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(j)) {
                java.util.zip.ZipEntry e = z.getEntry("fabric.mod.json");
                if (e == null) continue;
                String js = new String(z.getInputStream(e).readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"id\"\\s*:\\s*\"([^\"]+)\"").matcher(js);
                id = m.find() ? m.group(1) : null;
            } catch (Exception e) { continue; }

            if (!OpenHouseMod.MOD_ID.equals(id) && !"rube".equals(id)) continue;
            File off = new File(j.getPath() + ".disabled");
            if (off.exists()) off.delete();
            if (j.renameTo(off)) LOG.info("another OpenHouse or RUBE jar was in mods/ ({}): this one runs, that one is now {}", j.getName(), off.getName());
            else if (later_off(j, off)) LOG.info("{} is open in this game (a RUBE jar gets loaded beside us and stands down): set aside once the game closes", j.getName());
            else LOG.warn("another OpenHouse jar is in mods/ ({}) and couldn't be set aside: take it out by hand", j.getName());
        }
    }

    static boolean later_off(File j, File off) {
        if (!System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("win")) return false;
        try {
            File bat = new File(System.getProperty("java.io.tmpdir"), "oh-setaside-" + Math.abs(j.getName().hashCode()) + ".cmd");
            String a = j.getAbsolutePath(), b = off.getName();
            if (a.contains("%") || a.contains("\"") || b.contains("%")) return false;
            String crlf = "\r\n";
            String pid = java.lang.management.ManagementFactory.getRuntimeMXBean().getName().split("@")[0];
            java.nio.file.Files.writeString(bat.toPath(), "@echo off" + crlf
                + ":wait" + crlf
                + "%SystemRoot%\\System32\\PING.EXE -n 4 127.0.0.1 >nul" + crlf
                + "%SystemRoot%\\System32\\tasklist.exe /fi \"PID eq " + pid + "\" /nh | %SystemRoot%\\System32\\findstr.exe /c:\" " + pid + " \" >nul && goto wait" + crlf
                + "if exist \"" + a + "\" ren \"" + a + "\" \"" + b + "\"" + crlf
                + "del \"%~f0\"" + crlf);
            new ProcessBuilder("cmd", "/c", bat.getAbsolutePath()).redirectErrorStream(true)
                .redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
            return true;
        } catch (Exception e) { return false; }
    }

    @Override
    public void onPreLaunch() {

        if (FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT)
            try {
                Handoff.say("gui.openhouse.handoff.mods");

                if (!Handoff.FILE.isEmpty() || !OpenHouseMod.PACK.isEmpty()) Handoff.watch_start();
                if (!OpenHouseMod.PACK.isEmpty()) Sampler.start();
            } catch (Throwable ignored) { }

        try {
            if (FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT) CrashReports.install();

            if (FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT && OpenHouseMod.PACK.isEmpty() && !openhouse.gate.Gate.rube()) openhouse.NetCheck.startInBackground();
        } catch (Throwable t) { LOG.warn("crash reports are off: {}", t.toString()); }

        if (FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT)
            try { older_copies(); } catch (Throwable t) { LOG.warn("couldn't look for older OpenHouse jars: {}", t.toString()); }

        try { int n = DepRelax.run(); if (n > 0) LOG.info("{} mod(s) made for this BTA will also load on its next releases (config/fabric_loader_dependencies.json)", n); }
        catch (Throwable t) { LOG.warn("couldn't relax mods' BTA version pins: {}", t.toString()); }

        if (FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT && OpenHouseMod.PACK.isEmpty())
            try { ModUpdate.prefetch(); } catch (Throwable t) { LOG.warn("couldn't start the mod update check: {}", t.toString()); }
        Took.lap("loader");

        if (FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT && OpenHouseMod.PACK.isEmpty() && !openhouse.gate.Gate.rube())
            try { UpdateBeforeLoad.run(); } catch (Throwable t) { LOG.warn("couldn't look at updates before loading: {}", t.toString()); }
        Took.lap("update look");

        if (FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT && OpenHouseMod.PACK.isEmpty())
            try { ModUpdate.run(); } catch (Throwable t) { LOG.warn("couldn't look at mod updates before loading: {}", t.toString()); }
        Took.lap("mod updates");

        if (FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT && OpenHouseMod.PACK.isEmpty())
            try { ModMenuKeeper.ensure(); } catch (Throwable t) { LOG.warn("couldn't check for Mod Menu: {}", t.toString()); }
        Took.lap("mod menu");

        if (FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT && OpenHouseMod.PACK.isEmpty())
            try { HalpLibeKeeper.ensure(); } catch (Throwable t) { LOG.warn("couldn't check for HalpLibe: {}", t.toString()); }
        Took.lap("halplibe");

        if (FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT)
            try { PackRun.at_start(); } catch (Throwable t) { LOG.info("couldn't tidy the last pack start: {}", t.toString()); }
        if (FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT)
            try { TwicePre.run(); } catch (Throwable t) { LOG.info("couldn't look for a mod that's there twice: {}", t.toString()); }
        Took.lap("twice check");

        if (FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT && OpenHouseMod.PACK.isEmpty())
            try { DropEarly.run(); } catch (Throwable t) { LOG.info("couldn't get mods/other-versions ready before loading: {}", t.toString()); }
        Took.lap("other-versions");
        if (FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT && OpenHouseMod.PACK.isEmpty())
            try { ModMenuKeeper.after(); } catch (Throwable t) { LOG.info("couldn't start again with Mod Menu: {}", t.toString()); }
        Took.say("start steps");
        try {
            run();
        } catch (Throwable t) {
            LOG.warn("couldn't set up the room's configs / id table: {}", t.toString());
        }
    }

    static void run() throws Exception {
        File game = FabricLoader.getInstance().getGameDir().toFile();
        File data = new File(game, OpenHouseMod.MOD_ID);
        File table = new File(game, "uselessNumericalInstance.dat");
        File mine = new File(data, "uselessNumericalInstance.dat.mine");
        File noneMarker = new File(data, "uselessNumericalInstance.dat.none");
        String pack = System.getProperty("openhouse.pack", "");
        String modsFolder = System.getProperty("fabric.modsFolder", "");
        if (!pack.isEmpty() && !modsFolder.isEmpty()) {
            File packDir = new File(modsFolder);
            configRoot();
            File hostTable = new File(packDir, "share-uselessnumerical.dat");
            if (hostTable.isFile()) {
                data.mkdirs();
                if (!mine.exists() && !noneMarker.exists()) {
                    if (table.isFile()) Files.copy(table.toPath(), mine.toPath(), StandardCopyOption.REPLACE_EXISTING);
                    else noneMarker.createNewFile();
                }
                Files.copy(hostTable.toPath(), table.toPath(), StandardCopyOption.REPLACE_EXISTING);
                LOG.info("using the host's id table for UselessNumerical");
            }
        } else if (mine.isFile() || noneMarker.exists()) {
            if (mine.isFile()) Files.move(mine.toPath(), table.toPath(), StandardCopyOption.REPLACE_EXISTING);
            else table.delete();
            noneMarker.delete();
            LOG.info("put this game's own UselessNumerical id table back");
        }
    }

    static void unzip(File zip, File to) throws IOException {
        java.nio.file.Path root = to.toPath().toAbsolutePath().normalize();
        long total = 0;
        int files = 0;
        try (ZipInputStream in = new ZipInputStream(new FileInputStream(zip))) {
            ZipEntry e;
            while ((e = in.getNextEntry()) != null) {
                java.nio.file.Path out = root.resolve(e.getName()).normalize();
                if (!out.startsWith(root)) continue;
                if (e.isDirectory()) { Files.createDirectories(out); continue; }
                Files.createDirectories(out.getParent());

                if (++files > 20000) throw new IOException("the host's settings have too many files");
                try (java.io.OutputStream o = Files.newOutputStream(out)) {
                    byte[] buf = new byte[16384];
                    for (int n; (n = in.read(buf)) > 0; ) {
                        if ((total += n) > (200L << 20)) throw new IOException("the host's settings unpack to more than 200 MB");
                        o.write(buf, 0, n);
                    }
                }
            }
        }
    }

    static void deleteTree(File f) {
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) deleteTree(k);
        f.delete();
    }
}
