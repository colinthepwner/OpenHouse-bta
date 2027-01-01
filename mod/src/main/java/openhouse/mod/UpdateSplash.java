package openhouse.mod;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Toolkit;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

final class UpdateSplash {
    private UpdateSplash() { }

    static final int W = 854, H = 480;
    static final long FLY = 700;

    static volatile JFrame win;
    static volatile Process kid;
    static volatile String what = "Updating " + name() + " to ", ver;
    static String name() { return wide() ? openhouse.gate.Face.NAME : "OpenHouse"; }

    static boolean wide() { try { return openhouse.gate.Face.rube(); } catch (Throwable t) { return false; } }
    static volatile float frac;

    static volatile boolean rube;
    static String title = "Better than Adventure! - " + (wide() ? "RUBE" : "OH") + " update";
    static volatile long rube_off = -1;
    static volatile float icon_from;
    static BufferedImage rube_img;
    static final long RUBE_FADE = 250;
    static void rube_done() { icon_from = Math.min(0.9f, frac); rube_off = System.currentTimeMillis(); rube = false; }
    static int iw, ih;
    static int[] col;
    static boolean[][] glyph;
    static int[] gw;
    static List<int[]> shards = new ArrayList<>();
    static float[] cx, cy;
    static long[] at;
    static final Random rnd = new Random();
    static float[][] from;
    static Timer tick;

    static volatile boolean gone;
    static void show_soon() {
        gone = false;
        Thread t = new Thread(() -> { if (!gone) show(); }, "OpenHouse loading window");
        t.setDaemon(true);
        t.start();
    }

