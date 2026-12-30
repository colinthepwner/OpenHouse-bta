package openhouse.mod;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.image.BufferedImage;
import java.awt.image.ConvolveOp;
import java.awt.image.Kernel;
import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

final class OtherAsk {
    private OtherAsk() { }

    static final String IN = "in", OUT = "out", BOTH = "both";
    static File notes(File data) { return new File(data, "other-loader.properties"); }

    static String pick(File jar, File data, boolean again) {
        String forced = forced();
        if (forced != null) return forced;
        Properties p = SortPre.load(notes(data));
        String v = p.getProperty("pick", "");
        if (v.equals(OUT) || v.equals(BOTH)) return v;

        if (again) return null;
        v = ask(jar);
        if (v == null) return null;
        p.setProperty("pick", v);
        SortPre.save(notes(data), p);
        return v;
    }

    static String forced() {
        String v = System.getProperty("openhouse.otherloader", "");
        return v.equals(IN) || v.equals(OUT) || v.equals(BOTH) ? v : null;
    }

    static void gone(File data) {
        File f = notes(data);
        if (f.isFile() && !f.delete()) SortPre.save(f, new Properties());
    }

    static final String[] TOOK = { "Loading legacy mod: " };
    static final String COUNT = "Loaded legacy mods: ";
    static final String[] FELL = { "Failed to prepare legacy mod ", "Failed to load legacy mod ", "Failed to load Babric mod ", "[bta73] failed to load " };

    static boolean rube(Properties p, String n) { return p.getProperty("rube|" + n) != null; }

    static final String[] DIED = { "Crash Report", "ception in thread", "Failed to start", "FormattedException" };
    static Properties before(File mods, File data, File logs) {
        Properties p = SortPre.load(notes(data));

        if (p.getProperty("starting") == null || "tried".equals(System.getProperty(SortPre.GUARD))) return p;
        String log = last_log(logs);
        List<String> said = new ArrayList<>(), first = new ArrayList<>(), took = new ArrayList<>();
        boolean died = false;
        for (String d : DIED) died |= log.contains(d);
        if (!died) return p;
        for (String k : p.stringPropertyNames()) if (k.startsWith("try|") || k.startsWith("keep|")) {
            String n = k.substring(k.indexOf('|') + 1);
            if (k.startsWith("try|")) first.add(n);
            if (new File(mods, n).isFile() && named(new File(mods, n), log)) said.add(n);
        }
        for (String n : said.isEmpty() ? first : said) {
            p.remove("try|" + n);
            p.remove("keep|" + n);
            p.setProperty("rube|" + n, "1");
            SortPre.LOG.info("the last start died under the other loader with {} in: RUBE takes it this time", n);
            took.add(bare(n));
        }
        if (!took.isEmpty()) crash_mark(data, "other=" + its_name() + "\ntook=" + String.join(", ", took) + "\n");
        return p;
    }

    static final String[] ITS = { "com.legacybridge.", "$legacybridge$" };

    static void crash_mark(File data, String s) {
        try { data.mkdirs(); java.nio.file.Files.write(new File(data, "crashed-last").toPath(), s.getBytes(StandardCharsets.UTF_8)); } catch (Exception ignored) { }
    }

    static String crash_note(List<String> lines, String who) {
        try {
            net.fabricmc.loader.api.FabricLoader fl = net.fabricmc.loader.api.FabricLoader.getInstance();
            if (!SortPre.other_here(null, false)) return "";
            File data = new File(fl.getGameDir().toFile(), "openhouse");
            boolean rube = DropIn.NAME.equals(System.getProperty("openhouse.pack", "")), its = false;
            for (String l : lines) for (String s : ITS) its |= l.contains(s);
            if (!its && who != null) {
                Properties p = SortPre.load(notes(data));
                String ours = new File(data, "packs").getAbsolutePath();
                for (String id : who.split(", ")) {
                    net.fabricmc.loader.api.ModContainer m = fl.getModContainer(id.trim()).orElse(null);
                    if (m == null || m.getOrigin().getKind() != net.fabricmc.loader.api.metadata.ModOrigin.Kind.PATH) continue;
                    for (java.nio.file.Path x : m.getOrigin().getPaths()) {
                        String n = x.getFileName() == null ? "" : x.getFileName().toString();

                        its |= p.getProperty("try|" + n) != null || p.getProperty("keep|" + n) != null || x.toFile().getAbsolutePath().startsWith(ours);
                    }
                }
            }
            return its ? "other=" + its_name() + (rube ? "\nrube\n" : "\n") : "";
        } catch (Throwable t) { return ""; }
    }

