package openhouse.mod.mesh;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.PriorityBlockingQueue;
import net.minecraft.client.render.LightingCache;
import net.minecraft.client.render.TileEntityRenderDispatcher;
import net.minecraft.client.render.block.model.BlockModel;
import net.minecraft.client.render.block.model.BlockModelDispatcher;
import net.minecraft.client.render.block.model.RenderBlocks;
import net.minecraft.client.render.terrain.ChunkRenderer;
import net.minecraft.client.render.terrain.ChunkRendererMultiDraw;
import net.minecraft.client.render.terrain.RenderRegion;
import net.minecraft.client.render.terrain.TerrainRendererMultiDraw;
import net.minecraft.client.render.tessellator.TessellatorTerrainImpl;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.world.World;
import net.minecraft.core.world.chunk.Chunk;
import net.minecraft.core.world.chunk.ChunkCache;
import net.minecraft.core.world.pos.ChunkPos;
import net.minecraft.core.world.pos.ChunkTilePos;
import net.minecraft.core.world.pos.TilePos;
import net.minecraft.core.world.season.SeasonManager;
import openhouse.mod.CaveCull;
import org.joml.Vector3i;

public final class Mesh {
    private Mesh() { }
    public static final boolean OFF = !openhouse.gate.Speed.on("threadmesh");

    public static final boolean CHECK = Boolean.getBoolean("openhouse.threadmesh.check");

    static final int FAULT = Integer.getInteger("openhouse.threadmesh.fault", 0);
    static final java.util.concurrent.atomic.AtomicInteger meshed = new java.util.concurrent.atomic.AtomicInteger();

    static final int WORKERS = Integer.getInteger("openhouse.threadmesh.workers", Math.max(1, Math.min(2, Runtime.getRuntime().availableProcessors() / 4)));

    static final int MAX_INFLIGHT = WORKERS * 8, PRE_INFLIGHT = WORKERS * 6, NEAR_INFLIGHT = 96, MAX_KEEP = 120;
    static final long UPLOAD_BUDGET_NS = 3_000_000L, TAKE_BUDGET_NS = 1_500_000L, NEAR_TAKE_BUDGET_NS = 4_000_000L;
    static final long NEAR_WAIT_NS = 250_000_000L;

    public static final Bail BAIL = new Bail();
    public static final class Bail extends RuntimeException { Bail() { super("mesh bail", null, false, false); } }
    static Bail bail(String why) { if (Thread.currentThread() instanceof Worker w) w.why = why; return BAIL; }

    static volatile boolean broke;
    static boolean inited, ready;
    public static boolean on() { return !OFF && !broke; }

    public static long te_missing, take_held, evicted, jobs, uploads, stale, bails, mains, unloaded, prefetched, waited, wait_ns, take_ns, upload_ns_total, mesh_ns, budget_held;
    public static long checked, same, diff, check_bail, check_bytes, check_graph_diff;
    public static String why_off = "";

    public interface Slot {
        Object openhouse$job();
        void openhouse$job(Object j);
        int openhouse$gen();
        void openhouse$bump();
        int openhouse$nofill();
        void openhouse$nofill(int frame);
    }

    public interface Tr { TerrainRendererMultiDraw openhouse$tr(); }

    public interface Cr {
        TilePos openhouse$mpos();
        Vector3i openhouse$msize();
        List<TileEntity> openhouse$tes();
        List<TileEntity> openhouse$gtes();
        void openhouse$compiled(boolean c);
        boolean openhouse$compiled_get();
    }

    public static final class Worker extends Thread {
        final RenderBlocks rb = new RenderBlocks();
        final LightingCache lc = new LightingCache();
        final TilePos portal_q = new TilePos();
        final CaveCull.Scratch cc = new CaveCull.Scratch();
        volatile Clones.Set set;
        String why;
        int te_id = -1;
        Job cur;
        Worker(int i) { super("OpenHouse mesh " + i); setDaemon(true); setPriority(Thread.NORM_PRIORITY - 1); }
        @Override public void run() {
            for (;;) {
                Job j;
                try { j = queue.take(); } catch (InterruptedException e) { return; }
                work(j, this);
            }
        }
    }

    static final PriorityBlockingQueue<Job> queue = new PriorityBlockingQueue<>(64, (a, b) -> a.prio != b.prio ? Integer.compare(a.prio, b.prio) : Long.compare(a.seq, b.seq));
    static long seq;
    static Worker[] workers;
    static Object[] orig;
    static boolean[] safe;
    static boolean[] te_reader = new boolean[0];
    static int set_epoch = -1, set_gen;

    static final class Job {
        final ChunkRendererMultiDraw cr;
        final int gen, stale_all, epoch, x0, y0, z0;
        final double tx, tz;
        final Snap snap;
        final Chunk[] chunks;
        final int[] te_cells;
        final int te_n;
        int set_epoch, frame, prio;
        long seq;
        Object[] orig; boolean[] safe;
        long t0 = System.nanoTime();
        boolean near, check, shared_buf;
        int[] pc; long[] pm;
        final TessellatorTerrainImpl[] tess = new TessellatorTerrainImpl[2];
        final boolean[] rendered = new boolean[2];
        int passes, bail_id = -1;
        long graph = -1L; boolean has_graph;
        boolean lit, bail, dead, freed;
        volatile boolean done;
        Throwable err;
        String why;
        int te_id = -1;
        long ns;
        Job(ChunkRendererMultiDraw cr, int gen, int x0, int y0, int z0, double tx, double tz, Snap snap, Chunk[] chunks, int[] te_cells, int te_n) {
            this.cr = cr; this.gen = gen; this.stale_all = Mesh.stale_all; this.epoch = Mesh.epoch;
            this.x0 = x0; this.y0 = y0; this.z0 = z0; this.tx = tx; this.tz = tz; this.snap = snap; this.chunks = chunks;
            this.te_cells = te_cells; this.te_n = te_n;
        }
    }
    static int alive;
    static int inflight() { int n = 0; for (Job j : all) if (!j.done) n++; return n; }
    static final List<Job> all = new ArrayList<>();
    public static int epoch, stale_all;

