package openhouse.mod.far;

import com.mojang.nbt.tags.CompoundTag;
import com.mojang.nbt.tags.ListTag;
import com.mojang.nbt.tags.Tag;
import net.minecraft.core.world.World;

final class FarSaves {
    final FarRegion reg;

    FarSaves(FarRegion reg) { this.reg = reg; }

    static FarSaves of(World w) {
        java.io.File d = FarRegion.dir(w);
        return d == null ? null : new FarSaves(new FarRegion(d));
    }

    static volatile int n_ok, n_bad; static volatile String last_bad;

    void close() { reg.close(); }

    FarCol read(int cx, int cz, FarColors cols) {
        try {
            CompoundTag lv = reg.level(cx, cz);
            if (lv == null) return null;
            FarCol c = parse(lv, cx, cz, cols);
            if (c == null) { n_bad++; last_bad = "parse v" + lv.getIntegerOrDefault("Version", -1); } else n_ok++;
            return c;
        } catch (Throwable t) {
            n_bad++; last_bad = String.valueOf(t);
            close();
            return null;
        }
    }

    static FarCol parse(CompoundTag lv, int cx, int cz, FarColors cols) {
        int ver = lv.getIntegerOrDefault("Version", -1);
        if (ver < 2) return null;
        if (lv.getInteger("xPos") != cx || lv.getInteger("zPos") != cz) return null;
        ListTag secs = lv.getListOrDefault("Sections", null);
        if (secs == null) return null;
        short[][] blk = new short[16][];
        byte[][] dat = new byte[16][];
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
        FarCol c = new FarCol(cx, cz);
        c.bare = !lv.getBooleanOrDefault("TerrainPopulated", true);
        c.fill(blk, dat, lv.getShortArrayOrDefault("HeightMap", null), cols);
        double[] tm = lv.getDoubleArrayOrDefault("TemperatureMap", null), hm = lv.getDoubleArrayOrDefault("HumidityMap", null);
        if (tm != null && hm != null && tm.length == 256 && hm.length == 256)
            for (int q = 0; q < 16; q++) {
                int x = (q & 3) * 4 + 2, z = (q >> 2) * 4 + 2;
                c.th[q] = FarCol.th(tm[x * 16 + z], hm[x * 16 + z]);
            }
        return c;
    }
}
