package openhouse.mod;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

final class DropEarly {
    private DropEarly() { }

    static void run() {
        if (!UpdateSplash.can_show()) return;

        if (!openhouse.gate.Speed.on("handoff")) return;
        boolean go;
        try { go = DropIn.wanted(); } catch (Throwable t) { OpenHouseMod.LOG.info("couldn't look at mods/{} before loading: {}", DropIn.FOLDER, t.toString()); return; }
        if (!go) return;
        UpdateSplash.what = Rube.NAME + " is getting your mods ready"; UpdateSplash.ver = null; UpdateSplash.frac = 0;
        UpdateSplash.title = "Better than Adventure! - " + (UpdateSplash.wide() ? "RUBE" : "OH") + " mod initialization";
        UpdateSplash.rube = true;
        UpdateSplash.show_soon();
        no = null; lack = null;
        DropIn.lack_file().delete();
        File pack = make();
        String why = null;

        for (int i = 0; pack != null; i++) {
            Process kid;
            try { kid = Relaunch.start(pack, null, DropIn.NAME); }
            catch (Throwable t) {
                OpenHouseMod.LOG.warn("couldn't start the game with mods/{}: {}", DropIn.FOLDER, t.toString());
                no = "Couldn't start the game with them: " + t.getMessage();
                break;
            }
            why = follow(kid);
            if (why == null) { hand_over(kid); return; }

            if (!died_needing(pack) || i == 5) break;
            OpenHouseMod.LOG.info("the game with mods/{} didn't start ({}) short a library: once more", DropIn.FOLDER, why);
            why = null;
            UpdateSplash.what = Rube.NAME + " is getting your mods ready"; UpdateSplash.ver = null;
            pack = make();
        }
        if (cant_run() && own_only(why)) return;
        if (why != null) OpenHouseMod.LOG.warn("the game with mods/{} didn't start ({}): loading this one, restart.log has the rest", DropIn.FOLDER, why);

        UpdateSplash.hide();
        DropIn.lack_file().delete();
    }

    private static boolean cant_run() { try { return !DropIn.cant_run().isEmpty(); } catch (Throwable t) { return false; } }

