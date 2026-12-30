package openhouse.mod;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import openhouse.ModUpdates;
import openhouse.Rtc;

final class ModUpdate {
    private ModUpdate() { }

    @SuppressWarnings("unused") private static Process swap;

    static java.util.concurrent.FutureTask<List<ModUpdates.Plan>> early;
    static void prefetch() {
        early = new java.util.concurrent.FutureTask<>(ModUpdate::plan_now);
        Thread t = new Thread(early, "OpenHouse mod update check");
        t.setDaemon(true);
        t.start();
    }

    static List<ModUpdates.Plan> plan_now() {
        String flag = System.getProperty("openhouse.modupdate", "");
        if (flag.equals("off") || flag.equals("done")) return null;
        if (!OpenHouseMod.mod_updates()) return null;
        if (!openhouse.OhCrash.auto_update(OpenHouseMod.gameDir())) return null;
        File self;
        try { self = Rtc.self(); } catch (Exception e) { return null; }
        if (!self.isFile()) return null;
        String game = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("minecraft")
                .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?");
        return ModUpdates.plan(HalpLibeKeeper.mods(), UpdateBeforeLoad.dir(), 7000, game);
    }

    static void run() {
        List<ModUpdates.Plan> ps;
        try { ps = early != null ? early.get(7500, java.util.concurrent.TimeUnit.MILLISECONDS) : plan_now(); }
        catch (Exception e) { return; }
        if (ps == null || ps.isEmpty()) return;
        File self;
        try { self = Rtc.self(); } catch (Exception e) { return; }
        File state = UpdateBeforeLoad.dir();
        String game = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("minecraft")
                .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?");
        boolean shown = !java.awt.GraphicsEnvironment.isHeadless();
        javax.swing.JProgressBar bar = new javax.swing.JProgressBar(0, 100);
        javax.swing.JLabel what = new javax.swing.JLabel("Updating your mods...");
        javax.swing.JDialog[] dlg = new javax.swing.JDialog[1];
        List<String> pairs = new ArrayList<>();
        List<String> shas = new ArrayList<>();
        try {
            if (shown) javax.swing.SwingUtilities.invokeAndWait(() -> {
                javax.swing.JOptionPane pane = new javax.swing.JOptionPane(new Object[] { what, bar },
                        javax.swing.JOptionPane.PLAIN_MESSAGE, javax.swing.JOptionPane.DEFAULT_OPTION, null, new Object[0]);
                dlg[0] = pane.createDialog("OpenHouse");
                dlg[0].setModal(false);
                dlg[0].setVisible(true);
            });
            for (ModUpdates.Plan p : ps) {
                String name = p.mod.id + " " + p.tag;
                if (shown) javax.swing.SwingUtilities.invokeLater(() -> { what.setText("Updating " + name + "..."); bar.setValue(0); });
                try {
                    File jar = ModUpdates.download(p, new File(state, "mods"), (d, n) -> { if (shown && n > 0) javax.swing.SwingUtilities.invokeLater(() -> bar.setValue((int) (d * 100 / n))); });

                    String misfit = UpdateBeforeLoad.fits(jar);
                    ModUpdates.Mod got = ModUpdates.read(jar);
                    if (misfit != null && (got == null || !Objects.equals(got.mc, p.mod.mc))) {
                        OpenHouseMod.LOG.info("{} {} isn't for this BTA ({}), keeping {}", p.mod.id, p.tag, misfit, p.mod.jar.getName());
                        jar.delete();
                        ModUpdates.skip_add(state, p.asset.sha256, game);
                        continue;
                    }
                    pairs.add(p.mod.jar.getAbsolutePath());
                    pairs.add(jar.getAbsolutePath());
                    shas.add(p.asset.sha256);
                    OpenHouseMod.LOG.info("updating {} ({}): {} -> {}", p.mod.id, p.why, p.mod.jar.getName(), jar.getName());
                } catch (ModUpdates.NotIt e) {
                    OpenHouseMod.LOG.info("couldn't update {}: {}", p.mod.id, e.getMessage());
                    ModUpdates.skip_add(state, p.asset.sha256, game);
                } catch (Exception e) { OpenHouseMod.LOG.info("couldn't update {}: {}", p.mod.id, e.toString()); }
            }
            if (pairs.isEmpty()) return;
            File work = new File(state, "openhouse-modswap.jar");
            java.nio.file.Files.copy(self.toPath(), work.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            List<String> again = Relaunch.command(null, null);
            int at = again.indexOf("-cp");
            again.add(at < 0 ? 1 : at, "-Dopenhouse.modupdate=done");
            List<String> cmd = new ArrayList<>();
            cmd.add(new File(new File(System.getProperty("java.home"), "bin"), "java").getAbsolutePath());
            cmd.add("-Xmx64m");
            cmd.add("-Djava.awt.headless=true");
            cmd.add("-cp");
            cmd.add(work.getAbsolutePath());
            cmd.add("openhouse.ModSwap");
            cmd.add(new File(OpenHouseMod.dataDir(), "update.log").getAbsolutePath());
            cmd.add(new File(OpenHouseMod.dataDir(), "restart.log").getAbsolutePath());
            cmd.add(new File(System.getProperty("user.dir")).getAbsolutePath());
            cmd.add(new File(OpenHouseMod.dataDir(), "backups/mods").getAbsolutePath());
            cmd.addAll(pairs);
            cmd.add("--");
            cmd.addAll(again);
            swap = new ProcessBuilder(cmd).redirectErrorStream(true).redirectOutput(new File(state, "modswap.out")).start();

            for (String s : shas) ModUpdates.tried_add(state, s);
            OpenHouseMod.LOG.info("updated {} mod(s) before loading: starting again on them", pairs.size() / 2);
            SortPre.swapping = true;
            System.exit(0);
        } catch (Throwable t) {
            OpenHouseMod.LOG.info("couldn't update mods before loading: {}", t.toString());
        } finally {
            if (shown) javax.swing.SwingUtilities.invokeLater(() -> { if (dlg[0] != null) dlg[0].dispose(); });
        }
    }
}
