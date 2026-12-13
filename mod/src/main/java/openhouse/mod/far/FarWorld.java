package openhouse.mod.far;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.locks.LockSupport;
import net.minecraft.core.world.World;

final class FarWorld implements Runnable {
    final World w;
    final int radius;
    final ConcurrentHashMap<Long, FarCol> store = new ConcurrentHashMap<>();
    final Set<Long> dirty = ConcurrentHashMap.newKeySet();
    final ConcurrentLinkedQueue<FarMesh> done = new ConcurrentLinkedQueue<>();
    final ConcurrentLinkedQueue<Long> need_th = new ConcurrentLinkedQueue<>();
    final FarSaves saves;

    final boolean net;
    final ConcurrentLinkedQueue<byte[]> net_in = new ConcurrentLinkedQueue<>();
    final ConcurrentLinkedQueue<long[]> ask_out = new ConcurrentLinkedQueue<>();
    volatile int n_net, n_nil;
    volatile FarColors cols;
    volatile int pcx, pcz, rd = 8;
    volatile int cover;
    volatile String ring_dbg = "";
    volatile boolean alive = true, rebuild_all;
    volatile Thread thread;
    volatile int n_live, n_built;

    final Map<Long, long[]> built = new HashMap<>();
    final Set<Long> tried = new HashSet<>();
    final ArrayDeque<Long> missing = new ArrayDeque<>();
    long last_house;
    final Map<Long, Long> asked = new HashMap<>();
    final Map<Long, Long> none = new HashMap<>();
    long last_ask, first_ask;
    boolean got_any;

    FarWorld(World w, int radius) {
        this.w = w; this.radius = radius;
        saves = FarSaves.of(w);
        net = saves == null;
    }

