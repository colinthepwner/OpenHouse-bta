package openhouse.mod.beta.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.render.block.model.BlockModelStandard;
import net.minecraft.client.render.item.model.ItemModelStandard;
import net.minecraft.client.render.texture.Texture;
import net.minecraft.client.render.texture.stitcher.AtlasStitcher;
import net.minecraft.client.render.texture.stitcher.IconCoordinate;
import net.minecraft.client.render.texture.stitcher.TextureRegistry;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.ml.ModLoader;
import openhouse.vt.BetaTex;
import org.lwjgl.opengl.GL41;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;

public final class Pages {
    private Pages() { }

    public static final int TERRAIN = 0, ITEMS = 1, PARTICLES = 2;

    static final class Sheet {
        final int kind, page;
        int tex, cell;
        long stamp = -1;
        boolean used;
        boolean[] moves = new boolean[256];
        Sheet(int k, int p) { kind = k; page = p; }
    }
    static final Map<Integer, Sheet> sheets = new HashMap<>();
    static final Map<Integer, Sheet> by_tex = new HashMap<>();
    static final Map<Integer, String> paths = new HashMap<>();

    static int bound;

    public static int on = -1;
    static int on() { return on >= 0 ? on : ask(); }
    static int ask() { return on = GL41.glGetInteger(GL41.GL_TEXTURE_BINDING_2D); }

    public static int kind_of(String p) {
        if (p == null) return -1;
        if (p.endsWith("terrain.png") && p.lastIndexOf('/') <= 0) return TERRAIN;
        if (p.endsWith("gui/items.png")) return ITEMS;
        if (p.endsWith("particles.png") && p.lastIndexOf('/') <= 0) return PARTICLES;
        return -1;
    }

    static final int[] SMOKE = { 0, 1, 2, 3, 4, 5, 6, 7 };
    static String particle(int s) {
        if (s < SMOKE.length) return "minecraft:particle/puff_" + s;
        if (s >= 19 && s <= 22) return "minecraft:particle/splash_rain_" + (s - 19);
        switch (s) {
            case 16: case 17: return "minecraft:particle/splash_rain_" + (s - 16);
            case 32: return "minecraft:particle/bubble";
            case 33: return "minecraft:particle/bobber";
            case 48: return "minecraft:particle/fire";
            case 49: return "minecraft:particle/bubble_lava";
            case 64: return "minecraft:particle/note";
            case 80: return "minecraft:particle/heart";
            default: return null;
        }
    }

    static IconCoordinate[][] icons = new IconCoordinate[3][];
    static int icons_ver = -1;
    static IconCoordinate icon(int kind, int slot) {
        if (slot < 0) return null;
        if (icons_ver != ModLoader.tex_ver) { icons = new IconCoordinate[3][]; icons_ver = ModLoader.tex_ver; }
        IconCoordinate[] a = icons[kind];
        if (a == null || slot >= a.length) {
            IconCoordinate[] b = new IconCoordinate[Math.max(256, (slot / 256 + 1) * 256)];
            if (a != null) System.arraycopy(a, 0, b, 0, a.length);
            icons[kind] = a = b;
        }
        IconCoordinate c = a[slot];
        if (c == null) {
            String k = kind == PARTICLES ? particle(slot) : kind == ITEMS ? ModLoader.ITEMS.get(slot) : ModLoader.TERRAIN.get(slot);
            if (k == null && kind != PARTICLES) k = kind == ITEMS ? Vanilla.items(slot) : Vanilla.terrain(slot);
            if (k != null) c = a[slot] = TextureRegistry.getTexture(k);
        }
        return c;
    }
    static IconCoordinate icon_or_pink(int kind, int slot) {
        IconCoordinate c = icon(kind, slot);
        return c != null ? c : kind == ITEMS ? ItemModelStandard.ITEM_TEXTURE_UNASSIGNED : BlockModelStandard.BLOCK_TEXTURE_UNASSIGNED;
    }

