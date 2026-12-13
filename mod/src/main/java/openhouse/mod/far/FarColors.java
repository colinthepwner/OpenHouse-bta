package openhouse.mod.far;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.option.GameSettings;
import net.minecraft.client.render.block.color.BlockColor;
import net.minecraft.client.render.block.color.BlockColorCustom;
import net.minecraft.client.render.block.color.BlockColorDefault;
import net.minecraft.client.render.block.color.BlockColorDispatcher;
import net.minecraft.client.render.block.color.BlockColorWater;
import net.minecraft.client.render.block.model.BlockModel;
import net.minecraft.client.render.block.model.BlockModelDispatcher;
import net.minecraft.client.render.colorizer.Colorizer;
import net.minecraft.client.render.texture.Texture;
import net.minecraft.client.render.texture.stitcher.AtlasStitcher;
import net.minecraft.client.render.texture.stitcher.IconCoordinate;
import net.minecraft.client.render.texture.stitcher.TextureRegistry;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.block.material.Material;
import net.minecraft.core.block.material.Materials;
import net.minecraft.core.util.helper.Side;
import org.lwjgl.opengl.GL41;

final class FarColors {
    static final int N = 16384 * 16;
    final int[] a = new int[N], b = new int[N], sa = new int[N], sb = new int[N], fix = new int[N];
    final Colorizer[] cz = new Colorizer[N];
    final int[] tslot = new int[N], sslot = new int[N];
    final Map<IconCoordinate, Integer> slots = new IdentityHashMap<>();
    float[] uv = new float[12 * 1024];
    final boolean[] vis = new boolean[16384], leafy = new boolean[16384], clear = new boolean[16384], fluid = new boolean[16384];
    final int[] alpha = new int[N];
    final AtlasStitcher atlas;
    final int aw, ah;
    final int[] px, mk;
    final Map<IconCoordinate, int[]> avg = new IdentityHashMap<>();
    int next = 1;
    volatile boolean done;

    FarColors(AtlasStitcher at) {
        atlas = at; aw = at.getAtlasWidth(); ah = at.getAtlasHeight();
        px = grab(at.colorTexture, aw, ah);
        Texture m = at.layerTextureMap.get("maskColor");
        mk = m == null ? null : grab(m, aw, ah);
    }

    static int[] grab(Texture t, int w, int h) {
        int prev = GL41.glGetInteger(GL41.GL_TEXTURE_BINDING_2D);
        try {
            GL41.glBindTexture(GL41.GL_TEXTURE_2D, t.id());
            int tw = GL41.glGetTexLevelParameteri(GL41.GL_TEXTURE_2D, 0, GL41.GL_TEXTURE_WIDTH), th = GL41.glGetTexLevelParameteri(GL41.GL_TEXTURE_2D, 0, GL41.GL_TEXTURE_HEIGHT);
            if (tw != w || th != h) return null;
            IntBuffer ib = ByteBuffer.allocateDirect(w * h * 4).order(ByteOrder.nativeOrder()).asIntBuffer();
            GL41.glGetTexImage(GL41.GL_TEXTURE_2D, 0, GL41.GL_BGRA, GL41.GL_UNSIGNED_INT_8_8_8_8_REV, ib);
            int[] out = new int[w * h];
            ib.get(out);
            return out;
        } finally { GL41.glBindTexture(GL41.GL_TEXTURE_2D, prev); }
    }

    boolean step(long budget_ns) {
        if (done) return true;
        long t0 = System.nanoTime();
        BlockModelDispatcher md = BlockModelDispatcher.getInstance();
        BlockColorDispatcher cd = BlockColorDispatcher.getInstance();
        boolean water = GameSettings.BIOME_WATER.value;
        while (next < 16384) {
            int id = next++;
            Block<?> bl = Blocks.blocksList[id];
            if (bl == null) continue;
            Material mat = null;
            try { mat = bl.getMaterial(); } catch (Throwable t) { }
            vis[id] = Blocks.lightBlock[id] > 0 || mat == Materials.LEAVES || mat == Materials.WATER || mat == Materials.LAVA
                    || mat == Materials.TOP_SNOW || mat == Materials.TOP_ASH || mat == Materials.ICE;
            leafy[id] = mat == Materials.LEAVES;
            fluid[id] = mat == Materials.WATER || mat == Materials.LAVA;
            if (!vis[id]) continue;
            BlockModel<?> mod = null; BlockColor col = null;
            try { mod = md.getDispatch(bl); } catch (Throwable t) { }
            try { col = cd.getDispatch(bl); } catch (Throwable t) { }
            for (int m = 0; m < 16; m++) {
                int k = id << 4 | m;
                IconCoordinate ti = ic(mod, Side.TOP, m), si = ic(mod, Side.NORTH, m);
                int[] av = avg_of(ti), sv = avg_of(si);
                a[k] = av[0]; b[k] = av[1]; alpha[k] = av[2];
                sa[k] = sv[0]; sb[k] = sv[1];
                tslot[k] = slot(ti); sslot[k] = slot(si);

                try {
                    if (col == null || col instanceof BlockColorDefault || (col instanceof BlockColorWater && !water)) continue;
                    if (col instanceof BlockColorCustom) {
                        Colorizer c = ((BlockColorCustom) col).colorizer;
                        if (c != null && c.isEnabled()) { cz[k] = c; continue; }
                    }
                    int f = col.getFallbackColor(m, 0);
                    if (f != -1) fix[k] = f | 0xff000000;
                } catch (Throwable t) { }
            }

            clear[id] = !leafy[id] && alpha[id << 4] < 235;
            if (System.nanoTime() - t0 > budget_ns) return false;
        }
        done = true;
        return true;
    }