    void start() {
        Thread t = new Thread(this, "openhouse far terrain");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY + 1);
        thread = t;
        t.start();
    }

    void stop() { alive = false; Thread t = thread; if (t != null) LockSupport.unpark(t); }

    boolean put(FarCol c, boolean live) {
        long k = FarMesh.key(c.x, c.z);
        if (live) {
            FarCol old = store.get(k);
            if (c.same(old)) return false;
            store.put(k, c);
            n_live++;
        } else if (store.putIfAbsent(k, c) != null) return false;
        if (c.needs_th()) need_th.add(k);
        put_dirty(c);
        return true;
    }

    void put_dirty(FarCol c) {
        int rx = c.x >> 3, rz = c.z >> 3, lx = c.x & 7, lz = c.z & 7;
        for (int dz = lz == 0 ? -1 : 0; dz <= (lz == 7 ? 1 : 0); dz++)
            for (int dx = lx == 0 ? -1 : 0; dx <= (lx == 7 ? 1 : 0); dx++) dirty.add(FarMesh.key(rx + dx, rz + dz));
    }

    int level(double d) { double e = d - rd * 16; return e < 48 ? 0 : e < 144 ? 1 : e < 288 ? 2 : e < 480 ? 3 : 4; }

    double dist(int rx, int rz) {
        double px = pcx * 16 + 8, pz = pcz * 16 + 8;
        double x0 = rx * 128, z0 = rz * 128;
        double dx = px < x0 ? x0 - px : px > x0 + 128 ? px - x0 - 128 : 0;
        double dz = pz < z0 ? z0 - pz : pz > z0 + 128 ? pz - z0 - 128 : 0;
        return Math.sqrt(dx * dx + dz * dz);
    }

    @Override public void run() {
        try {
            while (alive) {
                FarColors c = cols;
                if (c == null || !c.done) { LockSupport.parkNanos(50_000_000L); continue; }
                long now = System.nanoTime();
                if (now - last_house > 1_000_000_000L) { house(); last_house = now; }
                if (rebuild_all) { rebuild_all = false; built.clear(); }
                if (done.size() < 8) {
                    FarMesh m = mesh_one(c, now);
                    if (m != null) { if (alive) done.add(m); else m.free(); continue; }
                }
                if (saves != null && read_some(c)) continue;
                if (net && net_some(c)) continue;
                LockSupport.parkNanos(30_000_000L);
            }
        } catch (Throwable t) {
            System.out.println("[openhouse] far terrain worker stopped: " + t);
        } finally {
            if (saves != null) saves.close();

            FarMesh m;
            while ((m = done.poll()) != null) m.free();
        }
    }

    FarMesh mesh_one(FarColors c, long now) {
        int r = radius, x0 = (pcx - r) >> 3, x1 = (pcx + r) >> 3, z0 = (pcz - r) >> 3, z1 = (pcz + r) >> 3;
        double reach = r * 16 + 64, best = Double.MAX_VALUE;
        int bx = 0, bz = 0, bl = 0;
        boolean any = false;
        for (int rz = z0; rz <= z1; rz++) for (int rx = x0; rx <= x1; rx++) {
            double d = dist(rx, rz);
            if (d > reach) continue;

            if (inside(rx, rz)) continue;
            long k = FarMesh.key(rx, rz);
            int lvl = level(d);
            long[] b = built.get(k);
            boolean want = b == null || b[0] != lvl || (dirty.contains(k) && now - b[1] > 1_500_000_000L);
            if (!want) continue;

            double score = (b == null ? 0 : 1e6) + d;
            if (score < best) { best = score; bx = rx; bz = rz; bl = lvl; any = true; }
        }
        if (!any) return null;
        long k = FarMesh.key(bx, bz);
        dirty.remove(k);
        built.put(k, new long[] { bl, now });
        n_built++;
        return FarMesh.build(bx, bz, bl, store, c);
    }

    boolean inside(int rx, int rz) {
        int in = rd - 3;
        return rx * 8 >= pcx - in && rx * 8 + 7 <= pcx + in && rz * 8 >= pcz - in && rz * 8 + 7 <= pcz + in;
    }

    boolean net_some(FarColors c) {
        boolean did = false;
        byte[] d;
        while ((d = net_in.poll()) != null) { did = true; got_any = true; take(d, c); }
        long now = System.nanoTime();
        asked.values().removeIf(t -> now - t > 20_000_000_000L);
        for (Iterator<Map.Entry<Long, Long>> it = none.entrySet().iterator(); it.hasNext(); ) { Map.Entry<Long, Long> e = it.next(); if (now - e.getValue() > 60_000_000_000L) { tried.remove(e.getKey()); it.remove(); } }
        long gap = got_any || first_ask == 0 || now - first_ask < 15_000_000_000L ? 250_000_000L : 15_000_000_000L;
        if (ask_out.isEmpty() && asked.size() < 64 && now - last_ask > gap && !missing.isEmpty()) {
            long[] k = new long[32];
            int n = 0;
            while (n < 32 && !missing.isEmpty()) {
                long v = missing.poll();
                if (store.containsKey(v) || tried.contains(v) || asked.containsKey(v)) continue;
                k[n++] = v; asked.put(v, now);
            }
            if (n > 0) { ask_out.add(java.util.Arrays.copyOf(k, n)); last_ask = now; if (first_ask == 0) first_ask = now; }
        }
        return did;
    }

    void take(byte[] d, FarColors c) {
        java.util.zip.Inflater inf = new java.util.zip.Inflater();
        try {
            inf.setInput(d, 1, d.length - 1);
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream(65536);
            byte[] buf = new byte[65536];
            while (!inf.finished() && bo.size() < (1 << 20)) {
                int r = inf.inflate(buf);
                if (r == 0 && (inf.needsInput() || inf.needsDictionary())) break;
                bo.write(buf, 0, r);
            }
            java.io.DataInputStream in = new java.io.DataInputStream(new java.io.ByteArrayInputStream(bo.toByteArray()));
            int n = in.readUnsignedShort();
            short[][] blk = new short[16][]; byte[][] dat = new byte[16][]; short[] th = new short[16]; int[] cxz = new int[2];
            for (int i = 0; i < n; i++) {
                boolean ok = FarPack.unpack(in, cxz, blk, dat, th);
                long k = FarMesh.key(cxz[0], cxz[1]);
                asked.remove(k);
                if (!ok) { tried.add(k); none.put(k, System.nanoTime()); n_nil++; continue; }
                FarCol col = new FarCol(cxz[0], cxz[1]);
                col.fill(blk, dat, null, c);
                System.arraycopy(th, 0, col.th, 0, 16);
                put(col, false);
                n_net++;
            }
        } catch (Throwable t) {

        } finally { inf.end(); }
    }

    boolean read_some(FarColors c) {
        if (missing.isEmpty()) return false;
        int n = 0;
        while (n < 16 && !missing.isEmpty()) {
            long k = missing.poll();
            if (store.containsKey(k) || !tried.add(k)) continue;
            n++;
            FarCol col = saves.read((int) (k >> 32), (int) k, c);
            if (col != null) put(col, false);
        }
        if (missing.isEmpty()) saves.close();
        return n > 0;
    }

    void house() {
        int r = radius, px = pcx, pz = pcz, keep = r + 6;
        for (Iterator<Long> it = store.keySet().iterator(); it.hasNext(); ) {
            long k = it.next();
            if (Math.max(Math.abs((int) (k >> 32) - px), Math.abs((int) k - pz)) > keep) it.remove();
        }
        tried.removeIf(k -> Math.max(Math.abs((int) (k >> 32) - px), Math.abs((int) (long) k - pz)) > keep);
        built.keySet().removeIf(k -> dist((int) (k >> 32), (int) (long) k) > r * 16 + 256);
        dirty.removeIf(k -> dist((int) (k >> 32), (int) (long) k) > r * 16 + 256);

        int cv = rd;
        StringBuilder rings = new StringBuilder();
        for (int ring = Math.max(1, rd); ring <= r; ring++) {
            int have = 0, all = ring * 8;
            for (int i = -ring; i < ring; i++) {
                if (store.containsKey(FarMesh.key(px + i, pz - ring))) have++;
                if (store.containsKey(FarMesh.key(px + ring, pz + i))) have++;
                if (store.containsKey(FarMesh.key(px - i, pz + ring))) have++;
                if (store.containsKey(FarMesh.key(px - ring, pz - i))) have++;
            }
            if (Far.LOG && ring < rd + 6) rings.append(ring).append(':').append(have).append('/').append(all).append(' ');
            if (have * 4 < all * 3) break;
            cv = ring;
        }
        cover = cv;
        if (Far.LOG) ring_dbg = rings.toString();
        if (saves != null || net) {
            List<long[]> l = new ArrayList<>();
            for (int z = pz - r; z <= pz + r; z++) for (int x = px - r; x <= px + r; x++) {
                long k = FarMesh.key(x, z);
                if (store.containsKey(k) || tried.contains(k)) continue;
                l.add(new long[] { (long) (x - px) * (x - px) + (long) (z - pz) * (z - pz), k });
            }
            l.sort((a, b) -> Long.compare(a[0], b[0]));
            missing.clear();
            for (long[] e : l) missing.add(e[1]);
        }
    }
}
