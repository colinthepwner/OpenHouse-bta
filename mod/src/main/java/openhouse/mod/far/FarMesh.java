package openhouse.mod.far;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import org.lwjgl.system.MemoryUtil;
import java.util.Map;

final class FarMesh {
    static final int RB = 128;
    static final int STRIDE = 28;
    final int rx, rz, lvl;
    ByteBuffer buf;
    int quads;
    float miny = Float.MAX_VALUE, maxy = -Float.MAX_VALUE;

    FarMesh(int rx, int rz, int lvl) { this.rx = rx; this.rz = rz; this.lvl = lvl; }

    static FarMesh build(int rx, int rz, int lvl, Map<Long, FarCol> store, FarColors cols) {
        FarMesh m = new FarMesh(rx, rz, lvl);
        int s = 1 << lvl, n = RB / s, w = n + 2;
        boolean tex = lvl <= 2;
        float[] h = new float[w * w];
        int[] c = new int[w * w], c1 = new int[w * w], c2 = new int[w * w], c3 = new int[w * w], ka = new int[w * w], kb = new int[w * w], ks = new int[w * w], kc = new int[w * w], dd = new int[w * w];
        int x0 = rx * RB, z0 = rz * RB;
        int step = Math.max(1, s / 4), per = Math.min(4, s);
        int[] key = new int[16], cnt_k = new int[16], key2 = new int[16], lt2 = new int[16], key3 = new int[16], d3 = new int[16], lt_s = new int[16], d3_s = new int[16];
        int[] fl = new int[w * w];
        int[] fd = new int[w * w], fc = new int[w * w], st = new int[w * w];
        FarCol last = null;
        for (int gz = -1; gz <= n; gz++) for (int gx = -1; gx <= n; gx++) {
            int bx = x0 + gx * s, bz = z0 + gz * s, cx = bx >> 4, cz = bz >> 4;
            FarCol col = last != null && last.x == cx && last.z == cz ? last : store.get(key(cx, cz));
            last = col;
            int gi = (gz + 1) * w + gx + 1;
            if (col == null) { h[gi] = Float.NaN; continue; }
            int lx = bx & 15, lz = bz & 15;
            boolean wet = true;
            float sum = 0, mx = -1; int cnt = 0, r = 0, g = 0, b = 0, r1 = 0, g1 = 0, b1 = 0, r2 = 0, g2 = 0, b2 = 0, r3 = 0, g3 = 0, b3 = 0, d3s = 0, nk = 0, th_mx = -1;
            for (int sz = 0; sz < per; sz++) for (int sx = 0; sx < per; sx++) {
                int x = lx + sx * step, z = lz + sz * step, i = z << 4 | x;
                int y = col.y[i];
                if (y < 0) continue;
                sum += y + 1; cnt++;
                int th = col.th[(z >> 2) * 4 + (x >> 2)];
                if (!cols.fluid[col.id[i] & 16383]) wet = false;
                int id = col.id[i] & 16383, me = col.meta[i] & 15;
                if (tex) {
                    if (y + 1 > mx) { mx = y + 1; th_mx = th; }
                    int k = id << 4 | me, j = 0;
                    while (j < nk && key[j] != k) j++;
                    if (j == nk) { key[nk] = k; cnt_k[nk] = 0; key2[nk] = (col.id2[i] & 16383) << 4 | col.meta2[i] & 15; lt2[nk] = col.lt[i]; key3[nk] = (col.id3[i] & 16383) << 4 | col.meta3[i] & 15; d3[nk] = col.d3[i]; lt_s[nk] = 0; d3_s[nk] = 0; nk++; }
                    cnt_k[j]++; lt_s[j] += col.lt[i]; d3_s[j] += col.d3[i];
                    continue;
                }
                int k = cols.color(id, me, th);
                if (cols.clear[id]) k = over(cols.color(col.id2[i] & 16383, col.meta2[i], th), col.lt[i], k, cols.alpha[id << 4 | me]);
                r += k >> 16 & 255; g += k >> 8 & 255; b += k & 255;
                k = cols.color(id, me, th, true);
                r1 += k >> 16 & 255; g1 += k >> 8 & 255; b1 += k & 255;
                k = cols.color(col.id2[i] & 16383, col.meta2[i], th, true);
                r2 += k >> 16 & 255; g2 += k >> 8 & 255; b2 += k & 255;
                k = cols.color(col.id3[i] & 16383, col.meta3[i], th, true);
                r3 += k >> 16 & 255; g3 += k >> 8 & 255; b3 += k & 255;
                d3s += col.d3[i];
            }
            if (cnt == 0) { h[gi] = Float.NaN; continue; }
            if (tex) {
                int best = 0;
                for (int j = 1; j < nk; j++) if (cnt_k[j] > cnt_k[best]) best = j;
                lt2[best] = (lt_s[best] + cnt_k[best] / 2) / cnt_k[best]; d3[best] = (d3_s[best] + cnt_k[best] / 2) / cnt_k[best];
                int k = key[best], k2 = key2[best];
                h[gi] = wet ? mx - 0.125f : mx;
                ka[gi] = cols.tslot[k]; ks[gi] = cols.sslot[k]; kb[gi] = cols.sslot[k2]; kc[gi] = cols.sslot[key3[best]]; dd[gi] = d3[best];
                if (kc[gi] == 0) kc[gi] = kb[gi];
                c3[gi] = cols.color(key3[best] >> 4, key3[best] & 15, th_mx, true);
                c[gi] = cols.tint(k >> 4, k & 15, th_mx);
                st[gi] = c[gi] == 0xffffff ? cols.tint(k2 >> 4, k2 & 15, th_mx) : c[gi];

                if (ka[gi] == 0) c[gi] = cols.color(k >> 4, k & 15, th_mx);
                c1[gi] = cols.color(k >> 4, k & 15, th_mx, true); c2[gi] = cols.color(k2 >> 4, k2 & 15, th_mx, true);
                if (cols.clear[k >> 4]) {
                    fd[gi] = Math.max(1, Math.min(32, d3[best])); fc[gi] = over(cols.color(k2 >> 4, k2 & 15, th_mx), lt2[best], 0, 0);
                    if (ka[gi] != 0 && cols.tslot[k2] != 0) fl[gi] = cols.tslot[k2] | lt2[best] << 16;
                    else c[gi] = over(cols.color(k2 >> 4, k2 & 15, th_mx), lt2[best], ka[gi] != 0 ? cols.color(k >> 4, k & 15, th_mx) : c[gi], cols.alpha[k]);
                    if (ka[gi] != 0 && fl[gi] == 0) ka[gi] = 0;
                }
            } else {
                h[gi] = sum / cnt;
                c[gi] = (r / cnt) << 16 | (g / cnt) << 8 | (b / cnt);
                c1[gi] = (r1 / cnt) << 16 | (g1 / cnt) << 8 | (b1 / cnt);
                c2[gi] = (r2 / cnt) << 16 | (g2 / cnt) << 8 | (b2 / cnt);
                c3[gi] = (r3 / cnt) << 16 | (g3 / cnt) << 8 | (b3 / cnt);
                dd[gi] = d3s / cnt;
            }
        }
        int q = 0;
        for (int gz = 0; gz < n; gz++) for (int gx = 0; gx < n; gx++) {
            int gi = (gz + 1) * w + gx + 1;
            float hh = h[gi];
            if (Float.isNaN(hh)) continue;
            q++;
            if (fd[gi] != 0) q += 5;
            if (!(h[gi - 1] >= hh)) q++;
            if (!(h[gi + 1] >= hh)) q++;
            if (!(h[gi - w] >= hh)) q++;
            if (!(h[gi + w] >= hh)) q++;
        }
        if (q == 0) return m;

        ByteBuffer bb = MemoryUtil.memAlloc(q * 4 * STRIDE).order(ByteOrder.nativeOrder());
        int out = 0;
        for (int gz = 0; gz < n; gz++) {
          float run_x0 = 0, run_x1 = -1, run_h = 0; int run_c = 0, run_at = 0, run_fs = 0, run_ff = 0, run_t16 = 0, run_cl = 0;
          for (int gx = 0; gx <= n; gx++) {
            int gi = (gz + 1) * w + gx + 1;
            float hh = gx == n ? Float.NaN : h[gi];
            float za = gz * s, zb = za + s;
            int top = 0, at = 0, fs = 0, ff = 0, top16 = 0, cl = 0;
            boolean t = false;
            if (!Float.isNaN(hh)) {
                top16 = Math.max(0, Math.min(65535, Math.round(hh * 16)));
                t = tex && ka[gi] != 0;

                top = rgba(c[gi], 1f);
                at = t ? ka[gi] : 0;
                fs = t ? fl[gi] & 65535 : 0; ff = t && fs != 0 ? (fl[gi] >> 16) << 2 : 0;
                cl = fd[gi] != 0 ? 1 : 0;
            }
            boolean same = run_x1 >= 0 && !Float.isNaN(hh) && hh == run_h && top == run_c && at == run_at && fs == run_fs && ff == run_ff && cl == run_cl;
            if (run_x1 >= 0 && !same) {
                v(bb, run_x0, run_h, za, run_c, run_at, run_fs, run_ff, run_t16, 0, run_cl); v(bb, run_x0, run_h, zb, run_c, run_at, run_fs, run_ff, run_t16, 0, run_cl);
                v(bb, run_x1, run_h, zb, run_c, run_at, run_fs, run_ff, run_t16, 0, run_cl); v(bb, run_x1, run_h, za, run_c, run_at, run_fs, run_ff, run_t16, 0, run_cl);
                out++;
                run_x1 = -1;
            }
            if (Float.isNaN(hh)) continue;
            float xa = gx * s, xb = xa + s;
            if (same) run_x1 = xb;
            else { run_x0 = xa; run_x1 = xb; run_h = hh; run_c = top; run_at = at; run_fs = fs; run_ff = ff; run_t16 = top16; run_cl = cl; }
            m.miny = Math.min(m.miny, hh); m.maxy = Math.max(m.maxy, hh);

            if (fd[gi] != 0) {
                float fy = hh - fd[gi]; int fcol = rgba(fc[gi], 1f);
                v(bb, xa, fy, za, fcol, 0, 0, 0, top16, 0, 0); v(bb, xa, fy, zb, fcol, 0, 0, 0, top16, 0, 0);
                v(bb, xb, fy, zb, fcol, 0, 0, 0, top16, 0, 0); v(bb, xb, fy, za, fcol, 0, 0, 0, top16, 0, 0);
                out++;
                m.miny = Math.min(m.miny, fy);

                for (int f = 0; f < 4; f++) {
                    int ni = f == 0 ? gi - 1 : f == 1 ? gi + 1 : f == 2 ? gi - w : gi + w;
                    float nh = h[ni], up = Float.isNaN(nh) ? hh : fd[ni] != 0 ? nh - fd[ni] : Math.min(nh, hh);
                    if (!(up > fy)) continue;
                    int wc = rgba(fc[gi], f < 2 ? 0.6f : 0.8f);
                    if (f == 0) { v(bb, xa, up, zb, wc, 0, 0, 1, top16, 0, 0); v(bb, xa, fy, zb, wc, 0, 0, 1, top16, 0, 0); v(bb, xa, fy, za, wc, 0, 0, 1, top16, 0, 0); v(bb, xa, up, za, wc, 0, 0, 1, top16, 0, 0); }
                    else if (f == 1) { v(bb, xb, up, za, wc, 0, 0, 1, top16, 0, 0); v(bb, xb, fy, za, wc, 0, 0, 1, top16, 0, 0); v(bb, xb, fy, zb, wc, 0, 0, 1, top16, 0, 0); v(bb, xb, up, zb, wc, 0, 0, 1, top16, 0, 0); }
                    else if (f == 2) { v(bb, xa, up, za, wc, 0, 0, 2, top16, 0, 0); v(bb, xa, fy, za, wc, 0, 0, 2, top16, 0, 0); v(bb, xb, fy, za, wc, 0, 0, 2, top16, 0, 0); v(bb, xb, up, za, wc, 0, 0, 2, top16, 0, 0); }
                    else { v(bb, xb, up, zb, wc, 0, 0, 2, top16, 0, 0); v(bb, xb, fy, zb, wc, 0, 0, 2, top16, 0, 0); v(bb, xa, fy, zb, wc, 0, 0, 2, top16, 0, 0); v(bb, xa, up, zb, wc, 0, 0, 2, top16, 0, 0); }
                    out++;
                }
            }
            int as = t ? ks[gi] : 0, bs = t ? kb[gi] : 0, cs = t ? kc[gi] : 0, dp = dd[gi];
            float lo;
            for (int f = 0; f < 4; f++) {
                int ni = f == 0 ? gi - 1 : f == 1 ? gi + 1 : f == 2 ? gi - w : gi + w;
                boolean edge = f == 0 ? gx == 0 : f == 1 ? gx == n - 1 : f == 2 ? gz == 0 : gz == n - 1;
                if ((lo = h[ni]) >= hh) continue;
                lo = low(lo, hh, edge);
                m.miny = Math.min(m.miny, lo);
                float sh = f < 2 ? 0.6f : 0.8f;
                int sc = as != 0 ? rgba(st[gi], sh) : rgba(side(c1[gi], c2[gi], c3[gi], dp, hh - lo), sh);
                int face = f < 2 ? 1 : 2;
                if (f == 0) { v(bb, xa, hh, za, sc, as, bs, face, top16, cs, dp); v(bb, xa, lo, za, sc, as, bs, face, top16, cs, dp); v(bb, xa, lo, zb, sc, as, bs, face, top16, cs, dp); v(bb, xa, hh, zb, sc, as, bs, face, top16, cs, dp); }
                else if (f == 1) { v(bb, xb, hh, zb, sc, as, bs, face, top16, cs, dp); v(bb, xb, lo, zb, sc, as, bs, face, top16, cs, dp); v(bb, xb, lo, za, sc, as, bs, face, top16, cs, dp); v(bb, xb, hh, za, sc, as, bs, face, top16, cs, dp); }
                else if (f == 2) { v(bb, xb, hh, za, sc, as, bs, face, top16, cs, dp); v(bb, xb, lo, za, sc, as, bs, face, top16, cs, dp); v(bb, xa, lo, za, sc, as, bs, face, top16, cs, dp); v(bb, xa, hh, za, sc, as, bs, face, top16, cs, dp); }
                else { v(bb, xa, hh, zb, sc, as, bs, face, top16, cs, dp); v(bb, xa, lo, zb, sc, as, bs, face, top16, cs, dp); v(bb, xb, lo, zb, sc, as, bs, face, top16, cs, dp); v(bb, xb, hh, zb, sc, as, bs, face, top16, cs, dp); }
                out++;
            }
          }
        }
        m.quads = out;
        bb.flip();
        m.buf = bb;
        return m;
    }