    static IconCoordinate ic(BlockModel<?> mod, Side side, int m) {
        try { return mod == null ? null : mod.getParticleTexture(side, m); } catch (Throwable t) { return null; }
    }

    int[] avg_of(IconCoordinate ic) {
        int[] av = ic == null ? null : avg.computeIfAbsent(ic, this::average);
        return av == null ? new int[] { 0x7f7f7f, 0, 255 } : av;
    }

    int slot(IconCoordinate ic) {
        if (ic == null || avg.get(ic) == null || ic.width <= 0 || ic.height <= 0) return 0;
        Integer s = slots.get(ic);
        if (s != null) return s;
        int n = slots.size() + 1;
        if (n > 65535) return 0;
        if (n * 12 + 12 > uv.length) uv = java.util.Arrays.copyOf(uv, uv.length * 2);
        int o = n * 12, ua = avg.get(ic)[0], ub = avg.get(ic)[1];
        uv[o] = (float) ic.iconX / aw; uv[o + 1] = (float) ic.iconY / ah; uv[o + 2] = (float) ic.width / aw; uv[o + 3] = (float) ic.height / ah;
        uv[o + 4] = (ua >> 16 & 255) / 255f; uv[o + 5] = (ua >> 8 & 255) / 255f; uv[o + 6] = (ua & 255) / 255f; uv[o + 7] = 1;
        uv[o + 8] = (ub >> 16 & 255) / 255f; uv[o + 9] = (ub >> 8 & 255) / 255f; uv[o + 10] = (ub & 255) / 255f; uv[o + 11] = 1;
        slots.put(ic, n);
        return n;
    }

    int[] average(IconCoordinate ic) {
        if (px == null) return null;
        long ar = 0, ag = 0, ab = 0, br = 0, bg = 0, bb = 0, w = 0, n = 0;
        int x0 = Math.max(0, ic.iconX), y0 = Math.max(0, ic.iconY), x1 = Math.min(aw, ic.iconX + ic.width), y1 = Math.min(ah, ic.iconY + ic.height);
        for (int yy = y0; yy < y1; yy++) for (int xx = x0; xx < x1; xx++) {
            int i = yy * aw + xx, p = px[i], al = p >>> 24;
            n++;
            if (al == 0) continue;
            int r = p >> 16 & 255, g = p >> 8 & 255, bl = p & 255;
            int m = mk == null ? 255 : mk[i] >> 16 & 255;
            ar += (long) r * (255 - m) * al; ag += (long) g * (255 - m) * al; ab += (long) bl * (255 - m) * al;
            br += (long) r * m * al; bg += (long) g * m * al; bb += (long) bl * m * al;
            w += al;
        }
        if (w == 0) return null;
        long d = w * 255;
        return new int[] { rgb(ar / d, ag / d, ab / d), rgb(br / d, bg / d, bb / d), (int) (w / n) };
    }

    static int rgb(long r, long g, long b) { return (int) (Math.min(255, r) << 16 | Math.min(255, g) << 8 | Math.min(255, b)); }

    int color(int id, int meta, int th) { return color(id, meta, th, false); }

    int tint(int id, int meta, int th) {
        int k = id << 4 | meta & 15;
        Colorizer c = cz[k];
        if (c != null) {
            double t = th < 0 ? 0.7 : (th >> 8 & 255) / 255.0, h = th < 0 ? 0.5 : (th & 255) / 255.0;
            try { return c.getColor(t, h) & 0xffffff; } catch (Throwable e) { return 0xffffff; }
        }
        return fix[k] != 0 ? fix[k] & 0xffffff : 0xffffff;
    }

    int color(int id, int meta, int th, boolean side) {
        int k = id << 4 | meta & 15;
        int ca = side ? sa[k] : a[k], cb = side ? sb[k] : b[k], tint;
        Colorizer c = cz[k];
        if (c != null) {
            double t = th < 0 ? 0.7 : (th >> 8 & 255) / 255.0, h = th < 0 ? 0.5 : (th & 255) / 255.0;
            try { tint = c.getColor(t, h); } catch (Throwable e) { tint = -1; }
        } else tint = fix[k] != 0 ? fix[k] : -1;
        int r = (ca >> 16 & 255) + (cb >> 16 & 255) * (tint >> 16 & 255) / 255;
        int g = (ca >> 8 & 255) + (cb >> 8 & 255) * (tint >> 8 & 255) / 255;
        int bl = (ca & 255) + (cb & 255) * (tint & 255) / 255;
        return Math.min(255, r) << 16 | Math.min(255, g) << 8 | Math.min(255, bl);
    }
}
