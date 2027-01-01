package openhouse.mod;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Random;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL41;

public final class Splash {
    private Splash() { }

    static volatile boolean done, broke, in_frame;
    static boolean ready, vsync_off;
    static Thread main;
    static long last;
    static int steps, frames;
    static long t_start, est = -1;
    static String what = "Starting up", key;
    static boolean sounds, dinged;

    static final long FLY = 900, PULSE = 380;

    static final int BG = 0xFFFFFF, TXT = 0x5E504A, BAR = 0xF37536, EDGE = 0xD9C7B5, TRACK = 0xF5EEE7;

    static int iw, ih;
    static final boolean wide = openhouse.gate.Face.rube();
    static int[] col;
    static final List<Shard> shards = new ArrayList<>();
    static int launched;
    static long next_launch;
    static final Random rnd = new Random();

    static final class Shard {
        int[] xs, ys;
        float cx, cy, sx, sy, rot0, wob;
        long at = -1;
    }

    static boolean[][] glyph;
    static int[] gw;

    static int prog, vao, vbo;
    static FloatBuffer fb = BufferUtils.createFloatBuffer(5 * 6 * 4096);
    static int nv;

    public static void start(Minecraft mc) {
        if (main != null) return;
        main = Thread.currentThread();
        t_start = System.currentTimeMillis();
        draw(mc, true);
    }

    public static void frame() {
        if (in_frame || done) return;
        if (held > 0 && Thread.currentThread() == main) {

            long t0 = System.currentTimeMillis();
            final_run = true;
            try {
                List<Throwable> errs = new ArrayList<>();
                Minecraft.getMinecraft().textureManager.refreshTextures(errs);
                for (Throwable e : errs) OpenHouseMod.LOG.warn("texture reload: {}", e.toString());
            } catch (Throwable e) {
                OpenHouseMod.LOG.warn("texture reload failed", e);
            } finally { final_run = false; }
            OpenHouseMod.LOG.info("{} texture reloads during startup done as one ({} ms)", held, System.currentTimeMillis() - t0);
            held = 0;
        }
        in_frame = true;
    }

    static final boolean ONE = !"false".equals(System.getProperty("openhouse.onereload"));
    static int held;
    static boolean final_run;
    public static boolean hold() {
        if (!ONE || done || in_frame || final_run || broke_hold || main == null || Thread.currentThread() != main) return false;
        held++;
        step("Waiting to reload textures");
        return true;
    }
    static boolean broke_hold;

    public static void over() {
        if (done) return;
        done = true;
        in_frame = false;

        if (sounds && !dinged && launched > 0) { dinged = true; Plink.hush(); Plink.chime(Plink.DONE, System.currentTimeMillis()); }
        if (main == null) return;
        OpenHouseMod.LOG.info("loading screen: {} frames, {} ms", frames, System.currentTimeMillis() - t_start);
        try { if (vsync_off) { Boolean v = vsync_pref(Minecraft.getMinecraft()); if (v != null) Minecraft.getMinecraft().gameWindow.setVsync(v); } } catch (Throwable ignored) { }
        try {
            if (ready) { GL41.glDeleteBuffers(vbo); GL41.glDeleteVertexArrays(vao); GL41.glDeleteProgram(prog); }
        } catch (Throwable ignored) { }

        if (key != null && t_start > 0) {
            try {
                File f = new File(OpenHouseMod.dataDir(), "splash.properties");
                Properties p = new Properties();
                if (f.isFile()) try (InputStream in = new java.io.FileInputStream(f)) { p.load(in); }
                p.setProperty(key, String.valueOf(System.currentTimeMillis() - t_start));
                try (java.io.OutputStream o = new java.io.FileOutputStream(f)) { p.store(o, null); }
            } catch (Throwable ignored) { }
        }
    }

    static Boolean vsync_pref(Minecraft mc) {
        try { Object o = Class.forName("net.minecraft.client.option.GameSettings").getField("ENABLE_VSYNC").get(null); return (Boolean) o.getClass().getField("value").get(o); } catch (Throwable ignored) { }
        try { Object gs = mc.getClass().getField("gameSettings").get(mc); Object o = gs.getClass().getField("enableVsync").get(gs); return (Boolean) o.getClass().getField("value").get(o); } catch (Throwable ignored) { }
        return null;
    }