    static boolean can_show() {
        if (!"true".equalsIgnoreCase(System.getProperty("java.awt.headless", ""))) return !java.awt.GraphicsEnvironment.isHeadless();
        String os = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT);
        boolean desk = os.contains("win") || os.contains("linux") && (System.getenv("DISPLAY") != null || System.getenv("WAYLAND_DISPLAY") != null);
        if (!desk) return false;
        System.setProperty("java.awt.headless", "false");
        boolean ok = !java.awt.GraphicsEnvironment.isHeadless();
        note(ok ? "java.awt.headless was on: off for the loading window" : "java.awt.headless was on and AWT already started: no loading window");
        return ok;
    }

    static void show() {
        if (!can_show()) return;
        try {
            load();
            SwingUtilities.invokeAndWait(() -> {
                if (gone) return;

                win = new JFrame(title);
                win.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
                win.addWindowListener(new java.awt.event.WindowAdapter() {
                    @Override public void windowClosing(java.awt.event.WindowEvent e) {
                        Process k = kid;
                        if (k != null) k.destroyForcibly();
                        Runtime.getRuntime().halt(0);
                    }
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
                full = full();

                double sc0 = win.getGraphicsConfiguration().getDefaultTransform().getScaleX();
                c.setPreferredSize(new Dimension((int) Math.round(W / sc0), (int) Math.round(H / sc0)));
                win.setContentPane(c);
                if (full) {
                    win.setUndecorated(true);
                    win.setBounds(win.getGraphicsConfiguration().getBounds());
                } else {
                    win.pack();
                    Dimension sc = Toolkit.getDefaultToolkit().getScreenSize();
                    win.setLocation((sc.width - win.getWidth()) / 2, (sc.height - win.getHeight()) / 2);
                }
                List<java.awt.Image> icons = new ArrayList<>();
                for (String n : new String[] { "16", "32", "64", "128", "256" })
                    try (InputStream in = UpdateSplash.class.getResourceAsStream("/icon/" + n + ".png")) { if (in != null) icons.add(javax.imageio.ImageIO.read(in)); } catch (Throwable ignored) { }
                if (!icons.isEmpty()) win.setIconImages(icons);
                win.setVisible(true);
                tick = new Timer(16, e -> { if (win != null) win.repaint(); });
                tick.start();
            });
        } catch (Throwable t) {
            note("no loading window: " + t);
            win = null;
        }
    }

    static boolean full;
    static boolean full() {
        java.nio.file.Path dir = new File(".").toPath();
        try { dir = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir(); } catch (Throwable ignored) { }
        try {
            List<String> l = Files.readAllLines(dir.resolve("options.txt"), StandardCharsets.UTF_8);
            return l.contains("fullscreen:true") && l.contains("startInFullscreen:true");
        } catch (Exception e) { return false; }
    }

    static int[] geometry() {
        JFrame w = win;
        if (w == null || !w.isShowing()) return null;
        try {
            java.awt.Point p = w.getContentPane().getLocationOnScreen();
            java.awt.geom.AffineTransform t = w.getGraphicsConfiguration().getDefaultTransform();
            java.awt.Rectangle b = w.getGraphicsConfiguration().getBounds();

            double sx = t.getScaleX(), sy = t.getScaleY();
            int x = (int) Math.round(b.x * sx + (p.x - b.x) * sx), y = (int) Math.round(b.y * sy + (p.y - b.y) * sy);
            boolean max = (w.getExtendedState() & JFrame.MAXIMIZED_BOTH) == JFrame.MAXIMIZED_BOTH;
            return new int[] { x, y, (int) Math.round(w.getContentPane().getWidth() * sx), (int) Math.round(w.getContentPane().getHeight() * sy), max ? 1 : 0 };
        } catch (Throwable e) { return null; }
    }

    static void hide() {
        gone = true;
        Plink.hush();
        SwingUtilities.invokeLater(() -> {
            if (tick != null) { tick.stop(); tick = null; }
            if (win != null) { win.dispose(); win = null; }
        });
    }

    static void load() throws Exception {
        BufferedImage im;
        try (InputStream in = UpdateSplash.class.getResourceAsStream(wide() ? Rube.LOGO : "/assets/openhouse/gui/splash_icon.png")) { im = javax.imageio.ImageIO.read(in); }
        iw = im.getWidth(); ih = im.getHeight();
        col = new int[iw * ih];
        for (int y = 0; y < ih; y++) for (int x = 0; x < iw; x++) {
            int c = im.getRGB(x, y);
            col[y * iw + x] = (c >>> 24) > 128 ? (c | 0xFF000000) : 0;
        }
        shards = ShardCut.cut(col, iw, ih, rnd);
        try (InputStream in = UpdateSplash.class.getResourceAsStream(Rube.LOGO)) { if (in != null) rube_img = javax.imageio.ImageIO.read(in); } catch (Throwable ignored) { }
        int n = shards.size();
        at = new long[n];
        java.util.Arrays.fill(at, -1);
        cx = new float[n]; cy = new float[n];
        for (int k = 0; k < n; k++) {
            int[] sh = shards.get(k);
            for (int q : sh) { cx[k] += q % iw + 0.5f; cy[k] += q / iw + 0.5f; }
            cx[k] /= sh.length; cy[k] /= sh.length;
        }
        from = new float[n][];
        font();
    }

    static void font() {
        try (InputStream in = UpdateSplash.class.getResourceAsStream("/assets/minecraft/textures/gui/font/default/font_00.png")) {
            if (in != null) {
                BufferedImage f = javax.imageio.ImageIO.read(in);
                glyph = new boolean[256][64];
                gw = new int[256];
                for (int ch = 0; ch < 256; ch++) {
                    int bx = (ch % 16) * 16, by = (ch / 16) * 16, w = 0;
                    for (int y = 0; y < 8; y++) for (int x = 0; x < 8; x++)
                        if ((f.getRGB(bx + x * 2, by + y * 2) >>> 24) > 0) { glyph[ch][y * 8 + x] = true; w = Math.max(w, x + 1); }
                    gw[ch] = ch == ' ' ? 3 : w;
                }
            }
        } catch (Throwable ignored) { }
    }

    static void paint_it(Graphics2D g, int w, int h) {
        long now = System.currentTimeMillis();
        g.setColor(new Color(Splash.BG));
        g.fillRect(0, 0, w, h);
        boolean wide = wide();
        int px = Math.max(2, wide ? (int) Math.min(w * 0.46f / iw, h * 0.42f / ih) : (int) (Math.min(w, h) * 0.42f / Math.max(iw, ih)));
        float ox = Math.round((w - iw * px) / 2f), oy = Math.round(h * 0.42f - ih * px / 2f);
        int n = shards.size();
        boolean fading = rube_off > 0 && now - rube_off < RUBE_FADE;
        if (!wide && (rube || fading) && rube_img != null) {

            int sc = Math.max(1, Math.round(ih * px * 0.55f / rube_img.getHeight()));
            int lw = rube_img.getWidth() * sc, lh = rube_img.getHeight() * sc;
            Graphics2D g2 = (Graphics2D) g.create();
            if (fading) g2.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 1f - (now - rube_off) / (float) RUBE_FADE));
            g2.drawImage(rube_img, Math.round(w / 2f - lw / 2f), Math.round(oy + ih * px / 2f - lh / 2f), lw, lh, null);
            g2.dispose();
        }
        float ifrac = wide ? frac : rube || fading ? 0 : (frac - icon_from) / Math.max(0.05f, 1f - icon_from);
        int want = Math.round(Math.max(0f, Math.min(1f, ifrac * 1.05f)) * n);
        for (int i = 0; i < want; i++) if (at[i] < 0) {
            at[i] = now + rnd.nextInt(90);
            double a = Math.atan2(cy[i] - ih / 2f, cx[i] - iw / 2f) + Math.toRadians(rnd.nextInt(41) - 20);
            float d = Math.max(w, h) * 0.7f;
            from[i] = new float[] { (float) Math.cos(a) * d, (float) Math.sin(a) * d, (rnd.nextBoolean() ? 1 : -1) * (float) Math.toRadians(25 + rnd.nextInt(50)) };
            Plink.plink(shards.get(i).length / ShardCut.big, at[i] + FLY);
        }

        for (int pass = 0; pass < 3; pass++) {
            if (pass == 2) words(g, w, h, px, oy);
            for (int i = 0; i < n; i++) {
                if (at[i] < 0 || now < at[i]) continue;
                long age = now - at[i];
                int st = age < FLY ? 2 : age < FLY + 300 ? 1 : 0;
                if (st != pass) continue;
                float white = st == 1 ? (float) Math.sin(Math.PI * (age - FLY) / 300.0) * 0.8f : 0;
                if (st != 2) {

                    for (int q : shards.get(i)) {
                        int c = col[q];
                        int r = (c >> 16) & 255, gg = (c >> 8) & 255, b = c & 255;
                        r += (int) ((255 - r) * white); gg += (int) ((255 - gg) * white); b += (int) ((255 - b) * white);
                        g.setColor(new Color(r, gg, b));
                        g.fillRect((int) ox + (q % iw) * px, (int) oy + (q / iw) * px, px, px);
                    }
                    continue;
                }
                Graphics2D g2 = (Graphics2D) g.create();
                float sx = ox + cx[i] * px, sy = oy + cy[i] * px;
                if (st == 2) {
                    float t = age / (float) FLY, e = 1 - (1 - t) * (1 - t) * (1 - t);
                    g2.translate(sx + from[i][0] * (1 - e), sy + from[i][1] * (1 - e));
                    g2.rotate(from[i][2] * (1 - e));
                } else g2.translate(sx, sy);
                for (int q : shards.get(i)) {
                    int c = col[q];
                    int r = (c >> 16) & 255, gg = (c >> 8) & 255, b = c & 255;
                    r += (int) ((255 - r) * white); gg += (int) ((255 - gg) * white); b += (int) ((255 - b) * white);
                    g2.setColor(new Color(r, gg, b));

                    int pad = st == 2 ? 1 : 0;
                    g2.fillRect(Math.round((q % iw + 0.5f - cx[i]) * px - px / 2f), Math.round((q / iw + 0.5f - cy[i]) * px - px / 2f), px + pad, px + pad);
                }
                g2.dispose();
            }
        }
    }

    static void words(Graphics2D g, int w, int h, int px, float oy) {
        int ui = Math.max(1, Math.min(w / 320, h / 240));
        float bw = Math.min(w * 0.5f, 240f * ui), bh = 3f * ui, bx = (w - bw) / 2f, by = oy + ih * px + 12f * ui;

        boolean wide = wide(), logo = !wide && (rube || rube_off > 0 && System.currentTimeMillis() - rube_off < RUBE_FADE);
        if (!logo) {
            float f = Math.max(0f, Math.min(1f, wide ? frac : (frac - icon_from) / Math.max(0.05f, 1f - icon_from)));
            rect(g, bx - ui, by - ui, bw + 2 * ui, bh + 2 * ui, Splash.EDGE);
            rect(g, bx, by, bw, bh, Splash.TRACK);
            rect(g, bx, by, bw * f, bh, Splash.BAR);
        }
        if (glyph == null) return;
        String t = what, v = ver == null ? "" : ver;
        float tw = (width(t) + width(v)) * ui, tx = w / 2f - tw / 2f, ty = h - 18f * ui;
        text_rube(g, t, tx, ty, ui, Splash.TXT);
        text(g, v, tx + width(t) * ui, ty, ui, 0xCF4729);
    }

    static final int BETA_BLUE = 0x7C9BE6;
    static void text_rube(Graphics2D g, String s, float x, float y, int ui, int c) {
        int at = s.indexOf("RUBE (Beta)");
        if (at < 0) { text(g, s, x, y, ui, c); return; }
        at += 5;
        String a = s.substring(0, at), b = s.substring(at + 6);
        text(g, a, x, y, ui, c);
        text(g, "(Beta)", x + width(a) * ui, y, ui, BETA_BLUE);
        text(g, b, x + width(a + "(Beta)") * ui, y, ui, c);
    }

    static void rect(Graphics2D g, float x, float y, float w, float h, int c) {
        if (w <= 0 || h <= 0) return;
        g.setColor(new Color(c));
        g.fillRect(Math.round(x), Math.round(y), Math.round(w), Math.round(h));
    }

    static int width(String s) {
        int w = 0;
        for (int i = 0; i < s.length(); i++) { char ch = s.charAt(i); w += gw[ch < 256 ? ch : '?'] + 1; }
        return w;
    }

    static void text(Graphics2D g, String s, float x, float y, int ui, int c) {
        g.setColor(new Color(c));
        for (int i = 0; i < s.length(); i++) {
            int ch = s.charAt(i) < 256 ? s.charAt(i) : '?';
            for (int row = 0; row < 8; row++) for (int cx = 0; cx < 8; cx++)
                if (glyph[ch][row * 8 + cx]) g.fillRect(Math.round(x + cx * ui), Math.round(y + row * ui), ui, ui);
            x += (gw[ch] + 1) * ui;
        }
    }

    static void note(String s) {
        try { OpenHouseMod.LOG.info(s); } catch (Throwable t) { System.out.println("[openhouse] " + s); }
    }

    public static void swap_show(String v) {
        title = "Better than Adventure! - " + (wide() ? "RUBE" : "OH") + " update";
        what = "Starting again on " + name() + " "; ver = v == null || v.isEmpty() ? null : v; frac = 0;
        show_soon();

        long until = System.currentTimeMillis() + 4000;
        while (System.currentTimeMillis() < until) {
            JFrame w = win;
            if (w != null && w.isShowing()) break;
            try { Thread.sleep(15); } catch (InterruptedException e) { return; }
        }
        try { SwingUtilities.invokeAndWait(() -> { JFrame w = win; if (w != null) w.getRootPane().paintImmediately(0, 0, w.getWidth(), w.getHeight()); }); } catch (Exception ignored) { }
        try { Thread.sleep(60); } catch (InterruptedException ignored) { }
    }

    public static boolean swap_follow(File h, Process p) {
        kid = p;
        long t0 = System.currentTimeMillis();
        boolean ok = false;
        while (true) {
            if (new File(h.getPath() + ".ready").isFile()) { ok = true; break; }
            if (!p.isAlive()) { note("the updated game stopped before it was up, exit " + p.exitValue()); break; }

            if (new File(h.getPath() + ".stuck").isFile() || System.currentTimeMillis() - t0 > 600_000L) break;
            String[] m = mirror(h);

            float f = 0.6f * (1f - (float) Math.exp(-(System.currentTimeMillis() - t0) / 12000.0));
            if (m != null) {
                try { f = Math.max(f, 0.25f + 0.75f * Float.parseFloat(m[0])); } catch (NumberFormatException ignored) { }
                what = m[1]; ver = m.length > 2 && !m[2].isEmpty() ? m[2] : null;
            }
            frac = Math.max(frac, f);
            try { Thread.sleep(80); } catch (InterruptedException e) { break; }
        }
        if (p.isAlive()) {
            frac = 1;
            put_here(h);
            let_front();
            if (ok) Plink.chime(Plink.DONE, System.currentTimeMillis());
            try { new File(h.getPath() + ".closed").createNewFile(); } catch (Exception ignored) { }
            for (int i = 0; i < 100 && h.isFile() && p.isAlive(); i++) try { Thread.sleep(50); } catch (InterruptedException ignored) { }
            try { Thread.sleep(150); } catch (InterruptedException ignored) { }
        }
        hide();
        Plink.drain(1500);
        return ok;
    }

    static void put_here(File h) {
        int[] g = UpdateSplash.geometry();
        if (h == null || g == null) return;
        if (full) g = new int[] { -1, -1, -1, -1, 0 };
        try { Files.write(h.toPath(), (ProcessHandle.current().pid() + " " + g[0] + " " + g[1] + " " + g[2] + " " + g[3] + " " + g[4] + (full ? " 1" : " 0")).getBytes(StandardCharsets.UTF_8)); } catch (Exception ignored) { }
    }

    static void let_front() {
        try {
            if (!System.getProperty("os.name", "").toLowerCase().contains("win")) return;
            long fn = org.lwjgl.system.windows.User32.getLibrary().getFunctionAddress("AllowSetForegroundWindow");
            if (fn != 0) org.lwjgl.system.JNI.callI(-1, fn);
        } catch (Throwable ignored) { }
    }

    static String[] mirror(File h) {
        try {
            File f = new File(h.getPath() + ".splash");
            if (!f.isFile()) return null;
            String s = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
            String[] a = s.split("\t", -1);
            return a.length >= 2 ? a : null;
        } catch (Exception e) { return null; }
    }
}