    static final ConcurrentLinkedQueue<Snap.Buf> bufs = new ConcurrentLinkedQueue<>();
    static final ConcurrentLinkedQueue<TessellatorTerrainImpl> tess_pool = new ConcurrentLinkedQueue<>();

    static final int POOL_MAX = 24;
    static Snap.Buf buf_take() { Snap.Buf b = bufs.poll(); return b != null ? b : new Snap.Buf(); }
    static void buf_give(Snap.Buf b) { if (b != null && bufs.size() < POOL_MAX) bufs.add(b); }
    static TessellatorTerrainImpl tess_take() {
        TessellatorTerrainImpl t = tess_pool.poll();
        return t != null ? t : new TessellatorTerrainImpl(256 * 1024);
    }
    static void tess_give(TessellatorTerrainImpl t) {
        if (t == null) return;
        t.drawing = false;
        t.setTranslation(0, 0, 0);
        if (tess_pool.size() < POOL_MAX) tess_pool.add(t);
    }

    static void free(Job j) {
        synchronized (j) {
            if (j.freed) return;
            if (!j.done) { j.dead = true; return; }
            j.freed = true;
        }
        for (int i = 0; i < 2; i++) { tess_give(j.tess[i]); j.tess[i] = null; }
        if (all.remove(j)) alive--;
    }

    static void work(Job j, Worker w) {
        long t0 = System.nanoTime();
        w.cur = j;
        try { mesh(j, w); }
        catch (Bail b) { j.bail = true; j.why = w.why; w.why = null; j.te_id = w.te_id; w.te_id = -1; }
        catch (Throwable t) { j.err = t; }
        j.ns = System.nanoTime() - t0;

        if (!j.shared_buf) buf_give(j.snap.b);
        boolean free_now;
        if (j.bail || j.err != null) { for (int i = 0; i < 2; i++) { tess_give(j.tess[i]); j.tess[i] = null; } }
        synchronized (j) { j.done = true; free_now = j.dead; j.notifyAll(); }
        if (free_now) {
            synchronized (j) { j.freed = true; }
            for (int i = 0; i < 2; i++) { tess_give(j.tess[i]); j.tess[i] = null; }
        }
    }

    static void mesh(Job j, Worker w) throws Exception {
        if (FAULT > 0 && meshed.incrementAndGet() == FAULT) throw new IllegalStateException("test fault");
        Snap s = j.snap;
        Clones.Set st = w.set;
        if (st == null || st.epoch != j.set_epoch) {
            st = Clones.build(j.orig, j.safe);
            st.epoch = j.set_epoch;
            w.set = st;
        }

        TilePos pos = new TilePos(0, 0, 0);
        for (int pass = 0; pass < 2; pass++) {
            boolean more = false, rendered = false, started = false;
            TessellatorTerrainImpl t = null;
            for (pos.y = j.y0; pos.y < j.y0 + 16; pos.y++)
                for (pos.z = j.z0; pos.z < j.z0 + 16; pos.z++)
                    for (pos.x = j.x0; pos.x < j.x0 + 16; pos.x++) {
                        Block<?> b = s.getBlockType(pos);
                        if (!started) {
                            started = true;
                            t = tess_take();
                            j.tess[pass] = t;
                            t.startDrawingQuads();
                            t.setTranslation(j.tx, 0.0, j.tz);
                        }
                        int id = b.id();
                        BlockModel<?> m = Clones.model(st, id);
                        if (m == null) { j.bail_id = id; throw bail("no copy of block " + id); }
                        if (m.renderLayer() != pass) more = true;
                        else {
                            t.setLightmapCoord2i(15, 15);
                            t.setColor4i(255, 255, 255, 255);
                            t.setTextureUV(0.0, 0.0);
                            t.setShade1i(255);
                            rendered |= m.render(t, s, pos);
                        }
                    }
            j.rendered[pass] = rendered;
            j.passes = pass + 1;
            if (!more) break;
        }
        j.lit = s.lit;
        if (!CaveCull.OFF) {
            try { j.graph = CaveCull.graph(s, j.x0, j.y0, j.z0, w.cc); } catch (Bail b) { j.graph = -1L; w.why = null; }
            j.has_graph = true;
        }
    }

    static boolean init() {
        if (inited) return ready;
        inited = true;
        try {
            String bad = env_check();
            if (bad == null) bad = find_after();
            if (bad != null) { why_off = bad; System.out.println("[OpenHouse] threaded meshing off: " + bad); return false; }
            Clones.game_src = BlockModel.class.getProtectionDomain().getCodeSource();
            workers = new Worker[WORKERS];
            for (int i = 0; i < WORKERS; i++) workers[i] = new Worker(i);
            if (!refresh()) return false;
            for (Worker w : workers) w.start();
            ready = true;
        } catch (Throwable t) { broke(t); }
        return ready;
    }