    static boolean flows(int slot) { return slot == 206 || slot == 207 || slot == 222 || slot == 223 || slot == 238 || slot == 239 || slot == 254 || slot == 255; }
    static boolean flows(int slot, IconCoordinate c) { return flows(slot) && c != null && c.namespaceId.value().endsWith("/flowing"); }

    static final Map<String, IconCoordinate> whole = new HashMap<>();
    static IconCoordinate whole(int tex) {
        String p = paths.get(tex);
        if (p == null) return null;
        return whole.computeIfAbsent(p, k -> {
            String n = BetaTex.name(k);
            for (String id : ModLoader.mod_ids()) {
                String key = BetaTex.ns(id) + ":block/" + n;
                if (TextureRegistry.hasTexture(key)) return TextureRegistry.getTexture(key);
            }
            Beta.gap("a chunk drawn with " + k);
            return null;
        });
    }

    static final Map<Integer, java.util.Optional<IconCoordinate>> cells = new HashMap<>();
    static IconCoordinate cell(int tex, int slot) {
        String p = paths.get(tex);
        if (p == null) return null;
        return cells.computeIfAbsent(tex << 8 | slot, k -> java.util.Optional.ofNullable(cell_of(p, slot))).orElse(null);
    }
    static IconCoordinate cell_of(String path, int slot) {
        for (String id : ModLoader.mod_ids()) {
            String key = BetaTex.ns(id) + ":block/" + BetaTex.cell(path, slot);
            if (TextureRegistry.hasTexture(key)) return TextureRegistry.getTexture(key);
        }
        return null;
    }

    static final Map<Integer, Integer> soft = new HashMap<>();

    public static int texture(String path) {
        if (path == null) return 0;
        boolean clamp = path.startsWith("%clamp%"), blur = path.startsWith("%blur%");
        if (clamp) path = path.substring(7);
        if (blur) path = path.substring(6);
        int k = kind_of(path);
        if (k >= 0) return sheet(k, 0).tex;
        if (Sheets.has(path)) return Sheets.id(path);
        String at = Vanilla.any_tex(path);
        Texture t = Minecraft.getMinecraft().textureManager.loadTexture(at);
        if (!t.isGenerated()) t.init();

        if (at.contains("/textures/entity/char/")) return half(t.id());
        paths.putIfAbsent(t.id(), path);
        if ((clamp || blur) && !Integer.valueOf(TextureRegistry.reloadGeneration).equals(soft.put(t.id(), TextureRegistry.reloadGeneration))) {
            int old = GL41.glGetInteger(GL41.GL_TEXTURE_BINDING_2D);
            GL41.glBindTexture(GL41.GL_TEXTURE_2D, t.id());
            if (clamp) { GL41.glTexParameteri(GL41.GL_TEXTURE_2D, GL41.GL_TEXTURE_WRAP_S, GL41.GL_CLAMP_TO_EDGE); GL41.glTexParameteri(GL41.GL_TEXTURE_2D, GL41.GL_TEXTURE_WRAP_T, GL41.GL_CLAMP_TO_EDGE); }
            if (blur) { GL41.glTexParameteri(GL41.GL_TEXTURE_2D, GL41.GL_TEXTURE_MIN_FILTER, GL41.GL_LINEAR); GL41.glTexParameteri(GL41.GL_TEXTURE_2D, GL41.GL_TEXTURE_MAG_FILTER, GL41.GL_LINEAR); }
            GL41.glBindTexture(GL41.GL_TEXTURE_2D, old);
        }
        return t.id();
    }

    static Sheet of(int tex) { return by_tex.get(tex); }

    public static boolean gl() { try { return org.lwjgl.opengl.GL.getCapabilities() != null; } catch (IllegalStateException e) { return false; } }

