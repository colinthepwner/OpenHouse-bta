package openhouse.mod.far;

import com.mojang.nbt.tags.CompoundTag;
import com.mojang.nbt.tags.ListTag;
import com.mojang.nbt.tags.Tag;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

public final class FarPack {
    private FarPack() { }

    public static final int DEPTH = 40, RUNS = 12;

    public static void pack(CompoundTag lv, int cx, int cz, DataOutputStream o) throws IOException {
        o.writeInt(cx); o.writeInt(cz);
        short[][] blk = new short[16][]; byte[][] dat = new byte[16][];
        if (lv == null || lv.getIntegerOrDefault("Version", -1) < 2 || lv.getInteger("xPos") != cx || lv.getInteger("zPos") != cz) { o.writeByte(0); return; }
        ListTag secs = lv.getListOrDefault("Sections", null);
        if (secs == null) { o.writeByte(0); return; }
        for (Tag<?> t : secs) {
            if (!(t instanceof CompoundTag)) continue;
            CompoundTag s = (CompoundTag) t;
            int y = s.getInteger("yPos");
            if (y < 0 || y >= 16) continue;
            short[] b = s.getShortArrayOrDefault("Blocks", null);
            if (b != null && b.length == 4096) blk[y] = b;
            byte[] d = s.getByteArrayOrDefault("Data", null);
            if (d != null && d.length == 4096) dat[y] = d;
        }
        o.writeByte(1);
        double[] tm = lv.getDoubleArrayOrDefault("TemperatureMap", null), hm = lv.getDoubleArrayOrDefault("HumidityMap", null);
        boolean th = tm != null && hm != null && tm.length == 256 && hm.length == 256;
        for (int q = 0; q < 16; q++) {
            int x = (q & 3) * 4 + 2, z = (q >> 2) * 4 + 2;
            o.writeShort(th ? th(tm[x * 16 + z], hm[x * 16 + z]) : -1);
        }
        int top = -1;
        for (int s = 15; s >= 0; s--) if (blk[s] != null) { top = s * 16 + 15; break; }
        int[] rid = new int[RUNS], rme = new int[RUNS], rlen = new int[RUNS];
        for (int i = 0; i < 256; i++) {
            int yy = top;
            while (yy >= 0 && id_at(blk, yy, i) == 0) yy = blk[yy >> 4] == null ? (yy & ~15) - 1 : yy - 1;
            o.writeShort(yy);
            if (yy < 0) continue;
            int n = 0;
            for (int y = yy; y >= 0 && yy - y < DEPTH; y--) {
                int id = id_at(blk, y, i), me = me_at(dat, y, i);
                if (n > 0 && rid[n - 1] == id && rme[n - 1] == me && rlen[n - 1] < 255) { rlen[n - 1]++; continue; }
                if (n == RUNS) break;
                rid[n] = id; rme[n] = me; rlen[n] = 1; n++;
            }
            o.writeByte(n);
            for (int r = 0; r < n; r++) { o.writeShort(rid[r]); o.writeByte(rme[r]); o.writeByte(rlen[r]); }
        }
    }

    static int id_at(short[][] blk, int y, int i) { short[] b = blk[y >> 4]; return b == null ? 0 : b[(y & 15) << 8 | i] & 16383; }
    static int me_at(byte[][] dat, int y, int i) { byte[] d = dat[y >> 4]; return d == null ? 0 : d[(y & 15) << 8 | i] & 255; }

    static short th(double t, double h) {
        if (Double.isInfinite(t) || Double.isNaN(t) || Double.isInfinite(h) || Double.isNaN(h)) return -1;
        int a = (int) Math.round(Math.max(0, Math.min(1, t)) * 255), b = (int) Math.round(Math.max(0, Math.min(1, h)) * 255);
        return (short) (a << 8 | b);
    }

    public static boolean unpack(DataInputStream in, int[] cxz, short[][] blk, byte[][] dat, short[] th) throws IOException {
        cxz[0] = in.readInt(); cxz[1] = in.readInt();
        java.util.Arrays.fill(blk, null); java.util.Arrays.fill(dat, null);
        if (in.readByte() == 0) return false;
        for (int q = 0; q < 16; q++) th[q] = in.readShort();
        for (int i = 0; i < 256; i++) {
            int y = in.readShort();
            if (y < 0) continue;
            int n = in.readUnsignedByte();
            for (int r = 0; r < n; r++) {
                int id = in.readUnsignedShort(), me = in.readUnsignedByte(), len = in.readUnsignedByte();
                for (int k = 0; k < len; k++, y--) {
                    if (y < 0 || y > 255) continue;
                    int s = y >> 4;
                    if (blk[s] == null) { blk[s] = new short[4096]; dat[s] = new byte[4096]; }
                    blk[s][(y & 15) << 8 | i] = (short) id; dat[s][(y & 15) << 8 | i] = (byte) me;
                }
            }
        }
        return true;
    }
}
