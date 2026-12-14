package openhouse.mod;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.world.save.LevelData;

public final class SoloGame {
    static final boolean PARKED = true;
    private SoloGame() { }

    static final String KEY = "background-server";
    private static String bypass;

    public static boolean wanted(Minecraft mc, String folder) { return wanted(mc, folder, false); }

    static boolean wanted(Minecraft mc, String folder, boolean fresh) {
        if (folder != null && folder.equals(bypass)) { bypass = null; return false; }
        try {

            if (PARKED && !Boolean.getBoolean("openhouse.solo.on")) return false;
            String how = OpenHouseMod.setting(KEY, "auto").toLowerCase();
            if (how.equals("off") || Boolean.getBoolean("openhouse.solo.off")) return false;

            if (!openhouse.gate.Gate.copy().isEmpty() || !LocalServer.supported() || LocalServer.ours()) return false;
            if (WorldGuard.visiting()) return false;
            File world = new File(new File(mc.getMinecraftDir(), "saves"), folder);
            LevelData ld = LevelData.fromWorldDir(world);

            if (!fresh && (ld == null || ld.getSaveVersion() != mc.getSaveFormat().getSaveVersion())) return false;

            if (openhouse.Rtc.btaServerIfThere(new File(OpenHouseMod.dataDir(), "lib"), LocalServer.gameVersion()) == null) {
                LocalServer.prefetch();
                return false;
            }
            if (pack().equals(skipped())) return false;
            if (how.equals("on") || Boolean.getBoolean("openhouse.solo.on")) return true;
            return roomy();
        } catch (Throwable t) {
            OpenHouseMod.LOG.warn("background server check failed, plain single player ({})", t.toString());
            return false;
        }
    }

    static boolean roomy() {
        int cores = Runtime.getRuntime().availableProcessors();
        long free = -1;
        try { free = ((com.sun.management.OperatingSystemMXBean) java.lang.management.ManagementFactory.getOperatingSystemMXBean()).getFreeMemorySize() >> 20; } catch (Throwable ignored) { }
        boolean ok = cores >= 4 && (free < 0 || free >= heap_mb() / 2 + 1024);
        OpenHouseMod.LOG.info("background server: {} cores, {} MB free -> {}", cores, free, ok ? "on" : "plain single player");
        return ok;
    }

    static int heap_mb() {
        long game = Runtime.getRuntime().maxMemory() >> 20;
        return (int) Math.max(1024, Math.min(4096, game * 3 / 4));
    }

    static boolean cheats(File world) {
        try { LevelData ld = LevelData.fromWorldDir(world); return ld != null && ld.getCheatsEnabled(); } catch (Throwable t) { return false; }
    }

    static File skip_file() { return new File(OpenHouseMod.dataDir(), "background-server-skip.txt"); }
    static String pack() {
        List<String> l = new ArrayList<>();
        for (ServerMods.Entry e : ServerMods.loaded()) l.add(e.id + "@" + e.version);
        Collections.sort(l);
        return String.join(",", l);
    }
    static String skipped() {
        try { return new String(Files.readAllBytes(skip_file().toPath()), StandardCharsets.UTF_8).split("\n", 2)[0].trim(); } catch (Exception e) { return ""; }
    }
    static void skip_pack(String why) {
        try { Files.write(skip_file().toPath(), (pack() + "\n" + why + "\n").getBytes(StandardCharsets.UTF_8)); } catch (Exception ignored) { }
    }

    public static void open(Minecraft mc, String folder) {
        mc.changeWorld(null);
        RegionFiles.release();
        WorldGuard.beforeOpen(mc, folder);
        OpenHouseMod.singlePlayerWorld = folder;
        LocalServer ls = LocalServer.start(mc, folder, true);
        ls.worldClosed();
        opening = new ScreenOpenToFriends(ls, false);
        mc.displayScreen(opening);
    }

    private static ScreenOpenToFriends opening;
    public static net.minecraft.client.gui.Screen keep_screen(Minecraft mc, net.minecraft.client.gui.Screen s) {
        ScreenOpenToFriends o = opening;
        if (o == null || s != null) return s;
        LocalServer ls = LocalServer.current();
        if (mc.currentWorld != null || o.handed_over() || ls == null || !ls.solo || !ls.up()) { opening = null; return s; }
        return o;
    }

    public static boolean held(Minecraft mc, String folder) {
        LocalServer ls = LocalServer.current();
        if (ls == null || !ls.solo || !ls.up() || folder == null || !folder.equals(ls.worldDir)) return false;
        OpenHouseMod.LOG.info("{} is already on the background server, not opening it twice", folder);
        if (opening != null && mc.currentWorld == null && mc.currentScreen != opening) mc.displayScreen(opening);
        return true;
    }

    public static void made(Minecraft mc) {
        try {
            if (mc.currentWorld == null || mc.currentWorld.isClientSide) return;
            String f = OpenHouseMod.folder_of(mc.currentWorld);
            if (f == null || !wanted(mc, f, true)) return;
            OpenHouseMod.LOG.info("new world {}: moving it to the background server", f);
            open(mc, f);
        } catch (Throwable t) {
            OpenHouseMod.LOG.warn("new world stays plain single player ({})", t.toString());
        }
    }

    static void plain(Minecraft mc, LocalServer ls) {
        Solo.port = 0;
        opening = null;
        bypass = ls.worldDir;
        OpenHouseMod.LOG.info("opening {} as plain single player ({})", ls.worldDir, ls.no_solo != null ? ls.no_solo : ls.detail);

        mc.displayScreen(null);
        mc.playerController = new net.minecraft.client.player.controller.PlayerControllerSP(mc);
        mc.startWorld(ls.worldDir);
        mc.displayScreen(null);
    }

    static void lost(Minecraft mc, LocalServer ls) {
        OpenHouseMod.LOG.warn("lost the background server for {} ({}), opening it as plain single player", ls.worldDir, ls.detail);
        openhouse.OhCrash.note("solo server lost: " + ls.state + " " + ls.detail);
        Solo.port = 0;
        ScreenOpenToFriends s = new ScreenOpenToFriends(ls, true);
        s.then_plain = true;
        if (ls.up()) ls.stop();
        mc.displayScreen(s);
    }

    private static boolean was_paused;
    private static int alive;
    static void tick(Minecraft mc) {
        LocalServer ls = LocalServer.current();
        if (ls == null || !ls.solo || ls.state != LocalServer.State.READY || !Solo.client()) { was_paused = false; return; }
        boolean p = mc.isGamePaused && mc.currentWorld != null;

        if (p && ++alive % 20 == 0 && mc.thePlayer instanceof net.minecraft.client.entity.player.PlayerLocalMultiplayer pm)
            try { pm.sendQueue.addToSendQueue(new net.minecraft.core.net.packet.PacketKeepAlive()); } catch (Throwable ignored) { }
        if (p == was_paused) return;
        was_paused = p;
        ls.console(Solo.CMD + " pause " + (p ? 1 : 0));
    }
}
