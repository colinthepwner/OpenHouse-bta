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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public final class ModMenuKeeper {
    private ModMenuKeeper() { }

    static final String BTA = "BnSCrq6A", BETA = "6v8kVRE3";
    static final String ID = "modmenu";
    static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("OpenHouse");
    static boolean again;

    static File state_file() { return new File(OpenHouseMod.dataDir(), "modmenu.properties"); }
    static Properties state() { return SortPre.load(state_file()); }

    static boolean here() {
        List<File> jars = new ArrayList<>();
        File mods = HalpLibeKeeper.mods();
        for (File d : new File[] { mods, new File(mods, DropIn.FOLDER) }) {
            File[] fs = d.listFiles();
            if (fs != null) for (File f : fs) {
                String n = f.getName().toLowerCase(java.util.Locale.ROOT);
                if (n.endsWith(".disabled") && n.contains(ID)) return true;
                if (n.endsWith(".jar") && f.isFile()) jars.add(f);
            }
        }
        return ModCrash.idsOf(jars).containsKey(ID);
    }

    static boolean dep_ok(JsonElement want, Version have) {
        if (want == null || have == null) return true;
        try {
            if (want.isJsonArray()) {
                for (JsonElement e : want.getAsJsonArray()) if (VersionPredicate.parse(e.getAsString()).test(have)) return true;
                return want.getAsJsonArray().size() == 0;
            }
            return VersionPredicate.parse(want.getAsString()).test(have);
        } catch (Exception e) { return false; }
    }
    static Version ver_of(String mod) { return FabricLoader.getInstance().getModContainer(mod).map(c -> c.getMetadata().getVersion()).orElse(null); }

    static boolean fits(byte[] jar) {
        try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(jar))) {
            for (ZipEntry e; (e = z.getNextEntry()) != null; ) {
                if (!e.getName().equals("fabric.mod.json")) continue;
                JsonObject m = JsonParser.parseString(new String(z.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
                if (!ID.equals(HalpLibeKeeper.str(m, "id"))) return false;
                JsonObject dep = m.getAsJsonObject("depends");
                if (dep == null) return true;
                for (String k : dep.keySet()) {
                    if (k.equals("java")) { if (!dep_ok(dep.get(k), Version.parse(String.valueOf(Runtime.version().feature())))) return false; continue; }

                    Version have = ver_of(k);
                    if (have == null || !dep_ok(dep.get(k), have)) return false;
                }
                return true;
            }
        } catch (Exception e) { return false; }
        return false;
    }

    static Object[] pick() throws IOException {
        boolean beta = HalpLibeKeeper.beta();
        JsonArray a = JsonParser.parseString(new String(HalpLibeKeeper.get("https://api.modrinth.com/v2/project/" + (beta ? BETA : BTA) + "/version", 1 << 20), StandardCharsets.UTF_8)).getAsJsonArray();
        int tries = 0;
        for (JsonElement e : a) {
            JsonObject v = e.getAsJsonObject();
            if (!"release".equals(HalpLibeKeeper.str(v, "version_type"))) continue;
            JsonArray fs = v.getAsJsonArray("files");
            if (fs == null || fs.size() == 0) continue;
            JsonObject f = fs.get(0).getAsJsonObject();
            for (JsonElement fe : fs) if (fe.getAsJsonObject().has("primary") && fe.getAsJsonObject().get("primary").getAsBoolean()) f = fe.getAsJsonObject();
            String ver = HalpLibeKeeper.str(v, "version_number"), url = HalpLibeKeeper.str(f, "url"), file = HalpLibeKeeper.str(f, "filename");
            if (ver == null || url == null || file == null || !file.endsWith(".jar") || file.contains("/") || file.contains("\\")) continue;
            if (++tries > 8) break;
            byte[] jar = HalpLibeKeeper.get(url, 8 << 20);
            String sha = f.has("hashes") ? HalpLibeKeeper.str(f.getAsJsonObject("hashes"), "sha512") : null;
            if (sha != null && !sha.equalsIgnoreCase(HalpLibeKeeper.sha512(jar))) { LOG.warn("Mod Menu {}: the download doesn't match Modrinth's hash, skipped", ver); continue; }
            if (!fits(jar)) continue;

            int n = beta ? 0 : HalpLibeKeeper.misfits(jar);
            if (n == 0) return new Object[] { ver, file, jar };
            LOG.info("Mod Menu {}: {} of its mixins don't fit this game, looking further back", ver, n);
        }
        return null;
    }

    static void took_back(Properties st, String game) {
        String put = st.getProperty("put");
        if (put == null || HalpLibeKeeper.beta() || (put + "|" + game).equals(st.getProperty("fits"))) return;
        File[] fs = HalpLibeKeeper.mods().listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".jar"));
        List<File> ours = fs == null ? null : ModCrash.idsOf(java.util.Arrays.asList(fs)).get(ID);
        File bad = null;
        if (ours != null) for (File f : ours) try {
            byte[] jar = Files.readAllBytes(f.toPath());
            if (!put.equals(ver_in(jar))) continue;
            if (HalpLibeKeeper.misfits(jar) == 0) { st.setProperty("fits", put + "|" + game); st.remove("next"); SortPre.save(state_file(), st); return; }
            bad = f;
            break;
        } catch (Exception e) { LOG.info("couldn't look at {} again: {}", f.getName(), e.toString()); }
        if (bad == null) {

            String nx = st.getProperty("next");
            if (nx == null) return;
            st.remove("next");
            if (nx.equals("") || nx.equals("?")) st.remove("put"); else st.setProperty("put", nx);
            if (nx.equals("")) st.setProperty("none", game);
            SortPre.save(state_file(), st);
            return;
        }
        LOG.info("the Mod Menu {} OpenHouse put in doesn't fit this game after all: it goes out again (openhouse/backups/modmenu)", put);
        try { swap_out(bad, st); } catch (Throwable t) { LOG.info("couldn't take it out: {}", t.toString()); }
    }

    static void swap_out(File bad, Properties st) throws Exception {
        File self = openhouse.Rtc.self();
        if (!self.isFile()) return;
        Object[] got = null; String nx = "";
        try { got = pick(); } catch (Exception e) { nx = "?"; LOG.info("couldn't look for a Mod Menu that fits: {}", e.toString()); }
        String neu = "out";
        if (got != null) {
            File n = new File(OpenHouseMod.dataDir(), "modmenu-next/" + got[1]);
            n.getParentFile().mkdirs();
            Files.write(n.toPath(), (byte[]) got[2]);
            neu = n.getAbsolutePath(); nx = (String) got[0];
        }
        st.setProperty("next", nx);
        SortPre.save(state_file(), st);
        File work = new File(OpenHouseMod.dataDir(), "openhouse-modswap.jar");
        Files.copy(self.toPath(), work.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        List<String> game = Relaunch.command(null, null);
        int at = game.indexOf("-cp");
        game.add(at < 0 ? 1 : at, "-Dopenhouse.modmenu=tried");
        List<String> cmd = new ArrayList<>(java.util.Arrays.asList(
                new File(new File(System.getProperty("java.home"), "bin"), "java").getAbsolutePath(), "-Xmx64m", "-Djava.awt.headless=true",
                "-cp", work.getAbsolutePath(), "openhouse.ModSwap",
                new File(OpenHouseMod.dataDir(), "update.log").getAbsolutePath(), new File(OpenHouseMod.dataDir(), "restart.log").getAbsolutePath(),
                new File(System.getProperty("user.dir")).getAbsolutePath(), new File(OpenHouseMod.dataDir(), "backups/modmenu").getAbsolutePath(),
                bad.getAbsolutePath(), neu, "--"));
        cmd.addAll(game);
        new ProcessBuilder(cmd).redirectErrorStream(true).redirectOutput(new File(OpenHouseMod.dataDir(), "modswap.out")).start();
        SortPre.swapping = true;
        System.exit(0);
    }

    static String ver_in(byte[] jar) {
        try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(jar))) {
            for (ZipEntry e; (e = z.getNextEntry()) != null; ) {
                if (!e.getName().equals("fabric.mod.json")) continue;
                JsonObject m = JsonParser.parseString(new String(z.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
                return ID.equals(HalpLibeKeeper.str(m, "id")) ? HalpLibeKeeper.str(m, "version") : null;
            }
        } catch (Exception ignored) { }
        return null;
    }

    static void ensure() {
        String sw = System.getProperty("openhouse.modmenu", "");
        if (sw.equals("off") || sw.equals("tried") || !OpenHouseMod.PACK.isEmpty()) return;

        if (FabricLoader.getInstance().isDevelopmentEnvironment() && !sw.equals("on")) return;
        Properties st = state();
        String game = HalpLibeKeeper.bta() + "|" + openhouse.Version.VERSION;
        took_back(st, game);
        if (FabricLoader.getInstance().isModLoaded(ID) || here()) return;
        if (st.getProperty("put") != null) return;
        if (game.equals(st.getProperty("none"))) return;

        Thread th = new Thread(() -> put_in(st, game), "OpenHouse Mod Menu");
        th.setDaemon(true);
        th.start();
        try { th.join(st.getProperty("slow") == null ? WAIT : 1); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        if (!th.isAlive()) return;
        late = true;
        st.setProperty("slow", "1");
        SortPre.save(state_file(), st);
        LOG.info("Mod Menu is taking a while to download, starting without it");
    }
    static final long WAIT = Long.getLong("openhouse.modmenuwait", 8000);
    private static volatile boolean late;
    private static void put_in(Properties st, String game) {
        try {
            Object[] got = pick();
            if (got == null) {
                st.setProperty("none", game);
                SortPre.save(state_file(), st);
                LOG.info("no Mod Menu made for this game found to put in");
                return;
            }
            File mods = HalpLibeKeeper.mods(), dst = new File(mods, (String) got[1]), tmp = new File(mods, got[1] + ".part");
            Files.write(tmp.toPath(), (byte[]) got[2]);
            Files.move(tmp.toPath(), dst.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            st.setProperty("put", (String) got[0]);
            st.remove("slow");
            SortPre.save(state_file(), st);
            LOG.info("put Mod Menu {} in (the mod list: how each of your mods is doing shows there)", got[0]);

            again = !late && !HalpLibeKeeper.beta();
        } catch (Throwable t) {
            st.setProperty("slow", "1");
            SortPre.save(state_file(), st);
            LOG.info("couldn't put Mod Menu in this time: {}", t.toString());
        }
    }

    static void after() {
        if (!again) return;
        again = false;
        try {
            List<String> cmd = Relaunch.command(null, null);
            cmd.add(cmd.indexOf("-cp"), "-Dopenhouse.modmenu=tried");
            new ProcessBuilder(cmd).directory(new File(System.getProperty("user.dir"))).redirectErrorStream(true)
                    .redirectOutput(new File(OpenHouseMod.dataDir(), "restart.log")).start();
            SortPre.swapping = true;
            System.exit(0);
        } catch (IOException e) { LOG.info("couldn't start the game again with Mod Menu: it's in from the next start ({})", e.toString()); }
    }
}