    static String env_check() {
        try { if (Class.forName("openhouse.mod.lod.Lod").getMethod("on").invoke(null).equals(Boolean.TRUE)) return "lod on"; } catch (Throwable t) { }
        if (Clones.U == null) return "no unsafe";

        Class<?>[] need = { ChunkRendererMultiDraw.class, RenderBlocks.class, LightingCache.class,
                TessellatorTerrainImpl.class, ChunkCache.class, Chunk.class, net.minecraft.core.world.chunk.ChunkSection.class, Block.class, Blocks.class,
                BlockModelDispatcher.class, net.minecraft.client.render.block.color.BlockColorDispatcher.class, net.minecraft.client.render.texture.stitcher.IconCoordinate.class };
        Clones.game_src = BlockModel.class.getProtectionDomain().getCodeSource();
        for (Class<?> c : need) if (!Clones.clean(c)) return "touched: " + c.getName() + " (" + Clones.last_foreign + ")";

        if (!MeshPlugin.done.contains("net.minecraft.client.render.block.model.BlockModelStandard")) return "not rewritten: BlockModelStandard";
        if (!MeshPlugin.done.contains("org.useless.dragonfly.models.block.mojang.StaticBlockModelMojang")) return "not rewritten: StaticBlockModelMojang";
        return null;
    }

    static boolean refresh() {
        long t0 = System.nanoTime();
        try {
            int n = Blocks.blocksList.length;
            boolean[] sf = Clones.safe_ids(n);
            Object[] og = Clones.origs(n);
            if (te_reader.length != n) te_reader = new boolean[n];

            Object[] pt = new Object[n];
            java.util.Set<Object> ps = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
            for (int id = 0; id < n; id++) if (sf[id]) { Object c = Clones.paint_of(Blocks.getBlock(id)); if (c != null) { pt[id] = c; ps.add(c); } }
            if (orig == null || !java.util.Arrays.equals(sf, safe) || !same(og, orig) || !same(pt, paint)) { safe = sf; orig = og; set_gen++; }
            paint = pt; paints = ps;
            if (refresh_logged++ < 2) {
                int ok = 0; for (boolean b : sf) if (b) ok++;
                System.out.println("[OpenHouse] threaded meshing: " + ok + " of " + n + " block ids on workers" + (Clones.last_foreign != null ? " (last held back: " + Clones.last_foreign + ")" : ""));
            }
            set_epoch = epoch;
            refresh_ns_max = Math.max(refresh_ns_max, System.nanoTime() - t0);
            frame_refresh_ns += System.nanoTime() - t0;
            return true;
        } catch (Throwable t) { broke(t); return false; }
    }

    static int refresh_logged;

    static Object[] paint = new Object[0];
    static volatile java.util.Set<Object> paints = java.util.Collections.emptySet();
    static int[] j_pc; static long[] j_pm;

    static void paint_cells(ChunkCache cache, short[] bl, TilePos pos) {
        j_pc = null; j_pm = null;
        if (bl == null) return;
        Object[] pt = paint;
        TilePos tp = new TilePos(0, 0, 0);
        for (int i = 0; i < 4096; i++) {
            int bid = Blocks.getBlock(bl[i] & 16383).id();
            if (bid >= pt.length || pt[bid] == null) continue;
            if (j_pc == null) { j_pc = new int[4096]; j_pm = new long[64]; }
            tp.set(pos.x + (i & 15), pos.y + (i >> 8), pos.z + (i >> 4 & 15));
            j_pc[i] = ((net.minecraft.client.render.block.color.BlockColor) pt[bid]).getWorldColor(cache, tp, 0);
            j_pm[i >> 6] |= 1L << (i & 63);
            painted++;
        }
    }
    public static long painted;

    static boolean same(Object[] a, Object[] b) {
        if (a.length != b.length) return false;
        for (int i = 0; i < a.length; i++) if (a[i] != b[i]) return false;
        return true;
    }

    static java.lang.reflect.Method[] after = new java.lang.reflect.Method[0];
    static String find_after() {
        java.util.List<openhouse.gate.Clash.Hook> l = new java.util.ArrayList<>(openhouse.gate.Clash.replay);
        l.sort((x, y) -> Integer.compare(x.prio, y.prio));
        java.lang.reflect.Method[] r = new java.lang.reflect.Method[l.size()];
        for (int i = 0; i < r.length; i++) {
            openhouse.gate.Clash.Hook h = l.get(i);
            java.lang.reflect.Method hit = null; int n = 0;
            for (java.lang.reflect.Method m : ChunkRendererMultiDraw.class.getDeclaredMethods()) {
                org.spongepowered.asm.mixin.transformer.meta.MixinMerged mm = m.getAnnotation(org.spongepowered.asm.mixin.transformer.meta.MixinMerged.class);
                if (mm == null || !mm.mixin().equals(h.mixin)) continue;
                if (!(m.getName().equals(h.hname) || m.getName().endsWith("$" + h.hname))) continue;
                if (!org.objectweb.asm.Type.getMethodDescriptor(m).equals(h.hdesc)) continue;
                hit = m; n++;
            }
            if (n != 1) return "can't stand in for " + h.mixin + "." + h.hname + " on rebuild (" + n + " found)";
            hit.setAccessible(true);
            r[i] = hit;
        }
        after = r;
        return null;
    }
    public static void after(ChunkRendererMultiDraw cr, boolean priority, boolean ret) {
        for (java.lang.reflect.Method m : after) {
            org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> c = new org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<>("rebuild", false, ret);
            Object self = java.lang.reflect.Modifier.isStatic(m.getModifiers()) ? null : cr;
            try {
                if (m.getParameterCount() == 2) m.invoke(self, priority, c); else m.invoke(self, c);
            } catch (java.lang.reflect.InvocationTargetException e) { throw sneaky(e.getCause()); }
            catch (IllegalAccessException e) { throw new IllegalStateException(e); }
        }
    }
    @SuppressWarnings("unchecked")
    static <T extends Throwable> RuntimeException sneaky(Throwable t) throws T { throw (T) t; }