    public static void step(String w) {
        if (done || main == null) return;
        if (Thread.currentThread() != main) return;
        steps++;
        if (w != null) what = w;
        draw(Minecraft.getMinecraft(), false);
    }

    public static void tick(Minecraft mc) { if (!done && main != null) draw(mc, false); }

    static final Map<String, String> names = new HashMap<>();

    public static String mod_of(String path) {
        if (path == null) return null;
        String p = path.startsWith("/") ? path.substring(1) : path;
        if (!p.startsWith("assets/")) return null;
        int a = 7, b = p.indexOf('/', a);
        if (b < 0) return null;
        return mod_name(p.substring(a, b));
    }

    public static String mod_name(String ns) {
        if (ns == null || ns.isEmpty()) return null;
        return names.computeIfAbsent(ns, n -> n.equals("minecraft") ? "Better than Adventure!"
                : FabricLoader.getInstance().getModContainer(n).map(c -> c.getMetadata().getName()).orElse(n));
    }

    static void draw(Minecraft mc, boolean force) {
        if (done || broke || in_frame || mc == null || mc.gameWindow == null || Thread.currentThread() != main) return;
        long now = System.currentTimeMillis();
        if (!force && now - last < 33) return;
        last = now;
        try {
            if (!ready) init(mc);
            paint(mc, now);
            frames++;
        } catch (Throwable e) {

            broke = true;
            OpenHouseMod.LOG.info("no loading screen: {}", e.toString());
        }
    }

    static void init(Minecraft mc) throws Exception {
        BufferedImage im;
        try (InputStream in = Splash.class.getResourceAsStream(wide ? Rube.LOGO : "/assets/openhouse/gui/splash_icon.png")) { im = javax.imageio.ImageIO.read(in); }
        iw = im.getWidth(); ih = im.getHeight();
        col = new int[iw * ih];
        for (int y = 0; y < ih; y++) for (int x = 0; x < iw; x++) {
            int c = im.getRGB(x, y);
            col[y * iw + x] = (c >>> 24) > 128 ? (c | 0xFF000000) : 0;
        }
        cut();
        try (InputStream in = Splash.class.getResourceAsStream("/assets/minecraft/textures/gui/font/default/font_00.png")) {
            if (in != null) font(javax.imageio.ImageIO.read(in));
        } catch (Throwable ignored) { }

        StringBuilder k = new StringBuilder();
        FabricLoader.getInstance().getAllMods().stream().map(c -> c.getMetadata().getId() + "@" + c.getMetadata().getVersion().getFriendlyString())
                .sorted().forEach(s -> k.append(s).append(','));
        key = Integer.toHexString(k.toString().hashCode());
        try {
            File f = new File(OpenHouseMod.dataDir(), "splash.properties");
            if (f.isFile()) {
                Properties p = new Properties();
                try (InputStream in = new java.io.FileInputStream(f)) { p.load(in); }
                String v = p.getProperty(key);
                if (v != null) est = Math.max(1, Long.parseLong(v.trim()));
            }
        } catch (Throwable ignored) { }

        long few = FabricLoader.getInstance().getAllMods().stream().filter(c -> c.getOrigin().getKind() == net.fabricmc.loader.api.metadata.ModOrigin.Kind.PATH
                && c.getContainingMod().isEmpty() && !c.getMetadata().getId().matches("minecraft|java|fabricloader|openhouse|mixinextras")).count();
        sounds = Handoff.FILE.isEmpty();
        if (few <= 4 || (est > 0 && est < 1500)) {
            sounds = false;
            long t = System.currentTimeMillis() - FLY - PULSE - 1;
            for (Shard sd : shards) sd.at = t;
            launched = shards.size();
        }
        gl_init();

        try { if (vsync_pref(mc) != null) { mc.gameWindow.setVsync(false); vsync_off = true; } } catch (Throwable ignored) { }
        ready = true;
    }