    static String its_name() {
        for (String id : SortPre.OTHER) {
            net.fabricmc.loader.api.ModContainer m = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(id).orElse(null);
            if (m != null && m.getMetadata().getName() != null && !m.getMetadata().getName().isEmpty()) return m.getMetadata().getName();
        }
        return "LegacyLoader";
    }

    static void share(Map<File, String> go, Properties p, File data) {
        p.keySet().removeIf(k -> ((String) k).startsWith("try|"));
        for (java.util.Iterator<File> i = go.keySet().iterator(); i.hasNext();) {
            String n = i.next().getName();
            if (rube(p, n)) continue;
            i.remove();
            if (p.getProperty("keep|" + n) == null) p.setProperty("try|" + n, "1");
        }
        p.setProperty("starting", "1");
        SortPre.save(notes(data), p);
    }

    static boolean done;

    static void learn(File data, File cfg, File log, Map<String, String> loaded) {
        if (done) return;
        done = true;
        Properties p = SortPre.load(notes(data));
        if (!BOTH.equals(forced() != null ? forced() : p.getProperty("pick"))) return;
        try {
            p.remove("starting");

            Set<String> took = new java.util.LinkedHashSet<>(), fell = new HashSet<>();
            if (!report(new File(cfg, "legacybridge/load-report.json"), took, fell) && !lines(log, took, fell)) {
                SortPre.LOG.info("couldn't tell what the other loader ran this start: mods/ stays all its");
                SortPre.save(notes(data), p);
                return;
            }
            took.removeAll(fell);

            Set<String> bad7 = failed7(log, loaded);
            for (String n : loaded.keySet()) if (!fell.contains(n) && !bad7.contains(n)) took.add(n);
            fell.addAll(bad7);
            List<String> ours = new ArrayList<>();
            for (String k : new ArrayList<>(p.stringPropertyNames())) {
                boolean t = k.startsWith("try|");
                if (!t && !k.startsWith("keep|")) continue;
                String n = k.substring(k.indexOf('|') + 1);
                p.remove(k);

                if (took.contains(n) || !t && !fell.contains(n)) p.setProperty("keep|" + n, "1");
                else { p.setProperty("rube|" + n, "1"); ours.add(n); }
            }
            SortPre.save(notes(data), p);
            if (!ours.isEmpty()) SortPre.LOG.info("the other loader didn't run {}: RUBE takes {} from the next start on", ours, ours.size() == 1 ? "it" : "them");
        } catch (Exception e) { SortPre.LOG.info("couldn't read what the other loader took: {}", e.toString()); }
    }

    static final Set<String> RAN = Set.of("loaded", "partial", "library");
    static boolean report(File f, Set<String> took, Set<String> fell) {
        try {
            if (!f.isFile() || f.lastModified() < java.lang.management.ManagementFactory.getRuntimeMXBean().getStartTime() - 2000) return false;
            Object l = openhouse.Json.obj(openhouse.Json.parse(new String(java.nio.file.Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8))).get("archives");
            if (!(l instanceof List<?> all)) return false;
            for (Object o : all) {
                Map<String, Object> m = openhouse.Json.obj(o);
                String jar = m == null ? null : openhouse.Json.str(m.get("jar")), st = m == null ? null : openhouse.Json.str(m.get("status"));
                String in = m == null ? null : openhouse.Json.str(m.get("distribution"));
                if (in != null) jar = in;
                if (jar == null || st == null) continue;
                (RAN.contains(st) ? took : fell).add(jar);
            }
            return true;
        } catch (Throwable t) { return false; }
    }

    static Set<String> failed7(File log, Map<String, String> loaded) {
        Set<String> out = new HashSet<>();
        if (loaded.isEmpty()) return out;
        try {
            for (String l : java.nio.file.Files.readAllLines(log.toPath(), StandardCharsets.ISO_8859_1)) {
                if (!l.contains("[bta73]") || !l.contains("failed")) continue;
                for (Map.Entry<String, String> e : loaded.entrySet())
                    if (l.contains(" mod " + e.getValue() + " ") || l.contains(e.getKey())) out.add(e.getKey());
            }
        } catch (Exception ignored) { }
        return out;
    }