    static boolean safe_id(int id) { boolean[] s = safe; return s != null && id < s.length && s[id]; }

    static boolean safe(Block<?> b) { return safe_id(b.id()); }
    public static boolean worker_block(Block<?> b) { return !OFF && !broke && safe_id(b.id()); }

    public static void broke(Throwable t) {
        if (broke) return;
        broke = true;
        why_off = String.valueOf(t);
        System.out.println("[OpenHouse] threaded meshing off for this run: " + t);
        t.printStackTrace(System.out);
        drop_all();
    }

    static void drop_all() {
        for (Job j : new ArrayList<>(all)) { ((Slot) j.cr).openhouse$job(null); free(j); }
        all.clear();
        alive = 0;
        queue.clear();
        near_wait.clear();
    }

    public static void moved(ChunkRenderer cr) {
        Job j = (Job) ((Slot) cr).openhouse$job();
        if (j == null) return;
        ((Slot) cr).openhouse$job(null);
        near_wait.remove(j);
        free(j);
    }

    public static void renderers_changed() {
        epoch++;

        MeshTL.tex.clear();
        if (!all.isEmpty() || !queue.isEmpty()) drop_all();
    }

    public static void all_stale() { stale_all++; }

    static boolean direct;
    static long frame_upload_ns;
    static int frame_uploads; public static int frame;
    static final List<Job> near_wait = new ArrayList<>();
    static SeasonManager frozen;
    static long frozen_time = Long.MIN_VALUE;
    static World frozen_world;

    public static void new_frame() { last_frame_ns = frame_ns; frame_ns = 0; frame_upload_ns = 0; frame_uploads = 0; frame_take_ns = 0; frame_wait_ns = 0; frame_refresh_ns = 0; frame_takes = 0; frame++; }
    public static long frame_take_ns, frame_wait_ns, frame_refresh_ns; public static int frame_takes;
    public static String frame_str() { return String.format("t%d/%.1f u%d/%.1f w%.1f r%.1f", frame_takes, frame_take_ns / 1e6, frame_uploads, frame_upload_ns / 1e6, frame_wait_ns / 1e6, frame_refresh_ns / 1e6); }

    public static long frame_ns, last_frame_ns, refresh_ns_max;

    public static int rebuild(ChunkRendererMultiDraw cr, boolean priority) {
        if (direct || OFF || !cr.isDirty() || cr.getClass() != ChunkRendererMultiDraw.class) return -1;

        if (openhouse.mod.OldMesh.wide) return -1;
        if (broke) return -1;
        if (!DirtyFastMain.main()) return -1;
        long t0 = System.nanoTime();
        try {
            if (!init()) return -1;
            if (CHECK) return check_start(cr, priority);
            return rebuild0(cr, priority);
        } catch (Throwable t) { broke(t); return -1; }
        finally { frame_ns += System.nanoTime() - t0; }
    }

    static int rebuild0(ChunkRendererMultiDraw cr, boolean priority) {
        Slot sl = (Slot) cr;
        Job j = (Job) sl.openhouse$job();
        if (j != null) {
            if (!j.done) return 0;
            int r = claim(cr, j, priority);
            if (r != 2) return r;
        }
        return submit(cr, priority, false);
    }

    static int claim(ChunkRendererMultiDraw cr, Job j, boolean near) {
        Slot sl = (Slot) cr;
        if (j.err != null) { Throwable t = j.err; sl.openhouse$job(null); free(j); broke(t); return -1; }
        if (j.bail) {
            sl.openhouse$job(null); free(j); bails++;
            if (j.why != null) bail_why.merge(j.why, 1, Integer::sum);
            if (j.te_id > 0 && j.te_id < te_reader.length) te_reader[j.te_id] = true;
            if (bails <= 20) System.out.println("[OpenHouse] mesh: section " + j.x0 + "," + j.y0 + "," + j.z0 + " built by bta (" + (j.why != null ? j.why : j.bail_id >= 0 ? "block id " + j.bail_id : "?") + ")");
            return -1;
        }
        if (j.epoch != epoch) { sl.openhouse$job(null); free(j); return 2; }
        if (!near && frame_uploads > 0 && frame_upload_ns > UPLOAD_BUDGET_NS) { budget_held++; return 0; }
        sl.openhouse$job(null);
        long t0 = System.nanoTime();
        upload(cr, j);
        long dt = System.nanoTime() - t0;
        frame_upload_ns += dt; frame_uploads++; upload_ns_total += dt; uploads++; mesh_ns += j.ns;
        boolean fresh = j.gen == sl.openhouse$gen() && j.stale_all == stale_all;
        free(j);
        if (fresh) return 1;
        stale++;
        return 2;
    }