    public static int make() { return gl() ? GL41.glGenTextures() : 0; }
    public static void drop(int id) { Pack.flush(); if (by_tex.get(id) == null) { GL41.glDeleteTextures(id); paths.remove(id); on = -1; } }
    public static void fill(int id, int[] px, int w, int h, boolean blur, boolean clamp, boolean fresh) {
        Pack.flush();
        ByteBuffer b = ByteBuffer.allocateDirect(w * h * 4);
        for (int i = 0; i < w * h; i++) { int c = px[i]; b.put((byte) (c >> 16)).put((byte) (c >> 8)).put((byte) c).put((byte) (c >>> 24)); }
        b.flip();
        int old = GL41.glGetInteger(GL41.GL_TEXTURE_BINDING_2D), f = blur ? GL41.GL_LINEAR : GL41.GL_NEAREST, r = clamp ? GL41.GL_CLAMP_TO_EDGE : GL41.GL_REPEAT;
        GL41.glBindTexture(GL41.GL_TEXTURE_2D, id);
        GL41.glTexParameteri(GL41.GL_TEXTURE_2D, GL41.GL_TEXTURE_MIN_FILTER, f);
        GL41.glTexParameteri(GL41.GL_TEXTURE_2D, GL41.GL_TEXTURE_MAG_FILTER, f);
        GL41.glTexParameteri(GL41.GL_TEXTURE_2D, GL41.GL_TEXTURE_WRAP_S, r);
        GL41.glTexParameteri(GL41.GL_TEXTURE_2D, GL41.GL_TEXTURE_WRAP_T, r);
        if (fresh) GL41.glTexImage2D(GL41.GL_TEXTURE_2D, 0, GL41.GL_RGBA8, w, h, 0, GL41.GL_RGBA, GL41.GL_UNSIGNED_BYTE, b);
        else GL41.glTexSubImage2D(GL41.GL_TEXTURE_2D, 0, 0, 0, w, h, GL41.GL_RGBA, GL41.GL_UNSIGNED_BYTE, b);
        GL41.glBindTexture(GL41.GL_TEXTURE_2D, old);
    }

    public static int downloaded(String url) {
        int old = Brush.deep > 0 ? on() : ask();
        Minecraft mc = Minecraft.getMinecraft();
        boolean skin = false;
        if (mc.currentWorld != null) for (net.minecraft.core.entity.player.Player p : mc.currentWorld.players) skin |= url.equals(p.skinURL);
        boolean got = mc.textureManager.bindDownloadableTexture(url, null, skin ? net.minecraft.client.render.PlayerSkinParser.instanceSteve : null);
        Texture t = got ? mc.textureManager.downloadedTextures.get(url) : null;
        int id = t == null ? 0 : t.id();
        GL41.glBindTexture(GL41.GL_TEXTURE_2D, on = old);
        return id > 0 && skin ? half(id) : id;
    }

