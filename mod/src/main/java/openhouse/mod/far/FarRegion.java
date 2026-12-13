package openhouse.mod.far;

import com.mojang.nbt.NbtIo;
import com.mojang.nbt.tags.CompoundTag;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.zip.GZIPInputStream;
import java.util.zip.InflaterInputStream;
import net.minecraft.core.world.World;

public final class FarRegion {
    final File dir;
    public static volatile int n_none;

    public FarRegion(File dir) { this.dir = dir; }

    public static File dir(World w) {
        try {
            Object ls = w.getLevelStorage();
            if (ls == null) return null;
            Field fmt = null, name = null;
            for (Class<?> k = ls.getClass(); k != null && (fmt == null || name == null); k = k.getSuperclass()) {
                try { if (fmt == null) fmt = k.getDeclaredField("saveFormat"); } catch (NoSuchFieldException e) { }
                try { if (name == null) name = k.getDeclaredField("worldDirName"); } catch (NoSuchFieldException e) { }
            }
            if (fmt == null || name == null) return null;
            fmt.setAccessible(true); name.setAccessible(true);
            Object f = fmt.get(ls), n = name.get(ls);
            if (f == null || n == null) return null;
            Method m = f.getClass().getMethod("getDimensionRootDir", String.class, net.minecraft.core.world.Dimension.class);
            File reg = new File((File) m.invoke(f, n, w.dimension), "region");
            return reg.isDirectory() ? reg : null;
        } catch (Throwable t) { return null; }
    }

    static final class Rf { RandomAccessFile raf; int[] head; long len; }
    final LinkedHashMap<Long, Rf> open = new LinkedHashMap<>(16, 0.75f, true);

    public void close() {
        for (Rf r : open.values()) try { if (r.raf != null) r.raf.close(); } catch (Throwable t) { }
        open.clear();
    }

    Rf region(int rx, int rz) throws IOException {
        long k = (long) rx << 32 | (rz & 0xffffffffL);
        Rf r = open.get(k);
        if (r != null) return r;
        if (open.size() >= 6) {
            Iterator<Rf> it = open.values().iterator();
            Rf old = it.next(); it.remove();
            try { if (old.raf != null) old.raf.close(); } catch (Throwable t) { }
        }
        r = new Rf();
        open.put(k, r);
        File f = new File(dir, "r." + rx + "." + rz + ".mcr");
        if (!f.isFile()) return r;
        r.raf = new RandomAccessFile(f, "r");
        r.len = r.raf.length();
        if (r.len < 4096) return r;
        byte[] hb = new byte[4096];
        r.raf.seek(0); r.raf.readFully(hb);
        int[] h = new int[1024];
        for (int i = 0; i < 1024; i++) h[i] = (hb[i * 4] & 255) << 24 | (hb[i * 4 + 1] & 255) << 16 | (hb[i * 4 + 2] & 255) << 8 | hb[i * 4 + 3] & 255;
        r.head = h;
        return r;
    }

    public CompoundTag level(int cx, int cz) throws IOException {
        Rf rf = region(cx >> 5, cz >> 5);
        int[] head = rf.head; RandomAccessFile raf = rf.raf; long len = rf.len;
        if (head == null) return null;
        int loc = head[(cx & 31) + (cz & 31) * 32];
        if (loc == 0) { n_none++; return null; }
        long off = (long) (loc >>> 8) * 4096;
        int secs = loc & 255;
        if (off + 5 > len) return null;
        raf.seek(off);
        int n = raf.readInt();
        if (n <= 1 || n > secs * 4096 || off + 4 + n > len) return null;
        int kind = raf.readByte();
        byte[] buf = new byte[n - 1];
        raf.readFully(buf);
        InputStream in = new ByteArrayInputStream(buf);
        if (kind == 1) in = new GZIPInputStream(in); else if (kind == 2) in = new InflaterInputStream(in); else if (kind != 3) return null;
        CompoundTag tag;
        try (DataInputStream ds = new DataInputStream(in)) { tag = NbtIo.read(ds); }
        return tag == null || !tag.containsKey("Level") ? null : tag.getCompound("Level");
    }
}
