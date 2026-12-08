package openhouse.mod;

import openhouse.Rtc;
import openhouse.Update;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

public final class Updater {
    private Updater() { }

    static final Update.Release NONE = new Update.Release(null, null, null, null, 0);
    static volatile Update.Release latest;

    public static volatile Update.Release quiet;
    private static volatile boolean started;

    static void checkInBackground() {
        if (started) return;
        started = true;
        Update.state_dir = OpenHouseMod.dataDir();
        Thread t = new Thread(() -> {
            try {

                Update.Release[] rs = Update.mod_check(gameVersion());
                quiet = rs[0] != null && rs[0].newer() ? rs[0] : rs[1] != null && rs[1].newer() ? rs[1] : null;
                if (quiet != null) UpdateBeforeLoad.remember_latest(quiet.version);
                latest = rs[0] == null ? NONE : rs[0];
            } catch (Exception e) {
                OpenHouseMod.LOG.info("couldn't check for an OpenHouse update: {}", e.toString());
                latest = NONE;
            }
        }, "openhouse update check");
        t.setDaemon(true);
        t.start();
    }

    public static String gameVersion() {
        return Update.gameVersion(FabricLoader.getInstance().getModContainer(OpenHouseMod.MOD_ID)
                .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse(""));
    }

    public static Update.Release check() throws IOException {
        Update.state_dir = OpenHouseMod.dataDir();
        return Update.latestMod(gameVersion());
    }

    public enum Bg { IDLE, DOWNLOADING, READY, FAILED }
    public static volatile Bg bg = Bg.IDLE;
    public static volatile int bg_pct;
    public static void updateOnQuit() {
        Update.Release r = quiet;
        if (r == null || bg == Bg.DOWNLOADING || bg == Bg.READY) return;
        bg = Bg.DOWNLOADING; bg_pct = 0;
        Thread t = new Thread(() -> {
            try {
                File jar = download(r, (d, n) -> { if (n > 0) bg_pct = (int) (d * 100 / n); });
                install(jar, null, false);
                bg = Bg.READY;
            } catch (Exception e) {
                OpenHouseMod.LOG.info("couldn't update OpenHouse in the background: {}", e.toString());
                bg = Bg.FAILED;
            }
        }, "openhouse update");
        t.setDaemon(true);
        t.start();
    }

    public static File download(Update.Release r, Update.Progress p) throws IOException {
        return Update.download(r, new File(OpenHouseMod.dataDir(), "update"), p);
    }

    @SuppressWarnings("unused") private static Process swap;

    public static void install(File newJar, String autojoin) throws IOException { install(newJar, autojoin, true); }

    public static void install(File newJar, String autojoin, boolean restart) throws IOException {
        File self = Rtc.self();
        if (!self.isFile()) throw new IOException("this game isn't running OpenHouse from a jar (development run)");

        List<String> folders = new ArrayList<>();
        folders.add(self.getParentFile().getAbsolutePath());
        String home = System.getProperty("openhouse.home");
        File homeDir = home != null && !home.isEmpty() ? new File(home) : new File(FabricLoader.getInstance().getGameDir().toFile(), "mods");
        if (!homeDir.getAbsoluteFile().equals(self.getParentFile().getAbsoluteFile())) folders.add(homeDir.getAbsolutePath());
        swap = Update.startSwap(self, newJar, OpenHouseMod.dataDir(), folders, restart ? Relaunch.command(null, autojoin) : new ArrayList<>(),
                new File(System.getProperty("user.dir")));
        OpenHouseMod.LOG.info("updating OpenHouse to {} - {}", newJar.getName(), restart ? "restarting" : "it goes in when the game quits");
    }
}