    private static boolean own_only(String why) {
        try {
            if (UpdateSplash.rube) UpdateSplash.rube_done();
            if (why != null) {
                OpenHouseMod.LOG.warn("the game with mods/{} didn't start ({}): one without the older mods, {} has the rest", DropIn.FOLDER, why, DropIn.died_log().getName());
                Files.copy(new File(OpenHouseMod.dataDir(), "restart.log").toPath(), DropIn.died_log().toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                no = "The game didn't start with them (" + why + "). What it said is in openhouse/" + DropIn.died_log().getName() + ".";
            }
            Process kid = Relaunch.start(DropIn.build_own(no, why == null ? lack : null), null, DropIn.NAME);
            String again = follow(kid);
            if (again == null) { hand_over(kid); return true; }
            OpenHouseMod.LOG.warn("nor without them ({})", again);
        } catch (Throwable t) { OpenHouseMod.LOG.warn("couldn't start the game without mods/{}: {}", DropIn.FOLDER, t.toString()); }
        return false;
    }

    private static boolean died_needing(File pack) {
        try { return DropIn.died_needing(Files.readAllLines(new File(OpenHouseMod.dataDir(), "restart.log").toPath(), StandardCharsets.ISO_8859_1), pack); }
        catch (Exception e) { return false; }
    }

    private static String no;
    private static DropIn.Lacking lack;

    private static File make() {
        boolean[] building = { true };
        Thread watch = new Thread(() -> {
            while (building[0]) {
                String now = ModTranslate.now;
                int st = ModTranslate.steps;

                if (now != null && UpdateSplash.wide() && now.startsWith("openhouse-")) now = "rube-" + now.substring(10);
                if (now != null && !now.isEmpty()) { UpdateSplash.what = Rube.NAME + ": "; UpdateSplash.ver = now; }
                if (st > 0) UpdateSplash.frac = Math.max(UpdateSplash.frac, Math.min(0.4f, 0.4f * ModTranslate.step / st));
                try { Thread.sleep(100); } catch (InterruptedException e) { return; }
            }
        }, "OpenHouse early RUBE");
        watch.setDaemon(true);
        watch.start();
        File pack;
        try {
            pack = DropIn.build();
        } catch (Throwable t) {

            File less = null;
            if (t instanceof DropIn.Lacking && cant_run()) try { less = DropIn.build_less((DropIn.Lacking) t); } catch (Throwable no) { t = no; }
            if (less == null) {
                building[0] = false;
                no = t.getMessage() == null ? t.toString() : t.getMessage();
                lack = t instanceof DropIn.Lacking ? (DropIn.Lacking) t : null;
                OpenHouseMod.LOG.info("{} before loading didn't get there ({}): the title screen does it", Rube.NAME, t.toString());
                return null;
            }
            pack = less;
        }
        building[0] = false;
        Took.lap("pack");
        Took.say("start steps, then the restart");
        if (UpdateSplash.rube) UpdateSplash.rube_done();
        return pack;
    }

    private static String follow(Process kid) {
        UpdateSplash.kid = kid;
        File h = Relaunch.handoff, log = new File(OpenHouseMod.dataDir(), "restart.log");
        UpdateSplash.put_here(h);

        float b0 = UpdateSplash.wide() ? Math.min(0.4f, UpdateSplash.frac) : 0.4f;
        UpdateSplash.what = "Starting with your mods"; UpdateSplash.ver = null; UpdateSplash.frac = Math.max(UpdateSplash.frac, b0);
        long t0 = System.currentTimeMillis();
        String why = null;
        while (true) {
            if (h == null) { try { Thread.sleep(4000); } catch (InterruptedException ignored) { } break; }
            if (Handoff.ready(h)) break;
            if (!kid.isAlive()) { why = "it stopped, exit " + kid.exitValue(); break; }
            if (Handoff.crashed(log)) {

                try { Thread.sleep(1500); } catch (InterruptedException ignored) { }
                kid.destroyForcibly(); why = "it crashed"; break;
            }
            if (Handoff.stuck(h) || System.currentTimeMillis() - t0 > 600_000L) { kid.destroyForcibly(); why = "it got stuck"; break; }

            String[] m = UpdateSplash.mirror(h);
            float f = b0 + (0.65f - b0) * (1f - (float) Math.exp(-(System.currentTimeMillis() - t0) / 6000.0));
            if (m != null) {
                try { f = Math.max(f, 0.65f + 0.35f * Float.parseFloat(m[0])); } catch (NumberFormatException ignored) { }
                UpdateSplash.what = m[1]; UpdateSplash.ver = m.length > 2 && !m[2].isEmpty() ? m[2] : null;
            }
            UpdateSplash.frac = Math.max(UpdateSplash.frac, f);
            try { Thread.sleep(80); } catch (InterruptedException ignored) { }
        }
        return why;
    }

    private static void hand_over(Process kid) {
        File h = Relaunch.handoff;
        UpdateSplash.what = "Starting with your mods"; UpdateSplash.ver = null; UpdateSplash.frac = 1;
        OpenHouseMod.LOG.info("the game with mods/{} is up: handing over", DropIn.FOLDER);

        if (h != null) {

            UpdateSplash.put_here(h);
            UpdateSplash.let_front();
            Plink.chime(Plink.DONE, System.currentTimeMillis());
            try { new File(h.getPath() + ".closed").createNewFile(); } catch (Exception ignored) { }
            for (int i = 0; i < 100 && h.isFile() && kid.isAlive(); i++) try { Thread.sleep(50); } catch (InterruptedException ignored) { }
        }
        try { Thread.sleep(150); } catch (InterruptedException ignored) { }
        UpdateSplash.hide();
        Plink.drain(1500);

        if (!openhouse.gate.Gate.rube()) try { Updater.watch(); } catch (Throwable ignored) { }
        SortPre.swapping = true;
        System.exit(0);
    }
}