    static void cut() {
        for (int[] mine : ShardCut.cut(col, iw, ih, rnd)) {
            Shard s = new Shard();
            s.xs = new int[mine.length]; s.ys = new int[mine.length];
            float sx = 0, sy = 0;
            for (int q = 0; q < mine.length; q++) { s.xs[q] = mine[q] % iw; s.ys[q] = mine[q] / iw; sx += s.xs[q] + 0.5f; sy += s.ys[q] + 0.5f; }
            s.cx = sx / mine.length; s.cy = sy / mine.length;
            shards.add(s);
        }
    }

    static void font(BufferedImage im) {
        glyph = new boolean[256][64];
        gw = new int[256];
        for (int ch = 0; ch < 256; ch++) {
            int bx = (ch % 16) * 16, by = (ch / 16) * 16, w = 0;
            for (int y = 0; y < 8; y++) for (int x = 0; x < 8; x++) {
                if ((im.getRGB(bx + x * 2, by + y * 2) >>> 24) > 0) { glyph[ch][y * 8 + x] = true; w = Math.max(w, x + 1); }
            }
            gw[ch] = ch == ' ' ? 3 : w;
        }
    }

    static int sh(int type, String src) {
        int s = GL41.glCreateShader(type);
        GL41.glShaderSource(s, src);
        GL41.glCompileShader(s);
        if (GL41.glGetShaderi(s, GL41.GL_COMPILE_STATUS) == 0) throw new IllegalStateException(GL41.glGetShaderInfoLog(s));
        return s;
    }

    static void gl_init() {
        int[] keep = save();
        try {
            int v = sh(GL41.GL_VERTEX_SHADER, "#version 150\nin vec2 p;\nin vec3 c;\nout vec3 k;\nuniform vec2 sz;\n"
                    + "void main() { k = c; gl_Position = vec4(p.x / sz.x * 2.0 - 1.0, 1.0 - p.y / sz.y * 2.0, 0.0, 1.0); }\n");
            int f = sh(GL41.GL_FRAGMENT_SHADER, "#version 150\nin vec3 k;\nout vec4 o;\nvoid main() { o = vec4(k, 1.0); }\n");
            prog = GL41.glCreateProgram();
            GL41.glAttachShader(prog, v); GL41.glAttachShader(prog, f);
            GL41.glBindAttribLocation(prog, 0, "p"); GL41.glBindAttribLocation(prog, 1, "c");
            GL41.glBindFragDataLocation(prog, 0, "o");
            GL41.glLinkProgram(prog);
            GL41.glDeleteShader(v); GL41.glDeleteShader(f);
            if (GL41.glGetProgrami(prog, GL41.GL_LINK_STATUS) == 0) throw new IllegalStateException(GL41.glGetProgramInfoLog(prog));
            vao = GL41.glGenVertexArrays();
            vbo = GL41.glGenBuffers();
            GL41.glBindVertexArray(vao);
            GL41.glBindBuffer(GL41.GL_ARRAY_BUFFER, vbo);
            GL41.glEnableVertexAttribArray(0);
            GL41.glEnableVertexAttribArray(1);
            GL41.glVertexAttribPointer(0, 2, GL41.GL_FLOAT, false, 20, 0);
            GL41.glVertexAttribPointer(1, 3, GL41.GL_FLOAT, false, 20, 8);
        } finally {
            put_back(keep);
        }
    }

    static final int[] ON = { GL41.GL_BLEND, GL41.GL_DEPTH_TEST, GL41.GL_CULL_FACE, GL41.GL_SCISSOR_TEST, GL41.GL_STENCIL_TEST };
    static final float[] clear_was = new float[4];
    static int rd_was, db_was;
    static final IntBuffer mask_was = BufferUtils.createIntBuffer(4), view_was = BufferUtils.createIntBuffer(4);
    static final java.nio.ByteBuffer cmask = BufferUtils.createByteBuffer(4);

