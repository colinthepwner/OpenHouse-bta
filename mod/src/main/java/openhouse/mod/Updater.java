package openhouse.mod;

import openhouse.Rtc;
import openhouse.Update;
import openhouse.Version;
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
                restage(jar, r.version);
                bg = Bg.READY;
            } catch (Exception e) {
                OpenHouseMod.LOG.info("couldn't update OpenHouse in the background: {}", e.toString());
                bg = Bg.FAILED;
            }
        }, "openhouse update");
        t.setDaemon(true);
        t.start();
    }

    static volatile String staged;
    public static volatile boolean silent;

    static volatile boolean watching;
    static void watch() {
        if (watching) return;
        watching = true;
        Update.state_dir = OpenHouseMod.dataDir();
        if (UpdateBeforeLoad.downgraded || !openhouse.OhCrash.auto_update(OpenHouseMod.gameDir())) return;
        Update.watch("openhouse update watch", () -> { String s = staged; return s != null && Version.compare(s, Version.VERSION) > 0 ? s : Version.VERSION; },
                Updater::look, e -> OpenHouseMod.LOG.info("couldn't look for an OpenHouse update: {}", e));
    }

    static void look() throws Exception {
        if (bg == Bg.DOWNLOADING) return;
        Update.busy = true;
        try { look_now(); } finally { Update.busy = false; }
    }
    static void look_now() throws Exception {
        for (Update.Release r : Update.mod_all(gameVersion())) {
            String s = staged;
            if (s != null && Version.compare(r.version, s) <= 0) return;
            File jar = download(r, null);
            String why = UpdateBeforeLoad.fits(jar);
            if (why != null) { OpenHouseMod.LOG.info("OpenHouse {} isn't for this BTA ({}): looking at the one before it", r.version, why); jar.delete(); continue; }
            restage(jar, r.version);
            silent = true;
            quiet = r;
            bg = Bg.READY;
            UpdateBeforeLoad.remember_latest(r.version);
            OpenHouseMod.LOG.info("OpenHouse {} came out while playing: downloaded, it goes in when BTA quits", r.version);
            return;
        }
    }

    static synchronized void restage(File jar, String version) throws IOException {
        try { install(jar, null, false); }
        catch (IOException e) { staged = null; throw e; }
        staged = version;
    }

    public static File download(Update.Release r, Update.Progress p) throws IOException {
        return Update.download(r, new File(OpenHouseMod.dataDir(), "update"), p);
    }

    @SuppressWarnings("unused") private static Process swap;

    public static void install(File newJar, String autojoin) throws IOException { install(newJar, autojoin, true); }

    static volatile File splash_up;
    static boolean desk() {
        String os = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT);
        return os.contains("win") || os.contains("linux") && (System.getenv("DISPLAY") != null || System.getenv("WAYLAND_DISPLAY") != null);
    }

    public static synchronized void install(File newJar, String autojoin, boolean restart) throws IOException {
        File self = Rtc.self();

        Process old = swap;
        if (old != null && old.isAlive()) {
            old.destroy();
            try { old.waitFor(5, java.util.concurrent.TimeUnit.SECONDS); } catch (InterruptedException ignored) { }
        }
        if (!self.isFile()) throw new IOException("this game isn't running OpenHouse from a jar (development run)");

        List<String> folders = new ArrayList<>();
        folders.add(self.getParentFile().getAbsolutePath());
        String home = System.getProperty("openhouse.home");
        File homeDir = home != null && !home.isEmpty() ? new File(home) : new File(FabricLoader.getInstance().getGameDir().toFile(), "mods");
        if (!homeDir.getAbsoluteFile().equals(self.getParentFile().getAbsoluteFile())) folders.add(homeDir.getAbsolutePath());

        List<String> jvm = null, cp = null;
        splash_up = null;
        if (restart && desk()) try {
            File d = new File(OpenHouseMod.dataDir(), "handoff");
            d.mkdirs();
            File h = new File(d, Long.toString(System.nanoTime(), 36) + ".txt");
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("openhouse-(\\d+(?:\\.\\d+)+)").matcher(newJar.getName());
            jvm = new ArrayList<>(java.util.Arrays.asList("-Djava.awt.headless=false", "-Xmx192m", "-Dopenhouse.swap.splash=" + h.getAbsolutePath(), "-Dopenhouse.swap.ver=" + (m.find() ? m.group(1) : "")));
            cp = new ArrayList<>(java.util.Collections.singletonList(DropIn.game_jar().getAbsolutePath()));

            try { String pl = Plink.handover(); if (!pl.isEmpty()) jvm.add("-Dopenhouse.plink=" + pl); } catch (Throwable ignored) { }
            if (openhouse.gate.Face.rube()) jvm.add("-Dopenhouse.face=rube");
            splash_up = new File(h.getPath() + ".up");
        } catch (Throwable t) { jvm = null; cp = null; }
        swap = Update.startSwap(self, newJar, OpenHouseMod.dataDir(), folders, restart ? Relaunch.command(null, autojoin) : new ArrayList<>(),
                new File(System.getProperty("user.dir")), jvm, cp);
        OpenHouseMod.LOG.info("updating OpenHouse to {} - {}", newJar.getName(), restart ? "restarting" : "it goes in when the game quits");
    }
}
