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
        UpdateSplash.title = "Better than Adventure! - OH mod initialization";
        UpdateSplash.rube = true;
        UpdateSplash.show_soon();
        boolean[] building = { true };
        Thread watch = new Thread(() -> {
            while (building[0]) {
                String now = ModTranslate.now;
                int st = ModTranslate.steps;
                if (now != null && !now.isEmpty()) { UpdateSplash.what = Rube.NAME + ": "; UpdateSplash.ver = now; }
                if (st > 0) UpdateSplash.frac = Math.min(0.4f, 0.4f * ModTranslate.step / st);
                try { Thread.sleep(100); } catch (InterruptedException e) { return; }
            }
        }, "OpenHouse early RUBE");
        watch.setDaemon(true);
        watch.start();
        File pack;
        try {
            pack = DropIn.build();
        } catch (Throwable t) {
            building[0] = false;
            UpdateSplash.hide();
            OpenHouseMod.LOG.info("{} before loading didn't get there ({}): the title screen does it", Rube.NAME, t.toString());
            return;
        }
        building[0] = false;
        Took.lap("pack");
        Took.say("start steps, then the restart");
        UpdateSplash.rube_done();
        Process kid;
        try { kid = Relaunch.start(pack, null, DropIn.NAME); }
        catch (Throwable t) { UpdateSplash.hide(); OpenHouseMod.LOG.warn("couldn't start the game with mods/{}: {}", DropIn.FOLDER, t.toString()); return; }
        UpdateSplash.kid = kid;
        File h = Relaunch.handoff, log = new File(OpenHouseMod.dataDir(), "restart.log");
        UpdateSplash.put_here(h);
        UpdateSplash.what = "Starting with your mods"; UpdateSplash.ver = null; UpdateSplash.frac = 0.4f;
        long t0 = System.currentTimeMillis();
        String why = null;
        while (true) {
            if (h == null) { try { Thread.sleep(4000); } catch (InterruptedException ignored) { } break; }
            if (Handoff.ready(h)) break;
            if (!kid.isAlive()) { why = "it stopped, exit " + kid.exitValue(); break; }
            if (Handoff.crashed(log)) { kid.destroyForcibly(); why = "it crashed"; break; }
            if (Handoff.stuck(h) || System.currentTimeMillis() - t0 > 600_000L) { kid.destroyForcibly(); why = "it got stuck"; break; }

            String[] m = UpdateSplash.mirror(h);
            float f = 0.4f + 0.25f * (1f - (float) Math.exp(-(System.currentTimeMillis() - t0) / 6000.0));
            if (m != null) {
                try { f = Math.max(f, 0.65f + 0.35f * Float.parseFloat(m[0])); } catch (NumberFormatException ignored) { }
                UpdateSplash.what = m[1]; UpdateSplash.ver = m.length > 2 && !m[2].isEmpty() ? m[2] : null;
            }
            UpdateSplash.frac = Math.max(UpdateSplash.frac, f);
            try { Thread.sleep(80); } catch (InterruptedException ignored) { }
        }
        if (why != null) {

            UpdateSplash.hide();
            OpenHouseMod.LOG.warn("the game with mods/{} didn't start ({}): loading this one, restart.log has the rest", DropIn.FOLDER, why);
            return;
        }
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