    static void upload(ChunkRendererMultiDraw cr, Job j) {
        Cr c = (Cr) cr;
        TerrainRendererMultiDraw tr = ((Tr) cr).openhouse$tr();
        tr.chunkDeleted(cr);
        Chunk.isLit = j.lit;
        List<TileEntity> tes = c.openhouse$tes();
        java.util.Set<TileEntity> last = new HashSet<>(tes);
        tes.clear();
        ChunkRenderer.updates++;
        ChunkTilePos q = new ChunkTilePos();
        for (int i = 0; i < j.te_n; i++) {
            int cell = j.te_cells[i];
            int x = j.x0 + (cell & 15), z = j.z0 + (cell >> 4 & 15), y = j.y0 + (cell >> 8);
            Chunk ch = j.chunks[((z >> 4) - (j.z0 >> 4) + 1) * 3 + (x >> 4) - (j.x0 >> 4) + 1];
            TileEntity te = ch.getTileEntity(q.set(x, y, z));
            if (te != null && TileEntityRenderDispatcher.instance.hasRenderer(te)) tes.add(te);
        }
        for (int p = 0; p < j.passes; p++) {
            tr.chunkRendered(cr, j.tess[p], p);
            j.tess[p].setTranslation(0.0, 0.0, 0.0);
            if (j.rendered[p]) cr.emptyBitSet &= (byte) ~(1 << p);
        }
        HashSet<TileEntity> nw = new HashSet<>(tes);
        nw.removeAll(last);
        List<TileEntity> g = c.openhouse$gtes();
        g.addAll(nw);
        tes.forEach(last::remove);
        g.removeAll(last);
        c.openhouse$compiled(true);
        if (j.has_graph) ((CaveCull.Node) cr).openhouse$graph(j.graph);
    }

    static final int NOT_LOADED = -2, UNSAFE = -3;
    static int last_take;

    static int submit(ChunkRendererMultiDraw cr, boolean priority, boolean prefetch) {
        boolean compiled_near = priority && ((Cr) cr).openhouse$compiled_get();

        if (!compiled_near && inflight() >= (prefetch ? PRE_INFLIGHT : priority ? NEAR_INFLIGHT : MAX_INFLIGHT)) return 0;

        if (!compiled_near && frame_take_ns > (priority ? NEAR_TAKE_BUDGET_NS : TAKE_BUDGET_NS)) { take_held++; return 0; }
        if (alive >= MAX_KEEP && !evict()) return 0;
        long t0 = System.nanoTime();
        Job j = take(cr, priority, prefetch, null);

        long dt = System.nanoTime() - t0;
        take_ns += dt; frame_take_ns += dt; frame_takes++;
        if (j == null) {
            if (last_take == UNSAFE) { mains++; return -1; }
            unloaded++;
            return 0;
        }
        j.set_epoch = set_gen; j.orig = orig; j.safe = safe;
        j.frame = frame;
        j.near = compiled_near;
        jobs++;
        alive++;
        all.add(j);
        ((Slot) cr).openhouse$job(j);
        j.prio = compiled_near ? 0 : priority ? 1 : prefetch ? 3 : 2;
        j.seq = seq++;
        if (compiled_near) near_wait.add(j);
        queue.add(j);
        if (prefetch) prefetched++;
        return 0;
    }