    public static BufferedImage image(String path) throws IOException {
        if (path == null) return null;
        if (path.startsWith("%clamp%")) path = path.substring(7);
        if (path.startsWith("%blur%")) path = path.substring(6);
        int k = kind_of(path);
        if (Sheets.has(path)) return Sheets.paint(path);
        if (k < 0) return read(Vanilla.any_tex(path));
        int cell = k == PARTICLES ? 8 : 16;
        BufferedImage o = new BufferedImage(cell * 16, cell * 16, BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = o.createGraphics();
        for (int i = 0; i < 256; i++) {
            IconCoordinate c = icon(k, i);
            BufferedImage p = c == null ? null : read("/assets/" + c.namespaceId.namespace() + "/textures/" + c.namespaceId.value() + ".png");
            if (p == null) continue;
            int w = Math.min(p.getWidth(), p.getHeight()), x = 0, y = 0;
            if (flows(i, c)) { w /= 2; x = (i & 1) * w; y = (i >> 4 & 1) * w; }
            int tx = i % 16 * cell, ty = i / 16 * cell;
            g.drawImage(p, tx, ty, tx + cell, ty + cell, x, y, x + w, y + w, null);
        }
        g.dispose();
        return o;
    }

    static final Map<String, URL> urls = new java.util.concurrent.ConcurrentHashMap<>();
    public static URL url(String path) throws IOException {
        if (!path.endsWith(".png")) return null;
        if (!Sheets.has(path) && kind_of(path) < 0) return Pages.class.getResource(Vanilla.any_tex(path));
        URL u = urls.get(path);
        if (u != null) return u;
        java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(image(path), "png", o);
        byte[] b = o.toByteArray();
        u = new URL(null, "beta:" + path, new java.net.URLStreamHandler() {
            @Override protected java.net.URLConnection openConnection(URL at) {
                return new java.net.URLConnection(at) {
                    @Override public void connect() { }
                    @Override public InputStream getInputStream() { return new java.io.ByteArrayInputStream(b); }
                    @Override public int getContentLength() { return b.length; }
                };
            }
        });
        urls.put(path, u);
        return u;
    }
    static BufferedImage read(String at) throws IOException { try (InputStream in = Pages.class.getResourceAsStream(at)) { return in == null ? null : javax.imageio.ImageIO.read(in); } }

    public static void bind(int tex) {
        if (tex < 0) return;
        bound = tex;

        if (Brush.mode == Brush.CHUNK) return;
        Sheet s = by_tex.get(tex);
        if (s != null) fresh(s);
        if (on == tex && Brush.deep > 0) return;
        GL41.glBindTexture(GL41.GL_TEXTURE_2D, tex);
        on = tex;
    }

    static final Map<Integer, int[]> halves = new HashMap<>();
    static int half(int tex) {
        int[] o = halves.computeIfAbsent(tex, k -> new int[]{ GL41.glGenTextures(), -1 });
        if (o[1] == TextureRegistry.reloadGeneration) return o[0];
        int old = GL41.glGetInteger(GL41.GL_TEXTURE_BINDING_2D);
        GL41.glBindTexture(GL41.GL_TEXTURE_2D, tex);
        int w = GL41.glGetTexLevelParameteri(GL41.GL_TEXTURE_2D, 0, GL41.GL_TEXTURE_WIDTH), h = GL41.glGetTexLevelParameteri(GL41.GL_TEXTURE_2D, 0, GL41.GL_TEXTURE_HEIGHT);
        GL41.glBindTexture(GL41.GL_TEXTURE_2D, old);
        if (w <= 0 || h != w) return tex;
        o[1] = TextureRegistry.reloadGeneration;
        fill(o[0], new int[w * h / 2], w, h / 2, false, false, true);
        blits(tex, o[0], () -> GL41.glBlitFramebuffer(0, 0, w, h / 2, 0, 0, w, h / 2, GL41.GL_COLOR_BUFFER_BIT, GL41.GL_NEAREST));
        return o[0];
    }

    static Sheet sheet(int kind, int page) {
        Sheet s = sheets.get(kind << 16 | page);
        if (s == null) {
            s = new Sheet(kind, page);
            s.tex = GL41.glGenTextures();
            sheets.put(kind << 16 | page, s);
            by_tex.put(s.tex, s);
        }
        if (Brush.mode == Brush.NOW) fresh(s);
        return s;
    }

    static int fbo_r, fbo_d;
    static void fresh(Sheet s) {
        s.used = true;
        long now = (long) TextureRegistry.reloadGeneration << 32 | ModLoader.tex_ver;
        AtlasStitcher atlas = TextureRegistry.worldAtlas;
        if (s.stamp == now || atlas.getAtlasWidth() == 0 || !atlas.colorTexture.isGenerated()) return;
        s.stamp = now;
        int cell = s.kind == PARTICLES ? 8 : 16;
        for (int i = 0; i < 256; i++) {
            IconCoordinate c = icon(s.kind, s.page * 256 + i);
            if (c != null) cell = Math.max(cell, Math.min(64, Integer.highestOneBit(flows(i, c) ? c.width / 2 : c.width)));
        }
        int old = GL41.glGetInteger(GL41.GL_TEXTURE_BINDING_2D);
        GL41.glBindTexture(GL41.GL_TEXTURE_2D, s.tex);
        if (cell != s.cell) {
            s.cell = cell;
            GL41.glTexParameteri(GL41.GL_TEXTURE_2D, GL41.GL_TEXTURE_MIN_FILTER, GL41.GL_NEAREST);
            GL41.glTexParameteri(GL41.GL_TEXTURE_2D, GL41.GL_TEXTURE_MAG_FILTER, GL41.GL_NEAREST);
            GL41.glTexParameteri(GL41.GL_TEXTURE_2D, GL41.GL_TEXTURE_MAX_LEVEL, 0);
        }
        GL41.glTexImage2D(GL41.GL_TEXTURE_2D, 0, GL41.GL_RGBA8, cell * 16, cell * 16, 0, GL41.GL_RGBA, GL41.GL_UNSIGNED_BYTE, ByteBuffer.allocateDirect(cell * cell * 256 * 4));
        GL41.glBindTexture(GL41.GL_TEXTURE_2D, old);
        Map<?, ?> live = Minecraft.getMinecraft().textureManager.dynamicTextures;
        for (int i = 0; i < 256; i++) {
            IconCoordinate c = icon(s.kind, s.page * 256 + i);
            s.moves[i] = c != null && live.containsKey(c.namespaceId);
        }
        copy(s, false);
    }

    static void copy(Sheet s, boolean only_moving) { blits(TextureRegistry.worldAtlas.colorTexture.id(), s.tex, () -> slots(s, only_moving)); }
    static void blits(int from, int to, Runnable what) { blits(() -> { ends(from, to); what.run(); }); }
    static void ends(int from, int to) {
        GL41.glFramebufferTexture2D(GL41.GL_READ_FRAMEBUFFER, GL41.GL_COLOR_ATTACHMENT0, GL41.GL_TEXTURE_2D, from, 0);
        GL41.glFramebufferTexture2D(GL41.GL_DRAW_FRAMEBUFFER, GL41.GL_COLOR_ATTACHMENT0, GL41.GL_TEXTURE_2D, to, 0);
    }
    static void blits(Runnable what) {
        int r = GL41.glGetInteger(GL41.GL_READ_FRAMEBUFFER_BINDING), d = GL41.glGetInteger(GL41.GL_DRAW_FRAMEBUFFER_BINDING);
        boolean sc = GL41.glIsEnabled(GL41.GL_SCISSOR_TEST);
        if (sc) GL41.glDisable(GL41.GL_SCISSOR_TEST);
        if (fbo_r == 0) { fbo_r = GL41.glGenFramebuffers(); fbo_d = GL41.glGenFramebuffers(); }
        GL41.glBindFramebuffer(GL41.GL_READ_FRAMEBUFFER, fbo_r);
        GL41.glBindFramebuffer(GL41.GL_DRAW_FRAMEBUFFER, fbo_d);
        what.run();
        GL41.glBindFramebuffer(GL41.GL_READ_FRAMEBUFFER, r);
        GL41.glBindFramebuffer(GL41.GL_DRAW_FRAMEBUFFER, d);
        if (sc) GL41.glEnable(GL41.GL_SCISSOR_TEST);
    }
    static void slots(Sheet s, boolean only_moving) {
        for (int i = 0; i < 256; i++) {
            if (only_moving && !s.moves[i]) continue;
            IconCoordinate c = icon(s.kind, s.page * 256 + i);
            if (c == null) continue;
            int x = c.iconX, y = c.iconY, w = c.width, h = c.height;
            if (flows(i, c)) { w /= 2; h /= 2; x += (i & 1) * w; y += (i >> 4 & 1) * h; }
            int tx = i % 16 * s.cell, ty = i / 16 * s.cell;
            GL41.glBlitFramebuffer(x, y, x + w, y + h, tx, ty, tx + s.cell, ty + s.cell, GL41.GL_COLOR_BUFFER_BIT, GL41.GL_NEAREST);
        }
    }

    public static void tick() {
        java.util.List<Sheet> l = new java.util.ArrayList<>();
        for (Sheet s : sheets.values()) {
            if (!s.used || s.stamp < 0) continue;
            s.used = false;
            for (boolean m : s.moves) if (m) { l.add(s); break; }
        }
        if (!l.isEmpty()) blits(() -> { for (Sheet s : l) { ends(TextureRegistry.worldAtlas.colorTexture.id(), s.tex); slots(s, true); } });
    }
}
