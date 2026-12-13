package openhouse.mod.far;

import java.util.Arrays;
import net.minecraft.core.block.Blocks;

final class FarCol {
    final int x, z;
    final short[] y = new short[256];
    final short[] id = new short[256];
    final byte[] meta = new byte[256];
    final short[] id2 = new short[256];
    final byte[] meta2 = new byte[256];
    final short[] id3 = new short[256];
    final byte[] meta3 = new byte[256];
    final byte[] d3 = new byte[256];
    final byte[] lt = new byte[256];
    final short[] th = new short[16];
    boolean bare;
    long seen;

    FarCol(int x, int z) { this.x = x; this.z = z; Arrays.fill(th, (short) -1); }

    boolean same(FarCol o) { return o != null && Arrays.equals(y, o.y) && Arrays.equals(id, o.id) && Arrays.equals(meta, o.meta) && Arrays.equals(id2, o.id2) && Arrays.equals(meta2, o.meta2) && Arrays.equals(lt, o.lt) && Arrays.equals(id3, o.id3) && Arrays.equals(meta3, o.meta3) && Arrays.equals(d3, o.d3) && Arrays.equals(th, o.th); }
    boolean needs_th() { for (short v : th) if (v < 0) return true; return false; }

    static short th(double t, double h) {
        if (Double.isInfinite(t) || Double.isNaN(t) || Double.isInfinite(h) || Double.isNaN(h)) return -1;
        int a = (int) Math.round(Math.max(0, Math.min(1, t)) * 255), b = (int) Math.round(Math.max(0, Math.min(1, h)) * 255);
        return (short) (a << 8 | b);
    }

    void fill(short[][] blk, byte[][] dat, short[] hm, FarColors cols) {
        boolean[] vis = cols.vis;
        int top = -1;
        for (int s = blk.length - 1; s >= 0; s--) if (blk[s] != null) { top = s * 16 + 15; break; }
        for (int i = 0; i < 256; i++) {
            int yy = top;
            if (hm != null && hm.length == 256 && hm[i] + 2 < yy) yy = Math.max(hm[i] + 2, 0);
            short got = -1;
            while (yy >= 0) {
                short[] b = blk[yy >> 4];
                if (b == null) { yy = (yy & ~15) - 1; continue; }
                int k = (yy & 15) << 8 | i;
                int bid = b[k] & 16383;
                if (bid != 0 && vis[bid]) {
                    got = (short) yy; id[i] = (short) bid;
                    byte[] d = dat[yy >> 4];
                    meta[i] = d == null || d.length <= k ? 0 : d[k];
                    under(blk, dat, i, yy, cols);
                    break;
                }
                yy--;
            }
            y[i] = got;
            if (got < 0) { id[i] = 0; meta[i] = 0; id2[i] = 0; meta2[i] = 0; lt[i] = 15; id3[i] = 0; meta3[i] = 0; d3[i] = 127; }
        }
    }

    void under(short[][] blk, byte[][] dat, int i, int top, FarColors cols) {
        id2[i] = id[i]; meta2[i] = meta[i]; lt[i] = 15; id3[i] = id[i]; meta3[i] = meta[i]; d3[i] = 127;
        int tid = id[i] & 16383;
        if (cols.leafy[tid]) return;
        boolean clear = cols.clear[tid];
        int from = top - 1, light = 15 - Math.max(0, Blocks.lightBlock[tid]);
        for (int yy = from; yy >= 0 && yy > from - (clear ? 32 : 12); yy--) {
            short[] b = blk[yy >> 4];
            if (b == null) continue;
            int k = (yy & 15) << 8 | i, bid = b[k] & 16383;

            boolean thru = clear && cols.clear[bid] && !(cols.fluid[bid] && !cols.fluid[tid]);
            if (bid == 0 || !cols.vis[bid] || clear && cols.leafy[bid] || thru) {
                if (clear && bid != 0) light -= Math.max(0, Blocks.lightBlock[bid]);
                continue;
            }
            byte[] d = dat[yy >> 4];
            id2[i] = (short) bid; meta2[i] = d == null || d.length <= k ? 0 : d[k];
            id3[i] = id2[i]; meta3[i] = meta2[i];
            if (clear) { lt[i] = (byte) Math.max(0, light); d3[i] = (byte) (top - yy); return; }
            deep(blk, dat, i, top, yy - 1, cols);
            return;
        }
        if (clear) { lt[i] = (byte) Math.max(0, light); d3[i] = 32; }
    }

    void deep(short[][] blk, byte[][] dat, int i, int top, int from, FarColors cols) {
        for (int yy = from; yy >= 0 && yy > top - 24; yy--) {
            short[] b = blk[yy >> 4];
            if (b == null) continue;
            int k = (yy & 15) << 8 | i, bid = b[k] & 16383;
            if (bid == 0 || !cols.vis[bid] || cols.leafy[bid] || cols.clear[bid]) continue;
            byte[] d = dat[yy >> 4];
            int me = d == null || d.length <= k ? 0 : d[k];
            if (bid == id2[i] && (me & 15) == (meta2[i] & 15)) continue;
            id3[i] = (short) bid; meta3[i] = (byte) me; d3[i] = (byte) (top - yy);
            return;
        }
    }
}