    static Job take(ChunkRendererMultiDraw cr, boolean priority, boolean prefetch, Snap.Buf shared) {
        Cr c = (Cr) cr;
        TilePos pos = c.openhouse$mpos();
        Vector3i size = c.openhouse$msize();
        if (size.x != 16 || size.y != 16 || size.z != 16 || (pos.x & 15) != 0 || (pos.y & 15) != 0 || (pos.z & 15) != 0) { last_take = UNSAFE; return null; }
        World w = cr.getWorld();
        int cx = pos.x >> 4, cz = pos.z >> 4, sy = pos.y >> 4;

        if (prefetch && !quiet(w, cx, cz)) { last_take = NOT_LOADED; return null; }

        ChunkCache cache = new ChunkCache(w, new TilePos(pos.x - 1, pos.y - 1, pos.z - 1), new TilePos(pos.x + 17, pos.y + 17, pos.z + 17), priority);
        if (!cache.allLoaded()) { last_take = NOT_LOADED; return null; }
        Chunk[] chunks = new Chunk[9];
        for (int k = 0; k < 3; k++) for (int i = 0; i < 3; i++) chunks[k * 3 + i] = cache.getChunk(new ChunkPos(cx - 1 + i, cz - 1 + k));
        if (set_epoch != epoch && !refresh()) { last_take = UNSAFE; return null; }
        Snap.Buf b = shared != null ? shared : buf_take();
        Snap.fill(b, chunks, sy - 1);
        Snap s = new Snap(b, cx - 1, cz - 1, sy - 1, w, season(w));

        int[] te = null; int te_n = 0;
        int ctr = 4 * 3 + 1;
        short[] bl = b.has_bl[ctr] ? b.bl[ctr] : null;
        BlockModelDispatcher disp = BlockModelDispatcher.getInstance();
        Object[] og = orig;
        boolean bad = false;
        if (stamp.length != og.length) stamp = new int[og.length];
        if (++stamp_n == 0) { java.util.Arrays.fill(stamp, 0); stamp_n = 1; }
        for (int i = 0; i < 4096 && !bad; i++) {
            int id = bl == null ? 0 : bl[i] & 16383;
            if (id < stamp.length && stamp[id] == stamp_n) { if (Blocks.isEntityTile[Blocks.getBlock(id).id()]) te = te_add(te, te_n++, i); continue; }
            Block<?> bk = Blocks.getBlock(id);
            int bid = bk.id();
            if (!safe_id(bid) || te_reader[bid]) { bad = true; break; }
            if (id < stamp.length) stamp[id] = stamp_n;
            if (og[bid] != disp.getDispatch(bk)) {

                if (!refresh()) { bad = true; break; }
                og = orig;
                if (!safe_id(bid) || og[bid] != disp.getDispatch(bk)) { bad = true; break; }
            }
            if (Blocks.isEntityTile[bid]) te = te_add(te, te_n++, i);
        }

        for (int i = 0; i < te_n && !bad; i++) {
            int cell = te[i];
            int x = pos.x + (cell & 15), z = pos.z + (cell >> 4 & 15), y = pos.y + (cell >> 8);
            TileEntity t = chunks[4].tileEntityMap.get(new ChunkTilePos(x & 15, y, z & 15));
            if (t == null || t.isInvalid()) { bad = true; te_missing++; }
        }
        if (!bad) bad = !border_ok(s, pos.x, pos.y, pos.z);
        if (bad) { if (shared == null) buf_give(b); last_take = UNSAFE; return null; }
        paint_cells(cache, bl, pos);
        columns(s, w, pos.x, pos.z);
        RenderRegion<?> region = ((Tr) cr).openhouse$tr().getRenderRegionAtBlockPos(pos.x, pos.z);
        Job nj = new Job(cr, ((Slot) cr).openhouse$gen(), pos.x, pos.y, pos.z, -(region.posX << 9), -(region.posZ << 9), s, chunks, te, te_n);
        nj.pc = j_pc; nj.pm = j_pm; j_pc = null; j_pm = null;
        return nj;
    }

    static boolean evict() {
        Job old = null;
        for (Job j : all) if (j.done && !j.check && !near_wait.contains(j) && (old == null || j.frame < old.frame)) old = j;
        if (old == null) return false;
        ((Slot) old.cr).openhouse$job(null);
        free(old);
        evicted++;
        return true;
    }