    static boolean lines(File log, Set<String> took, Set<String> fell) throws java.io.IOException {
        List<String> bad = new ArrayList<>();
        int said = -1;
        for (String l : java.nio.file.Files.readAllLines(log.toPath(), StandardCharsets.ISO_8859_1)) {
            for (String t : TOOK) {
                int i = l.indexOf(t), j = i < 0 ? -1 : l.indexOf(" [", i);
                if (j > 0) took.add(l.substring(i + t.length(), j).trim());
            }
            for (String t : FELL) { int i = l.indexOf(t); if (i >= 0) bad.add(l.substring(i + t.length())); }
            int i = l.indexOf(COUNT);
            if (i >= 0) try { said = Integer.parseInt(l.substring(i + COUNT.length()).trim()); } catch (NumberFormatException ignored) { }
        }
        for (String n : took) for (String b : bad) if (b.startsWith(n) || b.startsWith(bare(n))) fell.add(n);
        return said >= 0 && took.size() >= said;
    }

    static String bare(String n) { int d = n.lastIndexOf('.'); return d > 0 ? n.substring(0, d) : n; }

    static String last_log(File logs) {
        File[] f = logs.listFiles((d, n) -> n.endsWith(".log.gz"));
        if (f == null || f.length == 0) return "";
        File new1 = f[0];
        for (File x : f) if (x.lastModified() > new1.lastModified()) new1 = x;
        StringBuilder b = new StringBuilder();
        try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(new java.util.zip.GZIPInputStream(java.nio.file.Files.newInputStream(new1.toPath())), StandardCharsets.ISO_8859_1))) {
            for (String l; (l = r.readLine()) != null; ) if (l.startsWith("\tat ") || l.contains("Exception") || l.contains("Error") || l.contains("Crash Report") || l.contains("Failed to start")) b.append(l).append('\n');
        } catch (Exception ignored) { }
        return b.toString();
    }

    static boolean named(File x, String log) {
        if (log.isEmpty()) return false;
        try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(x)) {
            for (java.util.Enumeration<? extends java.util.zip.ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
                String n = en.nextElement().getName();
                if (!n.endsWith(".class") || n.contains("$")) continue;
                String c = n.substring(0, n.length() - 6).replace('/', '.');
                if (!c.contains(".") && !c.startsWith("mod_")) continue;
                if (c.startsWith("net.minecraft.") || c.startsWith("forge.")) continue;

                if (log.contains("at " + c + ".") || log.contains("//" + c + ".")) return true;
            }
        } catch (Exception ignored) { }
        return false;
    }

    static final long SLIDE = 150;
    static final int RED = 0xFF9E9E, GREEN = 0xA8FFA8, YELLOW = 0xFFF080;
    static volatile String got;
    static JFrame win;
    static Timer tick;
    static String name;
    static BufferedImage theirs, ours, glow, bg, btn, btn_hi;
    static final Map<Integer, BufferedImage[]> tinted = new HashMap<>();
    static int stage;
    static long ran = -1;
    static float red_to;
    static int mx = -1, my = -1, ui = 2;

    static String ask(File jar) {
        if (!UpdateSplash.can_show()) return null;
        got = null;
        stage = 0;
        ran = -1;
        CountDownLatch end = new CountDownLatch(1);
        try {
            art(jar);
            SwingUtilities.invokeAndWait(() -> open(end));
            end.await();
        } catch (Throwable t) {
            UpdateSplash.note("couldn't ask about the other mod loader: " + t);
            return null;
        }
        return got;
    }

    static BufferedImage res(String n) {
        try (InputStream in = OtherAsk.class.getResourceAsStream(n)) { return in == null ? null : javax.imageio.ImageIO.read(in); }
        catch (Throwable t) { return null; }
    }

    static void art(File jar) {
        UpdateSplash.font();
        name = DropIn.mod_name(jar);
        if (name == null || name.isEmpty()) name = "another mod loader";

        theirs = null;
        try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(jar)) {
            String ic = openhouse.Json.str(openhouse.Json.obj(openhouse.Json.parse(DropIn.mod_json(jar))).get("icon"));
            java.util.zip.ZipEntry e = ic == null ? null : z.getEntry(ic);
            if (e != null) try (InputStream in = z.getInputStream(e)) { theirs = javax.imageio.ImageIO.read(in); }
        } catch (Throwable ignored) { }
        ours = res(Rube.LOGO);
        glow = ours == null ? null : glow(ours);
        bg = res("/assets/minecraft/textures/gui/background.png");
        if (bg != null) bg = tint(bg, 0x404040);
        btn = res("/assets/minecraft/textures/gui/sprites/widgets/button/button.png");
        btn_hi = res("/assets/minecraft/textures/gui/sprites/widgets/button/button_highlighted.png");
        tinted.clear();
    }

    static BufferedImage tint(BufferedImage im, int c) {
        BufferedImage o = new BufferedImage(im.getWidth(), im.getHeight(), BufferedImage.TYPE_INT_ARGB);
        int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
        for (int y = 0; y < im.getHeight(); y++) for (int x = 0; x < im.getWidth(); x++) {
            int p = im.getRGB(x, y);
            o.setRGB(x, y, p & 0xFF000000 | (p >> 16 & 255) * r / 255 << 16 | (p >> 8 & 255) * g / 255 << 8 | (p & 255) * b / 255);
        }
        return o;
    }

    static BufferedImage grey(BufferedImage im) {
        BufferedImage o = new BufferedImage(im.getWidth(), im.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < im.getHeight(); y++) for (int x = 0; x < im.getWidth(); x++) {
            int p = im.getRGB(x, y), v = Math.max(p >> 16 & 255, Math.max(p >> 8 & 255, p & 255));
            o.setRGB(x, y, p & 0xFF000000 | v << 16 | v << 8 | v);
        }
        return o;
    }

    static final int GLOW_K = 6, GLOW_PAD = 5;
    static BufferedImage glow(BufferedImage im) {
        int w = im.getWidth() / GLOW_K + GLOW_PAD * 2, h = im.getHeight() / GLOW_K + GLOW_PAD * 2;
        BufferedImage a = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = a.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(im, GLOW_PAD, GLOW_PAD, w - GLOW_PAD * 2, h - GLOW_PAD * 2, null);
        g.dispose();
        float[] m = new float[25];
        java.util.Arrays.fill(m, 1 / 25f);
        ConvolveOp op = new ConvolveOp(new Kernel(5, 5, m), ConvolveOp.EDGE_ZERO_FILL, null);
        a = op.filter(op.filter(a, null), null);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) a.setRGB(x, y, Math.min(255, (a.getRGB(x, y) >>> 24) * 3 / 4) << 24 | 0xFFE282);
        return a;
    }

    static void open(CountDownLatch end) {
        win = new JFrame("Better than Adventure!");
        win.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        win.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent e) { finish(null, end); }
        });
        JComponent c = new JComponent() {

            BufferedImage buf;
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                double sx = g2.getTransform().getScaleX(), sy = g2.getTransform().getScaleY();
                int pw = (int) Math.ceil(getWidth() * sx), ph = (int) Math.ceil(getHeight() * sy);
                if (buf == null || buf.getWidth() != pw || buf.getHeight() != ph) buf = new BufferedImage(pw, ph, BufferedImage.TYPE_INT_RGB);
                Graphics2D b = buf.createGraphics();
                paint_it(b, pw, ph);
                b.dispose();
                java.awt.geom.AffineTransform was = g2.getTransform();
                g2.setTransform(new java.awt.geom.AffineTransform(1, 0, 0, 1, was.getTranslateX(), was.getTranslateY()));
                g2.drawImage(buf, 0, 0, null);
                g2.setTransform(was);
            }
        };
        java.awt.event.MouseAdapter m = new java.awt.event.MouseAdapter() {
            void at(java.awt.event.MouseEvent e) {
                double s = c.getGraphicsConfiguration().getDefaultTransform().getScaleX();
                mx = (int) Math.round(e.getX() * s);
                my = (int) Math.round(e.getY() * s);
            }
            @Override public void mouseMoved(java.awt.event.MouseEvent e) { at(e); }
            @Override public void mouseDragged(java.awt.event.MouseEvent e) { at(e); }
            @Override public void mouseExited(java.awt.event.MouseEvent e) { mx = my = -1; }
            @Override public void mousePressed(java.awt.event.MouseEvent e) {
                at(e);
                if (e.getButton() != java.awt.event.MouseEvent.BUTTON1) return;
                String v = click();
                if (v != null) finish(v, end);
            }
        };
        c.addMouseListener(m);
        c.addMouseMotionListener(m);
        double sc0 = win.getGraphicsConfiguration().getDefaultTransform().getScaleX();
        c.setPreferredSize(new Dimension((int) Math.round(UpdateSplash.W / sc0), (int) Math.round(UpdateSplash.H / sc0)));
        win.setContentPane(c);
        win.pack();
        Dimension sc = Toolkit.getDefaultToolkit().getScreenSize();
        win.setLocation((sc.width - win.getWidth()) / 2, (sc.height - win.getHeight()) / 2);
        List<java.awt.Image> icons = new ArrayList<>();
        for (String n : new String[] { "16", "32", "64", "128", "256" })
            try (InputStream in = OtherAsk.class.getResourceAsStream("/icon/" + n + ".png")) { if (in != null) icons.add(javax.imageio.ImageIO.read(in)); } catch (Throwable ignored) { }
        if (!icons.isEmpty()) win.setIconImages(icons);
        win.setVisible(true);
        tick = new Timer(16, e -> { if (win != null) win.repaint(); });
        tick.start();
    }

    static void finish(String v, CountDownLatch end) {
        got = v;
        if (tick != null) { tick.stop(); tick = null; }
        if (win != null) { win.dispose(); win = null; }
        end.countDown();
    }

    static float[][] spots(long now) {
        if (stage == 0) return new float[][] { { -154, 150 }, { 0, 0 }, { 4, 150 } };
        float t = Math.min(1f, (now - ran) / (float) SLIDE);
        t = 1 - (1 - t) * (1 - t);
        float rx = -154 + (red_to + 154) * t, rw = 150 - 113 * t, gx = 4 + 50 * t;

        float yl = Math.max(-50, rx + rw + 4), yr = Math.min(50, gx - 4);
        return new float[][] { { rx, rw }, { yl, Math.max(0, yr - yl) }, { gx, 150 - 50 * t } };
    }
    static int top(int gh) { return gh / 2 + 40; }
    static int w_was, h_was;

    static String click() {
        long now = System.currentTimeMillis();
        if (stage == 1 && now - ran < SLIDE) return null;
        int gw = w_was / ui, gh = h_was / ui;
        float x = mx / (float) ui - gw / 2, y = my / (float) ui - top(gh);
        if (y < 0 || y >= 20) return null;
        float[][] s = spots(now);
        if (x >= s[2][0] && x < s[2][0] + s[2][1]) return IN;
        if (stage == 1 && x >= s[1][0] && x < s[1][0] + s[1][1]) return BOTH;
        if (x < s[0][0] || x >= s[0][0] + s[0][1]) return null;
        if (stage == 1) return OUT;

        float l = -154, r = -54 - 37;
        float dl = x >= l && x < l + 37 ? -1 : Math.min(Math.abs(x - l), Math.abs(x - (l + 37)));
        float dr = x >= r && x < r + 37 ? -1 : Math.min(Math.abs(x - r), Math.abs(x - (r + 37)));
        red_to = dl >= dr ? l : r;
        stage = 1;
        ran = now;
        return null;
    }

    static void paint_it(Graphics2D g, int w, int h) {
        long now = System.currentTimeMillis();
        w_was = w; h_was = h;
        int u = 1;
        while (u < 8 && w / (u + 1) >= 320 && h / (u + 1) >= 240) u++;
        ui = u;
        int gw = w / u, gh = h / u, c = gw / 2, mid = gh / 2;
        g.setColor(new Color(0x1A1410));
        g.fillRect(0, 0, w, h);
        if (bg != null) for (int y = 0; y < h; y += 32 * u) for (int x = 0; x < w; x += 32 * u) g.drawImage(bg, x, y, 32 * u, 32 * u, null);

        int lh = 42 * u, ly = (mid - 89) * u, gap = 22 * u;
        int tw = theirs == null ? 0 : theirs.getWidth() * lh / theirs.getHeight(), ow = ours == null ? 0 : ours.getWidth() * lh / ours.getHeight();
        int lx = (w - tw - ow - (tw > 0 && ow > 0 ? gap : 0)) / 2;
        Object was = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        if (theirs != null) { g.drawImage(theirs, lx, ly, tw, lh, null); lx += tw + gap; }
        if (ours != null) {
            float k = lh / (float) ours.getHeight() * GLOW_K;
            int pad = Math.round(GLOW_PAD * k);
            g.drawImage(glow, lx - pad, ly - pad, ow + pad * 2, lh + pad * 2, null);
            g.drawImage(ours, lx, ly, ow, lh, null);
        }
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, was == null ? RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR : was);
        if (UpdateSplash.glyph == null) return;
        words(g, u, "Looks like you're using " + name + "!", c, mid - 28, 0xFFFFFF);
        words(g, u, "Bold choice. RUBE runs those mods too,", c, mid - 8, 0xAAAAAA);
        words(g, u, "and it's already sitting right here.", c, mid + 3, 0xAAAAAA);
        words(g, u, "Switch to only RUBE? You'll feel the difference.", c, mid + 20, 0xFFFF55);
        float[][] s = spots(now);
        float gx = mx / (float) u - c, gy = my / (float) u - top(gh);
        boolean row = mx >= 0 && gy >= 0 && gy < 20;
        float t = stage == 0 ? 0 : Math.min(1f, (now - ran) / (float) SLIDE);
        button(g, u, c + s[0][0], top(gh), s[0][1], stage == 0 ? "Na, buzz off." : "No.", RED, row && gx >= s[0][0] && gx < s[0][0] + s[0][1], 1);
        if (stage == 1 && s[1][1] >= 4) button(g, u, c + s[1][0], top(gh), s[1][1], "Both is good!", YELLOW, row && gx >= s[1][0] && gx < s[1][0] + s[1][1], t);
        button(g, u, c + s[2][0], top(gh), s[2][1], stage == 0 ? "Fine, I'm in!" : "Please?", GREEN, row && gx >= s[2][0] && gx < s[2][0] + s[2][1], 1);
    }

    static void words(Graphics2D g, int u, String s, float cx, float y, int col) {
        float x = (cx - UpdateSplash.width(s) / 2f) * u;
        UpdateSplash.text(g, s, x + u, (y + 1) * u, u, col >> 2 & 0x3F3F3F);
        UpdateSplash.text(g, s, x, y * u, u, col);
    }

    static void button(Graphics2D g, int u, float x, int y, float w, String s, int col, boolean hot, float alpha) {
        int px = Math.round(x * u), py = y * u, pw = Math.round(w * u), ph = 20 * u, l = pw / 2;
        java.awt.Composite was = g.getComposite();
        if (alpha < 1) g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        BufferedImage im = btn == null ? null : tinted.computeIfAbsent(col, k -> new BufferedImage[] { tint(btn, k), tint(grey(btn_hi == null ? btn : btn_hi), k) })[hot ? 1 : 0];
        if (im != null) {

            int iw = im.getWidth(), ih = im.getHeight(), sl = Math.min(iw / 2, Math.round(l / (float) u * iw / 200f)), sr = Math.min(iw / 2, Math.round((pw - l) / (float) u * iw / 200f));
            g.drawImage(im, px, py, px + l, py + ph, 0, 0, sl, ih, null);
            g.drawImage(im, px + l, py, px + pw, py + ph, iw - sr, 0, iw, ih, null);
        } else {
            g.setColor(new Color(0));
            g.fillRect(px, py, pw, ph);
            g.setColor(new Color(tint1(0x6F6F6F, col)));
            g.fillRect(px + u, py + u, pw - 2 * u, ph - 2 * u);
        }
        if (UpdateSplash.width(s) <= w - 2) words(g, u, s, x + w / 2f, y + 6, hot ? 0xFFFFA0 : 0xE0E0E0);
        g.setComposite(was);
    }

    static int tint1(int p, int c) { return (p >> 16 & 255) * (c >> 16 & 255) / 255 << 16 | (p >> 8 & 255) * (c >> 8 & 255) / 255 << 8 | (p & 255) * (c & 255) / 255; }
}
