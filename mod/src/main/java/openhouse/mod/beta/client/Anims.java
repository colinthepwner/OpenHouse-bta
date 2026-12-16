package openhouse.mod.beta.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.render.TextureManager;
import net.minecraft.client.render.dynamictexture.DynamicTexture;
import net.minecraft.client.render.texture.stitcher.IconCoordinate;
import net.minecraft.client.render.texture.stitcher.TextureRegistry;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.game.TextureFX;
import openhouse.mod.beta.ml.ModLoader;
import openhouse.vt.BetaTex;
import org.lwjgl.opengl.GL41;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class Anims {
    private Anims() { }

    static final class One {
        final TextureFX fx; final String mod;

        int tex = -1, cell, cell_gen = -1;
        boolean dead;
        One(TextureFX fx, String mod) { this.fx = fx; this.mod = mod; }
        int kind() { return fx.tileImage == 1 ? Pages.ITEMS : Pages.TERRAIN; }
        void broke(Throwable t) { dead = true; Beta.log_once("animation " + fx.getClass().getName() + ": " + t + BetaModels.at(t)); }
    }
    static final List<One> all = new ArrayList<>();
    static boolean asked;

    static int gen = -1, put;

    public static synchronized void add(TextureFX fx) { all.add(new One(fx, Beta.mod)); }

    public static synchronized void before() {
        if (!ModLoader.any()) return;
        if (!asked) { asked = true; ModLoader.animations(); }
        for (One o : all) reserve(o);
    }
    static void reserve(One o) {
        for (int x = 0; x < o.fx.tileSize; x++) for (int y = 0; y < o.fx.tileSize; y++) {
            int s = o.fx.iconIndex + x + y * 16;
            if (s < 0 || Pages.icon(o.kind(), s) != null) continue;
            boolean item = o.kind() == Pages.ITEMS;
            String k = BetaTex.ns(o.mod) + (item ? ":item/anim_" : ":block/anim_") + s;
            TextureRegistry.getTexture(k);
            (item ? ModLoader.ITEMS : ModLoader.TERRAIN).put(s, k);
            ModLoader.tex_ver++;
        }
    }

    public static synchronized void tick(TextureManager tm, boolean paused) {
        if (ModLoader.any()) painted_over(tm);
        if (!asked || all.isEmpty()) return;
        if (gen != TextureRegistry.reloadGeneration || put != all.size()) {
            put = all.size(); gen = TextureRegistry.reloadGeneration;
            boolean fit = true;
            for (One o : new ArrayList<>(all)) if (!o.dead) try { fit &= place(tm, o); } catch (Throwable t) { o.broke(t); }
            ModLoader.tex_ver++;

            if (!fit) { tm.refreshTexturesAndDisplayErrors(); gen = -1; }
        }
        if (paused) return;
        int old = -1;
        for (One o : all) {
            if (o.dead) continue;
            try { o.fx.onTick(); if (o.tex > 0) { if (old < 0) old = Pages.ask(); paint(o); } } catch (Throwable t) { o.broke(t); }
        }
        if (old >= 0) GL41.glBindTexture(GL41.GL_TEXTURE_2D, Pages.on = old);
    }

    static long over_for = -1;
    static void painted_over(TextureManager tm) {
        long now = (long) TextureRegistry.reloadGeneration << 32 | ModLoader.tex_ver;
        if (now == over_for) return;
        over_for = now;
        for (boolean item : new boolean[]{ false, true }) for (Map.Entry<Integer, String> e : new ArrayList<>((item ? ModLoader.ITEMS : ModLoader.TERRAIN).entrySet())) {
            String v = e.getKey() < 0 || e.getKey() > 255 ? null : item ? Vanilla.items(e.getKey()) : Vanilla.terrain(e.getKey());
            if (v == null) continue;
            IconCoordinate c = TextureRegistry.getTexture(v), by = TextureRegistry.getTexture(e.getValue());
            if (c.width == 0 || tm.dynamicTextures.containsKey(c.namespaceId)) continue;
            try {
                java.awt.image.BufferedImage im = Pages.read("/assets/" + by.namespaceId.namespace() + "/textures/" + by.namespaceId.value() + ".png");
                if (im != null) tm.updateDynamicTexture(new Still(c, im));
            } catch (Exception x) { Beta.log_once(e.getValue() + " over " + v + ": " + x); }
        }
    }
    static final class Still extends DynamicTexture {
        final java.awt.image.BufferedImage im;
        Still(IconCoordinate c, java.awt.image.BufferedImage im) { super(c); this.im = im; initTexture(); }
        @Override public void postInit() { }
        @Override public void update() {
            byte[] d = getImageData(layerColor);
            int w = targetTexture.width, h = targetTexture.height, n = Math.min(im.getWidth(), im.getHeight());
            for (int i = 0; i < w * h; i++) putPixel(d, i, im.getRGB(i % w * n / w, i / w * n / h));
        }
    }

    static boolean place(TextureManager tm, One o) {
        if (o.tex < 0) {
            int old = GL41.glGetInteger(GL41.GL_TEXTURE_BINDING_2D), was = Pages.bound;
            Pages.bound = 0;
            try { o.fx.bindImage(openhouse.mod.beta.game.Minecraft.theMinecraft.field_2814); o.tex = Pages.bound; }
            finally { GL41.glBindTexture(GL41.GL_TEXTURE_2D, old); Pages.bound = was; }
            if (Pages.of(o.tex) != null) o.tex = 0;
        }
        if (o.tex == 0) reserve(o);
        boolean fit = true;
        for (int x = 0; x < o.fx.tileSize; x++) for (int y = 0; y < o.fx.tileSize; y++) {
            int s = o.fx.iconIndex + x + y * 16;
            IconCoordinate c = o.tex == 0 ? Pages.icon(o.kind(), s) : Pages.cell(o.tex, s);
            if (c == null) continue;
            if (c.width == 0) { fit = false; continue; }
            Dyn d = new Dyn(o, c, o.tex == 0 && Pages.flows(s, c) ? 2 : 1);
            d.postInit();
            tm.dynamicTextures.put(c.namespaceId, d);
        }
        return fit;
    }

    static void paint(One o) {
        GL41.glBindTexture(GL41.GL_TEXTURE_2D, o.tex);
        if (o.cell_gen != gen) { o.cell_gen = gen; o.cell = Math.max(1, GL41.glGetTexLevelParameteri(GL41.GL_TEXTURE_2D, 0, GL41.GL_TEXTURE_WIDTH) / 16); }
        int cell = o.cell;
        ByteBuffer b = ByteBuffer.allocateDirect(cell * cell * 4);
        for (int x = 0; x < o.fx.tileSize; x++) for (int y = 0; y < o.fx.tileSize; y++) {
            b.clear();
            for (int i = 0; i < cell * cell; i++) b.put(o.fx.imageData, at(o.fx, i % cell, i / cell, cell), 4);
            b.flip();
            GL41.glTexSubImage2D(GL41.GL_TEXTURE_2D, 0, (o.fx.iconIndex % 16 + x) * cell, (o.fx.iconIndex / 16 + y) * cell, cell, cell, GL41.GL_RGBA, GL41.GL_UNSIGNED_BYTE, b);
        }
    }

    static int at(TextureFX fx, int x, int y, int w) {
        int n = fx.imageData.length == 1024 ? 16 : (int) Math.sqrt(fx.imageData.length / 4);
        return ((y * n / w % n) * n + x * n / w % n) * 4;
    }

    static final class Dyn extends DynamicTexture {
        final One o; final int times;
        Dyn(One o, IconCoordinate c, int times) { super(c); this.o = o; this.times = times; }
        @Override public void postInit() { initTexture(); update(); }
        @Override public boolean runUpdates(boolean paused) { return !paused && !o.dead; }
        @Override public void update() {
            byte[] d = getImageData(layerColor);
            int w = targetTexture.width, h = targetTexture.height;
            for (int y = 0, i = 0; y < h; y++) for (int x = 0; x < w; x++, i += 4) System.arraycopy(o.fx.imageData, at(o.fx, x * times, y * times * w / h, w), d, i, 4);
        }
    }
}