    static float low(float nb, float hh, boolean edge) {
        if (Float.isNaN(nb)) return hh - 16;
        return edge ? nb - 4 : nb;
    }

    static int side(int top, int under, int deep, int d3, float drop) {
        if (drop <= 0) return top;
        float wt = Math.min(1, drop), wu = Math.max(0, Math.min(drop, d3) - 1), wd = Math.max(0, drop - Math.max(1, d3));
        float s = wt + wu + wd;
        int r = (int) (((top >> 16 & 255) * wt + (under >> 16 & 255) * wu + (deep >> 16 & 255) * wd) / s);
        int g = (int) (((top >> 8 & 255) * wt + (under >> 8 & 255) * wu + (deep >> 8 & 255) * wd) / s);
        int b = (int) (((top & 255) * wt + (under & 255) * wu + (deep & 255) * wd) / s);
        return r << 16 | g << 8 | b;
    }

    static int over(int floor, int lt, int top, int alpha) {
        float f = Math.max(0, Math.min(15, lt)) / 15f, br = f / ((1 - f) * 3 + 1), a = alpha / 255f;
        int r = (int) ((floor >> 16 & 255) * br * (1 - a) + (top >> 16 & 255) * a), g = (int) ((floor >> 8 & 255) * br * (1 - a) + (top >> 8 & 255) * a), b = (int) ((floor & 255) * br * (1 - a) + (top & 255) * a);
        return r << 16 | g << 8 | b;
    }

    static int rgba(int k, float shade) {
        int a = Math.round(shade * 255);
        return a << 24 | (k & 255) << 16 | (k >> 8 & 255) << 8 | (k >> 16 & 255);
    }

    static void v(ByteBuffer bb, float x, float y, float z, int abgr, int ka, int kb, int face, int top16, int kc, int d3) {
        bb.putFloat(x).putFloat(y).putFloat(z).putInt(abgr).putShort((short) ka).putShort((short) kb).putShort((short) face).putShort((short) top16)
                .putShort((short) kc).putShort((short) d3);
    }

    void free() { ByteBuffer b = buf; buf = null; if (b != null) MemoryUtil.memFree(b); }

    static long key(int x, int z) { return (long) x << 32 | (z & 0xffffffffL); }
}
