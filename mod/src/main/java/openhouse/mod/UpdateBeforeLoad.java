package openhouse.mod;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import openhouse.Update;
import openhouse.Version;

public final class UpdateBeforeLoad {
    private UpdateBeforeLoad() { }

    static File dir() { return new File(OpenHouseMod.dataDir(), "update"); }
    static File state() { return new File(dir(), "state.properties"); }

    static Properties load(File f) {
        Properties p = new Properties();
        if (f.isFile()) try (InputStreamReader in = new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8)) { p.load(in); } catch (Exception ignored) { }
        return p;
    }
    static synchronized void save(Properties p) {
        try {
            dir().mkdirs();
            try (OutputStreamWriter w = new OutputStreamWriter(new FileOutputStream(state()), StandardCharsets.UTF_8)) {
                p.store(w, "OpenHouse's update memory: newest seen out, highest that ran here, the one to skip");
            }
        } catch (Exception ignored) { }
    }

    static void remember_latest(String v) {
        Properties p = load(state());
        if (v == null || v.equals(p.getProperty("latest"))) return;
        p.setProperty("latest", v);
        save(p);
    }

    public static volatile boolean downgraded;

    static void run() {
        Update.state_dir = OpenHouseMod.dataDir();
        Properties p = load(state());
        String high = p.getProperty("highest", "");
        downgraded = !high.isEmpty() && Version.compare(Version.VERSION, high) < 0;
        if (!downgraded && !Version.VERSION.equals(high)) { p.setProperty("highest", Version.VERSION); save(p); }

        if (!downgraded && openhouse.OhCrash.auto_update(OpenHouseMod.gameDir())) {
            try { auto(); } catch (Throwable t) { OpenHouseMod.LOG.info("couldn't update OpenHouse before loading: {}", t.toString()); }
            return;
        }
        String latest = p.getProperty("latest", "");
        if (downgraded || latest.isEmpty() || Version.compare(latest, Version.VERSION) <= 0) return;
        if (latest.equals(p.getProperty("skip", ""))) return;
        if ("false".equalsIgnoreCase(load(new File(dir(), "settings.properties")).getProperty("promptBeforeLoad", "true").trim())) return;
        if (java.awt.GraphicsEnvironment.isHeadless()) return;
        try { ask(latest, p); } catch (Throwable t) { OpenHouseMod.LOG.info("couldn't offer the update before loading: {}", t.toString()); }
    }

    static void auto() throws Exception {
        java.util.List<Update.Release> rs = Update.mod_all(Updater.gameVersion());
        if (rs.isEmpty()) return;

        boolean shown = !java.awt.GraphicsEnvironment.isHeadless();
        long t0 = System.currentTimeMillis();
        javax.swing.JProgressBar bar = new javax.swing.JProgressBar(0, 100);
        javax.swing.JLabel what = new javax.swing.JLabel("Updating OpenHouse...");
        javax.swing.JDialog[] dlg = new javax.swing.JDialog[1];
        boolean[] up = { false };
        Runnable show = () -> {
            if (!shown || up[0] || System.currentTimeMillis() - t0 < 2000) return;
            up[0] = true;
            javax.swing.SwingUtilities.invokeLater(() -> {
                javax.swing.JOptionPane pane = new javax.swing.JOptionPane(new Object[] { what, bar },
                        javax.swing.JOptionPane.PLAIN_MESSAGE, javax.swing.JOptionPane.DEFAULT_OPTION, null, new Object[0]);
                dlg[0] = pane.createDialog("OpenHouse");
                dlg[0].setModal(false);
                dlg[0].setVisible(true);
            });
        };
        try {
            for (Update.Release r : rs) {
                if (shown) javax.swing.SwingUtilities.invokeLater(() -> { what.setText("Updating OpenHouse to " + r.version + "..."); bar.setValue(0); });
                File jar = Updater.download(r, (d, n) -> { show.run(); if (up[0] && n > 0) javax.swing.SwingUtilities.invokeLater(() -> bar.setValue((int) (d * 100 / n))); });
                String why = fits(jar);
                if (why != null) { OpenHouseMod.LOG.info("OpenHouse {} isn't for this BTA ({}): looking at the one before it", r.version, why); jar.delete(); continue; }
                Updater.install(jar, null, true);
                OpenHouseMod.LOG.info("updated to OpenHouse {} before loading: starting again on it", r.version);
                System.exit(0);
            }
        } finally {
            if (shown) javax.swing.SwingUtilities.invokeLater(() -> { if (dlg[0] != null) dlg[0].dispose(); });
        }
    }

    public static String fits(File jar) {
        try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(jar)) {
            java.util.zip.ZipEntry e = z.getEntry("fabric.mod.json");
            if (e == null) return "no fabric.mod.json";
            java.util.Map<String, Object> m;
            try (java.io.InputStream in = z.getInputStream(e)) { m = openhouse.Json.obj(openhouse.Json.parse(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8))); }
            java.util.Map<String, Object> dep = m == null ? null : openhouse.Json.obj(m.get("depends"));
            if (dep == null) return null;
            for (String id : new String[] { "minecraft", "java" }) {
                Object want = dep.get(id);
                if (want == null) continue;
                net.fabricmc.loader.api.Version have = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(id).map(c -> c.getMetadata().getVersion()).orElse(null);
                if (have == null) continue;
                java.util.List<String> any = new java.util.ArrayList<>();
                if (want instanceof java.util.List) for (Object o : (java.util.List<?>) want) any.add(String.valueOf(o)); else any.add(String.valueOf(want));
                boolean ok = false;
                for (String w : any) ok |= net.fabricmc.loader.api.metadata.version.VersionPredicate.parse(w).test(have);
                if (!ok) return id + " " + any + ", this is " + have.getFriendlyString();
            }
            return null;
        } catch (Exception x) {
            return "couldn't read it: " + x;
        }
    }

    static void ask(String latest, Properties p) throws Exception {
        final int[] pick = { 1 };
        javax.swing.SwingUtilities.invokeAndWait(() -> {
            String[] opts = { "Update now", "Not now", "Skip " + latest };
            pick[0] = javax.swing.JOptionPane.showOptionDialog(null,
                    "OpenHouse " + latest + " is out (you have " + Version.VERSION + ").\nUpdate now? It only takes a few seconds, before BTA loads.",
                    "OpenHouse Update", javax.swing.JOptionPane.DEFAULT_OPTION, javax.swing.JOptionPane.QUESTION_MESSAGE, null, opts, opts[0]);
        });
        if (pick[0] == 2) { p.setProperty("skip", latest); save(p); return; }
        if (pick[0] != 0) return;

        Update.Release[] rs = Update.mod_check(Updater.gameVersion());
        Update.Release r = rs[0] != null && rs[0].newer() ? rs[0] : rs[1] != null && rs[1].newer() ? rs[1] : null;
        if (r == null) return;
        javax.swing.JProgressBar bar = new javax.swing.JProgressBar(0, 100);
        javax.swing.JDialog[] dlg = new javax.swing.JDialog[1];
        javax.swing.SwingUtilities.invokeAndWait(() -> {
            javax.swing.JOptionPane pane = new javax.swing.JOptionPane(new Object[] { "Getting OpenHouse " + r.version + "...", bar },
                    javax.swing.JOptionPane.PLAIN_MESSAGE, javax.swing.JOptionPane.DEFAULT_OPTION, null, new Object[0]);
            dlg[0] = pane.createDialog("OpenHouse Update");
            dlg[0].setModal(false);
            dlg[0].setVisible(true);
        });
        try {
            File jar = Updater.download(r, (d, n) -> { if (n > 0) javax.swing.SwingUtilities.invokeLater(() -> bar.setValue((int) (d * 100 / n))); });
            Updater.install(jar, null, true);
        } finally {
            javax.swing.SwingUtilities.invokeLater(() -> dlg[0].dispose());
        }
        OpenHouseMod.LOG.info("updated to OpenHouse {} before loading: starting again on it", r.version);
        System.exit(0);
    }
}