    static int[] save() {
        int[] k = new int[4 + ON.length];
        k[0] = GL41.glGetInteger(GL41.GL_CURRENT_PROGRAM);
        k[1] = GL41.glGetInteger(GL41.GL_VERTEX_ARRAY_BINDING);
        k[2] = GL41.glGetInteger(GL41.GL_ARRAY_BUFFER_BINDING);
        k[3] = GL41.glGetInteger(GL41.GL_DRAW_FRAMEBUFFER_BINDING);
        rd_was = GL41.glGetInteger(GL41.GL_READ_FRAMEBUFFER_BINDING);
        db_was = GL41.glGetInteger(GL41.GL_DRAW_BUFFER);
        for (int i = 0; i < ON.length; i++) k[4 + i] = GL41.glIsEnabled(ON[i]) ? 1 : 0;
        GL41.glGetFloatv(GL41.GL_COLOR_CLEAR_VALUE, clear_was);
        view_was.clear(); GL41.glGetIntegerv(GL41.GL_VIEWPORT, view_was);
        cmask.clear(); GL41.glGetBooleanv(GL41.GL_COLOR_WRITEMASK, cmask);
        return k;
    }

    static void put_back(int[] k) {
        GL41.glUseProgram(k[0]);
        GL41.glBindVertexArray(k[1]);
        GL41.glBindBuffer(GL41.GL_ARRAY_BUFFER, k[2]);
        GL41.glBindFramebuffer(GL41.GL_DRAW_FRAMEBUFFER, k[3]);
        GL41.glBindFramebuffer(GL41.GL_READ_FRAMEBUFFER, rd_was);
        if (k[3] == 0) GL41.glDrawBuffer(db_was);
        for (int i = 0; i < ON.length; i++) { if (k[4 + i] != 0) GL41.glEnable(ON[i]); else GL41.glDisable(ON[i]); }
        GL41.glClearColor(clear_was[0], clear_was[1], clear_was[2], clear_was[3]);
        GL41.glViewport(view_was.get(0), view_was.get(1), view_was.get(2), view_was.get(3));
        GL41.glColorMask(cmask.get(0) != 0, cmask.get(1) != 0, cmask.get(2) != 0, cmask.get(3) != 0);
    }

