package openhouse.mod;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.PlayerLocalMultiplayer;
import net.minecraft.core.net.PlayerProfile;
import net.minecraft.core.sound.SoundCategory;

public final class Chime {
    private Chime() { }

    static final Map<String, float[][]> CHIMES = new HashMap<>();
    static final List<String> INST = new ArrayList<>();
    static final List<String> ORDER = new ArrayList<>();

    static final List<double[]> due = new ArrayList<>();
    static volatile boolean on = !"false".equals(OpenHouseMod.setting("chimes", "true"));

    static {
        try (InputStream in = Chime.class.getResourceAsStream("/assets/openhouse/chimes.txt")) {
            if (in != null) {
                BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                for (String l; (l = r.readLine()) != null; ) {
                    l = l.trim();
                    if (l.isEmpty() || l.startsWith("#") || !l.contains("=")) continue;
                    String name = l.substring(0, l.indexOf('=')).trim();
                    List<float[]> notes = new ArrayList<>();
                    for (String n : l.substring(l.indexOf('=') + 1).split(";")) {
                        String[] p = n.trim().split("\\s+");
                        if (p.length != 4) continue;
                        int i = INST.indexOf(p[2]);
                        if (i < 0) { INST.add(p[2]); i = INST.size() - 1; }
                        notes.add(new float[] { Float.parseFloat(p[0]), Float.parseFloat(p[1]), i, Float.parseFloat(p[3]) / 100f });
                    }
                    CHIMES.put(name, notes.toArray(new float[0][]));
                    ORDER.add(name);
                }
            }
        } catch (Exception e) { OpenHouseMod.LOG.info("couldn't read OpenHouse's sounds: {}", e.toString()); }
    }

    public static boolean is_on() { return on; }
    public static void set(boolean v) { on = v; OpenHouseMod.put_setting("chimes", String.valueOf(v)); }

    public static void play(String name) { play(name, 0); }

    static void play(String name, long later) {
        float[][] c = CHIMES.get(name);
        if (c == null || !on) return;
        if (System.getenv("OPENHOUSE_TEST_CHIME") != null) OpenHouseMod.LOG.info("[chime] {}", name);
        long now = System.currentTimeMillis() + later;

        synchronized (due) { for (float[] n : c) due.add(new double[] { (double) now + n[0], n[1], n[2], n[3] }); }
    }

    public static void demo() {
        synchronized (due) { due.clear(); }
        int i = 0;
        for (String n : ORDER) if (!n.equals("sounds_on")) play(n, 1000L * i++);
    }

    public static void frame(Minecraft mc) {
        try { watch(mc); } catch (Throwable ignored) { }
        if (due.isEmpty() || mc.sndManager == null) return;
        long now = System.currentTimeMillis();
        List<double[]> go = new ArrayList<>();
        synchronized (due) { for (int i = due.size() - 1; i >= 0; i--) if (due.get(i)[0] <= now) go.add(due.remove(i)); }
        for (double[] n : go) {
            try { mc.sndManager.playSound("note." + INST.get((int) n[2]), SoundCategory.GUI_SOUNDS, (float) n[3], (float) Math.pow(2.0, n[1] / 12.0)); } catch (Throwable ignored) { }
        }
    }

    private static boolean was_mp, was_failed_screen, was_ask, update_said, ready_said;
    private static long mp_since;
    private static Set<String> others;
    private static LocalServer.State ls_was;

    static void watch(Minecraft mc) {
        long now = System.currentTimeMillis();
        boolean mp = mc.currentWorld != null && mc.isMultiplayerWorld() && mc.thePlayer instanceof PlayerLocalMultiplayer;

        if (mp && !was_mp) { mp_since = now; others = null; if (!LocalServer.hosting()) play("connected"); }

        if (mp && now - mp_since > 3000) {
            Set<String> s = new HashSet<>();
            String me = mc.thePlayer.username;
            for (PlayerProfile p : ((PlayerLocalMultiplayer) mc.thePlayer).sendQueue.players) if (p.playerName != null && !p.playerName.equals(me)) s.add(p.playerName);
            if (others != null) {
                boolean in = false, out = false;
                for (String n : s) in |= !others.contains(n);
                for (String n : others) out |= !s.contains(n);
                if (in) play("joined_room"); else if (out) play("left_room");
            }
            others = s;
        }

        String scr = mc.currentScreen == null ? "" : mc.currentScreen.getClass().getSimpleName();
        boolean failed = scr.contains("ConnectFailed") || scr.contains("Disconnected");
        if (failed && !was_failed_screen) play(was_mp ? "disconnected" : "failed");
        was_failed_screen = failed;

        boolean ask = scr.equals("ScreenPassword");
        if (ask && !was_ask) play("ask");
        was_ask = ask;

        LocalServer ls = LocalServer.current();
        LocalServer.State st = ls == null ? null : ls.state;
        if (st == LocalServer.State.FAILED && ls_was != LocalServer.State.FAILED) play("failed");
        ls_was = st;

        if (Updater.quiet != null && !update_said && mc.currentWorld == null && !Updater.silent) { update_said = true; play("update"); }
        if (Updater.bg == Updater.Bg.READY && !ready_said && !Updater.silent) { ready_said = true; play("update_ready"); }
        was_mp = mp;
    }
}