    static java.lang.reflect.Field loaded_f;
    static boolean quiet(World w, int cx, int cz) {
        net.minecraft.core.world.chunk.provider.ChunkProvider cp = w.getChunkProvider();
        if (cp instanceof net.minecraft.client.world.chunk.provider.ChunkProviderClient) {
            for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) if (!w.isChunkLoaded(new ChunkPos(cx + i, cz + k))) return false;
            return true;
        }
        if (!(cp instanceof net.minecraft.core.world.chunk.provider.ChunkProviderThreaded)) return false;
        try {
            if (loaded_f == null) {
                loaded_f = net.minecraft.core.world.chunk.provider.ChunkProviderThreaded.class.getDeclaredField("loadedChunks");
                loaded_f.setAccessible(true);
            }
            java.util.Map<?, ?> m = (java.util.Map<?, ?>) loaded_f.get(cp);
            synchronized (m) {
                for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) {
                    Object c = m.get(new ChunkPos(cx + i, cz + k));
                    if (!(c instanceof Chunk ch) || !ch.isTerrainPopulated) return false;
                }
            }
            return true;
        } catch (Throwable t) { return false; }
    }

    static int[] stamp = new int[0];
    static int stamp_n;
    static int[] te_add(int[] te, int n, int cell) {
        if (te == null) te = new int[64];
        else if (n == te.length) te = java.util.Arrays.copyOf(te, n * 2);
        te[n] = cell;
        return te;
    }

    static boolean border_ok(Snap s, int x0, int y0, int z0) {
        int h = s.height;
        for (int y = y0 - 1; y <= y0 + 16; y++) {
            if (y < 0 || y >= h) continue;
            boolean ey = y == y0 - 1 || y == y0 + 16;
            for (int z = z0 - 1; z <= z0 + 16; z++) {
                boolean ez = z == z0 - 1 || z == z0 + 16;
                for (int x = x0 - 1; x <= x0 + 16; x++) {
                    if (!ey && !ez && x != x0 - 1 && x != x0 + 16) { x = x0 + 15; continue; }
                    if (!safe_id(Blocks.getBlock(s.id_at(x, y, z)).id())) return false;
                }
            }
        }
        return true;
    }

    static void columns(Snap s, World w, int x0, int z0) {
        TilePos p = null;
        for (int z = z0 - 1; z <= z0 + 16; z++)
            for (int x = x0 - 1; x <= x0 + 16; x++) {
                int c = (((z >> 4) - s.cz0) * 3) + ((x >> 4) - s.cx0), i = (x & 15) * 16 + (z & 15);
                if (s.b.tmp[c][i] == Double.NEGATIVE_INFINITY) { if (p == null) p = new TilePos(); s.b.tmp[c][i] = w.getBlockTemperature(p.set(x, 0, z)); }
                if (s.b.hum[c][i] == Double.NEGATIVE_INFINITY) { if (p == null) p = new TilePos(); s.b.hum[c][i] = w.getBlockHumidity(p.set(x, 0, z)); }
                if (s.b.vry[c][i] == Double.NEGATIVE_INFINITY) { if (p == null) p = new TilePos(); s.b.vry[c][i] = w.getBlockVariety(p.set(x, 0, z)); }
            }
    }

    static SeasonManager season(World w) {
        long t = w.getWorldTime();
        if (w == frozen_world && t == frozen_time) return frozen;
        frozen_world = w; frozen_time = t;
        SeasonManager sm = w.getSeasonManager();
        try {
            frozen = sm != null && Clones.clean(sm.getClass()) ? new Snap.Frozen(w, sm) : null;
        } catch (Throwable e) { frozen = null; }
        return frozen;
    }

    public static void dirty_tail(List<ChunkRenderer> dirty) {
        if (!ready || broke || CHECK) return;
        long t0 = System.nanoTime();
        try {
            if (!near_wait.isEmpty()) near_tail(dirty);
            prefetch_tail(dirty);
        } catch (Throwable t) { broke(t); }
        frame_ns += System.nanoTime() - t0;
    }

    static void near_tail(List<ChunkRenderer> dirty) {
        long t0 = System.nanoTime(), until = t0 + NEAR_WAIT_NS;
        for (Job j : near_wait) {
            synchronized (j) {
                while (!j.done) {
                    long left = until - System.nanoTime();
                    if (left <= 0) break;
                    try { j.wait(Math.max(1, left / 1_000_000L), 0); } catch (InterruptedException e) { break; }
                }
            }
        }
        wait_ns += System.nanoTime() - t0; frame_wait_ns += System.nanoTime() - t0;
        List<Job> js = new ArrayList<>(near_wait);
        near_wait.clear();
        for (Job j : js) {
            if (!j.done) { broke(new IllegalStateException("mesh worker stuck")); return; }
            ChunkRendererMultiDraw cr = j.cr;
            if (((Slot) cr).openhouse$job() != j) continue;
            waited++;
            int r = claim(cr, j, true);
            if (r == -1 && !broke) {
                direct = true;
                try { r = cr.rebuild(true) ? 1 : 0; } finally { direct = false; }
            } else if (r == 2) {

                r = 0;
            }
            if (r == 1) { cr.setDirty(false); dirty.remove(cr); }
        }
    }

    static final boolean PREFETCH = !"0".equals(System.getProperty("openhouse.threadmesh.prefetch"));
    static final int K = 24;
    static final ChunkRendererMultiDraw[] cand = new ChunkRendererMultiDraw[K];
    static final float[] cand_d = new float[K];
    static int next_scan, scan_gap = 2;
    static void prefetch_tail(List<ChunkRenderer> dirty) {

        long now = System.nanoTime();
        for (int i = all.size() - 1; i >= 0; i--) {
            Job j = all.get(i);
            if (j.done && !j.check && now - j.t0 > 3_000_000_000L && !near_wait.contains(j)) { ((Slot) j.cr).openhouse$job(null); free(j); evicted++; }
        }
        if (!PREFETCH || openhouse.mod.DirtyFast.OFF || frame < next_scan) return;
        int room = PRE_INFLIGHT - inflight();
        if (room <= 0) { next_scan = frame + 1; return; }
        int n = 0, df = openhouse.mod.DirtyFast.frame;
        for (int i = 0, sz = dirty.size(); i < sz; i++) {
            ChunkRenderer cr = dirty.get(i);
            if (!cr.visible) continue;
            openhouse.mod.DirtyFast.Cached c = (openhouse.mod.DirtyFast.Cached) cr;
            if (c.openhouse$frame() != df) continue;
            float d = c.openhouse$dist();
            if (d <= 2048.0F || (n == K && d >= cand_d[K - 1]) || !(cr instanceof ChunkRendererMultiDraw m)) continue;
            int k = n < K ? n++ : K - 1;
            while (k > 0 && cand_d[k - 1] > d) { cand[k] = cand[k - 1]; cand_d[k] = cand_d[k - 1]; k--; }
            cand[k] = m; cand_d[k] = d;
        }
        int sent = 0;
        for (int i = 0; i < n; i++) {
            ChunkRendererMultiDraw cr = cand[i];
            cand[i] = null;
            if (room <= 0 || cr.getClass() != ChunkRendererMultiDraw.class) continue;
            Slot sl = (Slot) cr;
            if (sl.openhouse$job() != null || !cr.isDirty() || frame - sl.openhouse$nofill() < 20) continue;
            submit(cr, false, true);
            if (sl.openhouse$job() == null) sl.openhouse$nofill(frame);
            else { room--; sent++; }
        }
        scan_gap = sent > 0 ? 2 : Math.min(64, scan_gap * 2);
        next_scan = frame + scan_gap;
    }

    static ChunkRendererMultiDraw check_cr;
    static Job[] check_jobs;
    static Snap.Buf check_buf;
    static byte[][] cap = new byte[2][];
    static int[] cap_len = new int[2], cap_vtx = new int[2];
    static int cap_passes;
    static byte empty_before;
    static int check_logged;
    public static final java.util.Map<String, Integer> bail_why = new java.util.TreeMap<>();

    static int check_start(ChunkRendererMultiDraw cr, boolean priority) {
        if (check_cr != null) return -1;
        Snap.Buf b = buf_take();
        Job first = take(cr, priority, false, b);
        if (first == null) { buf_give(b); if (last_take == UNSAFE) mains++; return -1; }
        check_jobs = new Job[WORKERS];
        for (int i = 0; i < WORKERS; i++) {
            Job j = i == 0 ? first : new Job(cr, first.gen, first.x0, first.y0, first.z0, first.tx, first.tz,
                    new Snap(b, first.snap.cx0, first.snap.cz0, first.snap.sy0, cr.getWorld(), first.snap.season), first.chunks, first.te_cells, first.te_n);
            j.set_epoch = set_gen; j.orig = orig; j.safe = safe; j.check = true; j.shared_buf = true; j.pc = first.pc; j.pm = first.pm;
            check_jobs[i] = j;
            all.add(j); alive++;
            j.seq = seq++;
            queue.add(j);
        }
        check_buf = b;
        check_cr = cr;
        cap_passes = 0;
        empty_before = cr.emptyBitSet;
        return -1;
    }

    public static void captured(ChunkRendererMultiDraw cr, TessellatorTerrainImpl t, int pass) {
        if (cr != check_cr || check_jobs == null) return;
        java.nio.ByteBuffer bb = t.data.getBuffer();
        int n = bb.position();
        if (cap[pass] == null || cap[pass].length < n) cap[pass] = new byte[Math.max(n, 1 << 16)];
        for (int i = 0; i < n; i++) cap[pass][i] = bb.get(i);
        cap_len[pass] = n; cap_vtx[pass] = t.data.vertexCount;
        cap_passes = Math.max(cap_passes, pass + 1);
    }

    public static void check_end(ChunkRendererMultiDraw cr, boolean built) {
        if (cr != check_cr || check_jobs == null) return;
        Job[] js = check_jobs;
        check_jobs = null; check_cr = null;
        for (Job j : js) {
            synchronized (j) {
                long until = System.nanoTime() + 2_000_000_000L;
                while (!j.done && System.nanoTime() < until) { try { j.wait(50); } catch (InterruptedException e) { break; } }
            }
        }
        for (Job j : js) {
            if (!j.done) { broke(new IllegalStateException("check: worker stuck")); return; }
            if (j.err != null) { broke(j.err); return; }
        }
        if (built) {
            long g = ((CaveCull.Node) cr).openhouse$hasGraph() ? ((CaveCull.Node) cr).openhouse$graph() : -1L;
            for (Job j : js) {
                if (j.bail) { check_bail++; if (j.why != null) bail_why.merge(j.why, 1, Integer::sum); continue; }
                checked++;
                boolean ok = j.passes == cap_passes;
                byte want = empty_before;
                for (int p = 0; p < j.passes; p++) if (j.rendered[p]) want &= (byte) ~(1 << p);
                if (want != cr.emptyBitSet) ok = false;
                String why = ok ? null : "passes " + j.passes + " vs " + cap_passes + " empty " + want + " vs " + cr.emptyBitSet;
                for (int p = 0; p < Math.min(j.passes, cap_passes) && ok; p++) {
                    java.nio.ByteBuffer bb = j.tess[p].data.getBuffer();
                    int n = bb.position();
                    if (n != cap_len[p] || j.tess[p].data.vertexCount != cap_vtx[p]) { ok = false; why = "pass " + p + " len " + n + " vs " + cap_len[p]; break; }
                    for (int i = 0; i < n; i++) if (bb.get(i) != cap[p][i]) { ok = false; why = "pass " + p + " byte " + i + " " + vdiff(bb, cap[p], i, j); break; }
                    check_bytes += n;
                }
                if (!CaveCull.OFF && j.has_graph && j.graph != g) check_graph_diff++;
                if (ok) same++;
                else {
                    diff++;
                    if (check_logged++ < 20) System.out.println("[OpenHouse] mesh check DIFF at " + j.x0 + "," + j.y0 + "," + j.z0 + ": " + why);
                }
            }
        } else check_bail++;
        for (Job j : js) { j.shared_buf = true; free(j); }
        buf_give(check_buf);
        check_buf = null;
    }

    static String vdiff(java.nio.ByteBuffer mine, byte[] bta, int at, Job j) {
        int v = at / 28 * 28;
        java.nio.ByteBuffer b = java.nio.ByteBuffer.wrap(bta).order(mine.order());
        float x = b.getFloat(v), y = b.getFloat(v + 4), z = b.getFloat(v + 8);
        int bx = (int) Math.floor(x - j.tx), by = (int) Math.floor(y), bz = (int) Math.floor(z - j.tz);
        StringBuilder sb = new StringBuilder();
        sb.append("field ").append(at - v).append(" of vertex ").append(at / 28).append(" at ~").append(bx).append(',').append(by).append(',').append(bz);
        try {
            World w = j.cr.getWorld();
            Block<?> bk = w.getBlockType(new TilePos(bx, by, bz));
            sb.append(" block ").append(bk.getKey()).append(" data ").append(w.getBlockData(new TilePos(bx, by, bz)));
        } catch (Throwable t) { }
        sb.append(" bta[");
        for (int i = 0; i < 28; i++) sb.append(String.format("%02x", bta[v + i]));
        sb.append("] mine[");
        for (int i = 0; i < 28; i++) sb.append(String.format("%02x", mine.get(v + i)));
        return sb.append(']').toString();
    }

    static final class DirtyFastMain { static boolean main() { return openhouse.mod.DirtyFast.main(); } }
}