    static void paint(Minecraft mc, long now) {
        int W = mc.gameWindow.getWidthPixels(), H = mc.gameWindow.getHeightPixels();
        if (W <= 0 || H <= 0) return;
        int ui = Math.max(1, Math.min(W / 320, H / 240));
        int px = Math.max(2, wide ? (int) Math.min(W * 0.46f / iw, H * 0.42f / ih) : (int) (Math.min(W, H) * 0.42f / Math.max(iw, ih)));
        float ox = Math.round((W - iw * px) / 2f), oy = Math.round(H * 0.42f - ih * px / 2f);

        long el = now - t_start;
        float frac = est > 0 ? Math.min(0.98f, el / (float) est) : 1f - (float) Math.exp(-el / 6000.0);
        mirror(now, frac);
        Handoff.keep_hidden();

        int n_all = shards.size();
        long span = Math.max(0, (long) (est * 0.92f) - FLY);
        int want = est > 0 ? (span == 0 ? n_all : (int) Math.min(n_all, (el * n_all) / span + 1)) : Math.round(frac * n_all);

        while (launched < want) {
            Shard s = shards.get(launched++);
            int behind = want - launched;
            next_launch = Math.max(now, next_launch + Math.max(1, Math.min(70, 400 / (behind + 1))));
            s.at = est > 0 ? t_start + (span * (launched - 1)) / n_all : next_launch;

            double a = Math.atan2(s.cy - ih / 2f, s.cx - iw / 2f) + Math.toRadians(rnd.nextInt(41) - 20);
            float d = Math.max(W, H) * (0.6f + rnd.nextFloat() * 0.2f);
            s.sx = (float) Math.cos(a) * d; s.sy = (float) Math.sin(a) * d;
            s.rot0 = (rnd.nextBoolean() ? 1 : -1) * (float) Math.toRadians(25 + rnd.nextInt(50));
            s.wob = (rnd.nextFloat() - 0.5f) * px * 6;
            if (sounds) {

                long land = s.at + FLY;
                if (land > now - 150) Plink.plink(s.xs.length / ShardCut.big, land);
                if (launched == n_all && !dinged) { dinged = true; Plink.chime(Plink.DONE, Math.max(land, now) + 150); }
            }
        }

        nv = 0;
        fb.clear();

        shard_pass(0, now, ox, oy, px);
        shard_pass(1, now, ox, oy, px);

        if (est > 0) {
            float bw = Math.min(W * 0.5f, 240f * ui), bh = 3f * ui, bx = (W - bw) / 2f, by = oy + ih * px + 12f * ui;
            rect(bx - ui, by - ui, bw + 2 * ui, bh + 2 * ui, EDGE);
            rect(bx, by, bw, bh, TRACK);
            rect(bx, by, bw * frac, bh, BAR);
        }
        if (glyph != null) {
            String t = what;
            int max = (W - 16 * ui) / ui;
            while (t.length() > 4 && width(t) > max) t = t.substring(0, t.length() - 4) + "...";

            float tx = W / 2f - width(t) * ui / 2f, ty = H - 18f * ui;
            if (t.startsWith("Loading ")) {
                text("Loading ", tx, ty, ui, TXT);
                text(t.substring(8), tx + width("Loading ") * ui, ty, ui, 0xCF4729);
            } else text(t, tx, ty, ui, kind_col(t));
        }

        shard_pass(2, now, ox, oy, px);

        int[] keep = save();
        try {
            GL41.glBindFramebuffer(GL41.GL_FRAMEBUFFER, 0);
            GL41.glDrawBuffer(GL41.GL_BACK);
            for (int o : ON) GL41.glDisable(o);
            GL41.glColorMask(true, true, true, true);
            GL41.glViewport(0, 0, W, H);
            GL41.glClearColor(((BG >> 16) & 255) / 255f, ((BG >> 8) & 255) / 255f, (BG & 255) / 255f, 1f);
            GL41.glClear(GL41.GL_COLOR_BUFFER_BIT);
            GL41.glUseProgram(prog);
            GL41.glUniform2f(GL41.glGetUniformLocation(prog, "sz"), W, H);
            GL41.glBindVertexArray(vao);
            GL41.glBindBuffer(GL41.GL_ARRAY_BUFFER, vbo);
            fb.flip();
            GL41.glBufferData(GL41.GL_ARRAY_BUFFER, fb, GL41.GL_STREAM_DRAW);
            GL41.glDrawArrays(GL41.GL_TRIANGLES, 0, nv);
        } finally {
            put_back(keep);
        }
        GLFW.glfwSwapBuffers(mc.gameWindow.getHandle());
        GLFW.glfwPollEvents();
    }

    static void shard_pass(int pass, long now, float ox, float oy, int px) {

        for (int i = 0; i < launched; i++) {
            Shard s = shards.get(i);
            long age = now - s.at;
            if (age < 0) continue;
            int st = age < FLY ? 2 : age < FLY + PULSE ? 1 : 0;
            if (st != pass) continue;
            float dx = 0, dy = 0, rot = 0, white = 0;
            if (st == 2) {
                float t = age / (float) FLY, e = 1 - (1 - t) * (1 - t) * (1 - t);
                float sway = (float) Math.sin(t * Math.PI) * s.wob * (1 - t);
                float len = (float) Math.hypot(s.sx, s.sy);
                dx = s.sx * (1 - e) + (len > 0 ? -s.sy / len * sway : 0);
                dy = s.sy * (1 - e) + (len > 0 ? s.sx / len * sway : 0);
                rot = s.rot0 * (1 - e);
            } else if (st == 1) {
                white = (float) Math.sin(Math.PI * (age - FLY) / PULSE) * 0.8f;
            }
            float scx = ox + s.cx * px + dx, scy = oy + s.cy * px + dy;
            float cs = (float) Math.cos(rot), sn = (float) Math.sin(rot);
            for (int q = 0; q < s.xs.length; q++) {
                int c = col[s.ys[q] * iw + s.xs[q]];
                float r = ((c >> 16) & 255) / 255f, g = ((c >> 8) & 255) / 255f, b = (c & 255) / 255f;
                r += (1 - r) * white; g += (1 - g) * white; b += (1 - b) * white;

                if (st != 2) { rquad(ox + s.xs[q] * px, oy + s.ys[q] * px, 1, 0, 0, 0, px, px, r, g, b); continue; }
                float x0 = (s.xs[q] - s.cx) * px, y0 = (s.ys[q] - s.cy) * px, x1 = x0 + px, y1 = y0 + px;
                rquad(scx, scy, cs, sn, x0, y0, x1, y1, r, g, b);
            }
        }
    }

