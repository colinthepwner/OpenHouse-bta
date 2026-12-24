package openhouse.mod;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModOrigin;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class TwicePre {
    private TwicePre() { }

    static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("OpenHouse");

    static void run() throws Exception {

        Unpin.run();
        try { SortPre.run(); } catch (Throwable t) { LOG.info("couldn't sort mods/ by BTA version: {}", t.toString()); }
        if (!OpenHouseMod.PACK.isEmpty() || Boolean.getBoolean("openhouse.nodropin") || !openhouse.gate.Gate.copy().isEmpty() || "tried".equals(System.getProperty("openhouse.twice"))) return;
        String prop = System.getProperty("fabric.modsFolder", "");
        File mods = prop.isEmpty() ? new File(FabricLoader.getInstance().getGameDir().toFile(), "mods") : new File(prop);
        File[] f = mods.listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".jar"));
        if (f == null || f.length < 2) return;
        java.util.Arrays.sort(f);
        List<File> all = new ArrayList<>();
        for (File x : f) {
            String[] m = x.isFile() ? openhouse.vt.Twice.meta(x) : null;
            if (m != null && !openhouse.gate.Gate.ours(m[0])) all.add(x);
        }

        List<File> game = new ArrayList<>();
        boolean[] st = new boolean[3];
        Map<File, File> out = openhouse.vt.Twice.losers(all, x -> {
            try {
                Boolean was = DropIn.stray_was(x);
                if (was != null) return !was;
                if (!st[0]) {
                    st[0] = true;
                    ModContainer mc = FabricLoader.getInstance().getModContainer("minecraft").orElse(null);
                    if (mc != null) for (java.nio.file.Path p : mc.getOrigin().getPaths()) {
                        try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(p.toFile())) { if (z.getEntry("net/minecraft/client/Minecraft.class") != null) { game.add(p.toFile()); break; } }
                        catch (Exception notajar) { }
                    }
                    String gv = mc == null ? "" : mc.getMetadata().getVersion().getFriendlyString();
                    File srv = openhouse.Rtc.btaServerIfThere(new File(OpenHouseMod.dataDir(), "lib"), gv);
                    if (srv != null) game.add(srv); else st[1] = true;
                    openhouse.Bta.V v = openhouse.Bta.byName(gv);
                    st[2] = v != null && v.is8() && v.server_sha == null;
                    openhouse.vt.Live.copy("8");
                }

                if (game.isEmpty()) return true;
                boolean here = DropIn.why_old(x, game, st[1], st[2]) == null;
                DropIn.stray_put(x, !here);
                return here;
            } catch (Throwable t) {
                return true;
            }
        }, x -> false);
        if (out.isEmpty()) return;
        Set<File> running = new HashSet<>();
        for (ModContainer c : FabricLoader.getInstance().getAllMods()) {
            ModOrigin o = c.getOrigin();
            if (o.getKind() == ModOrigin.Kind.PATH) for (java.nio.file.Path p : o.getPaths()) running.add(p.toFile().getAbsoluteFile());
        }
        List<File> wrong = new ArrayList<>();
        for (File x : out.keySet()) if (running.contains(x.getAbsoluteFile())) wrong.add(x);
        if (wrong.isEmpty()) return;
        File self = openhouse.Rtc.self();
        if (!self.isFile()) return;
        File work = new File(OpenHouseMod.dataDir(), "openhouse-modswap.jar");
        work.getParentFile().mkdirs();
        Files.copy(self.toPath(), work.toPath(), StandardCopyOption.REPLACE_EXISTING);
        List<String> again = Relaunch.command(null, null);
        int at = again.indexOf("-cp");
        again.add(at < 0 ? 1 : at, "-Dopenhouse.twice=tried");
        List<String> cmd = new ArrayList<>(java.util.Arrays.asList(
                new File(new File(System.getProperty("java.home"), "bin"), "java").getAbsolutePath(), "-Xmx64m", "-Djava.awt.headless=true",
                "-cp", work.getAbsolutePath(), "openhouse.ModSwap",
                new File(OpenHouseMod.dataDir(), "update.log").getAbsolutePath(), new File(OpenHouseMod.dataDir(), "restart.log").getAbsolutePath(),
                new File(System.getProperty("user.dir")).getAbsolutePath(), new File(OpenHouseMod.dataDir(), "backups/mods").getAbsolutePath()));
        for (File x : wrong) {

            cmd.add(x.getAbsolutePath()); cmd.add("-");
            LOG.info("{} and {} are the same mod, and the game started the one for an older BTA (it goes by the number). Setting that one aside as {}.disabled and starting again on the other", x.getName(), out.get(x).getName(), x.getName());
        }
        cmd.add("--");
        cmd.addAll(again);
        new ProcessBuilder(cmd).redirectErrorStream(true).redirectOutput(new File(OpenHouseMod.dataDir(), "modswap.out")).start();
        SortPre.swapping = true;
        System.exit(0);
    }
}