    static void room(int verts) {
        if (fb.remaining() >= verts * 5) return;
        FloatBuffer n = BufferUtils.createFloatBuffer(Math.max(fb.capacity() * 2, fb.position() + verts * 5));
        fb.flip(); n.put(fb); fb = n;
    }

    static void vert(float x, float y, float r, float g, float b) { fb.put(x).put(y).put(r).put(g).put(b); nv++; }

    static void rquad(float cx, float cy, float cs, float sn, float x0, float y0, float x1, float y1, float r, float g, float b) {
        room(6);
        float ax = cx + x0 * cs - y0 * sn, ay = cy + x0 * sn + y0 * cs;
        float bx = cx + x1 * cs - y0 * sn, by = cy + x1 * sn + y0 * cs;
        float qx = cx + x1 * cs - y1 * sn, qy = cy + x1 * sn + y1 * cs;
        float dx = cx + x0 * cs - y1 * sn, dy = cy + x0 * sn + y1 * cs;
        vert(ax, ay, r, g, b); vert(bx, by, r, g, b); vert(qx, qy, r, g, b);
        vert(ax, ay, r, g, b); vert(qx, qy, r, g, b); vert(dx, dy, r, g, b);
    }

    static void rect(float x, float y, float w, float h, int c) {
        if (w <= 0 || h <= 0) return;
        rquad(x, y, 1, 0, 0, 0, w, h, ((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f);
    }

    static long mirrored;
    static void mirror(long now, float frac) {
        if (Handoff.FILE.isEmpty() || now - mirrored < 150) return;
        mirrored = now;
        String t = what, plain = t, red = "";
        if (t.startsWith("Loading ")) { plain = "Loading "; red = t.substring(8); }
        try {
            java.nio.file.Path f = new File(Handoff.FILE + ".splash").toPath(), tmp = new File(Handoff.FILE + ".splash.tmp").toPath();
            java.nio.file.Files.write(tmp, (frac + "\t" + plain + "\t" + red).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            java.nio.file.Files.move(tmp, f, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (Throwable ignored) { }
    }

    static int kind_col(String t) {
        if (t.startsWith("Stitching")) return 0x5C6641;
        if (t.startsWith("Generating")) return 0x702A30;
        if (t.startsWith("Setting up")) return 0x9C5518;
        if (t.startsWith("Reloading") || t.startsWith("Waiting")) return 0x8D4C30;
        return TXT;
    }

    static int width(String s) {
        int w = 0;
        for (int i = 0; i < s.length(); i++) { char ch = s.charAt(i); w += gw[ch < 256 ? ch : '?'] + 1; }
        return w;
    }

    static void text(String s, float x, float y, int ui, int c) {
        for (int i = 0; i < s.length(); i++) {
            int ch = s.charAt(i) < 256 ? s.charAt(i) : '?';
            boolean[] gl = glyph[ch];
            for (int row = 0; row < 8; row++) {
                int run = -1;
                for (int col8 = 0; col8 <= 8; col8++) {
                    boolean on = col8 < 8 && gl[row * 8 + col8];
                    if (on && run < 0) run = col8;
                    if (!on && run >= 0) { rect(x + run * ui, y + row * ui, (col8 - run) * ui, ui, c); run = -1; }
                }
            }
            x += (gw[ch] + 1) * ui;
        }
    }
}
