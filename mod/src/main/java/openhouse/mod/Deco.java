package openhouse.mod;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.concurrent.Semaphore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScreenDownloadTerrain;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.BlockLogic;
import net.minecraft.core.block.BlockLogicFallingBlock;
import net.minecraft.core.block.BlockLogicLeavesBase;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.world.World;
import net.minecraft.core.item.Item;
import net.minecraft.core.world.chunk.Chunk;
import net.minecraft.core.world.generate.feature.WorldFeature;

public final class Deco {
    private Deco() { }

    public interface Host {
        boolean openhouse$deco_ok(Chunk c);
        void openhouse$deco_go(Chunk c);
    }

    static final long MIN_NS = 3_000_000L;
    static final long SLICE_NS = 10_000_000L;
    static final long LIGHT_NS = 4_000_000L;
    static final long EARLY_NS = 3_000_000L;
    static final LinkedHashMap<Chunk, Host> queue = new LinkedHashMap<>();
    static Thread t;
    static final Semaphore go = new Semaphore(0), back = new Semaphore(0);
    static volatile Chunk cur;
    static Host cur_h;
    static World cur_w;
    public static volatile boolean live;
    static volatile boolean done;
    static volatile Throwable err;
    static volatile long slice_end;
    static volatile boolean whole;
    static long slice_t0, look_at;
    static volatile boolean soft;
    static int cnt, no;
    public static boolean off;
    static volatile boolean rescued;
    static boolean mx_dead;
    public static final List<Entity> buf = new ArrayList<>();
    public static final List<Object> boxes = new ArrayList<>();
    public static long slices, stops, made, dirty, rescues;
    static volatile boolean waiting;
    static volatile long parked;
    public static long waited;
    public static long taken, onspot;
    public static long making, gap, seen;
    static final boolean TELL = Boolean.getBoolean("openhouse.deco.tell");
    public static final java.util.Map<String, Integer> why = new java.util.concurrent.ConcurrentHashMap<>();
    public static final long[] late = new long[4];
    public static int most;

    public static boolean mine() { return Thread.currentThread() == t; }
    public static boolean doing(Chunk c) { return c == cur; }

    public static boolean has(Chunk c) { if (c == cur) return true; synchronized (queue) { return queue.containsKey(c); } }
    public static void queue(Host h, Chunk c) { synchronized (queue) { queue.put(c, h); if (queue.size() > most) most = queue.size(); } }
    public static boolean beside() { return rescued && mine(); }
    public static boolean loose() { return rescued; }

    public static boolean near(int x, int z) {
        Chunk c = cur;
        return c != null && Math.abs(c.pos.x - x) <= 2 && Math.abs(c.pos.z - z) <= 2;
    }

    public static void hold(int d) { if (mine()) no += d; }

    static void run(World w, long due) {
        if (cur == null) synchronized (queue) { if (queue.isEmpty()) return; }
        flat = flat_out();
        long end = flat ? System.nanoTime() + 150_000_000L : due - EARLY_NS;
        boolean first = true;
        while (cur != null || more()) {
            long now = System.nanoTime();
            if (!first && stop(now, end)) break;
            if (!slice(w, first ? Math.max(now + MIN_NS, Math.min(end, now + SLICE_NS)) : Math.min(end, now + SLICE_NS), off || mx_dead)) break;
            first = false;
            if (waiting) { waiting = false; break; }
            long n2 = System.nanoTime();
            if (n2 > due && !flat) { late[1]++; if (n2 - due > late[3]) late[3] = n2 - due; }
            if (stop(n2, end - LIGHT_NS)) break;
            w.updatingLighting();
            if (System.nanoTime() > due && !flat) late[2]++;
        }
    }
    static boolean more() { synchronized (queue) { return !queue.isEmpty(); } }

    static volatile boolean flat;
    static boolean stop(long now, long end) { return now >= end || WorldThread.hurry || WorldThread.want && !flat; }

    static boolean flat_out() {
        try {
            Minecraft mc = Minecraft.getMinecraft();
            return mc.thePlayer == null || mc.currentScreen instanceof PreLoad.Hold || mc.currentScreen instanceof ScreenDownloadTerrain;
        } catch (Throwable e) { return true; }
    }

    static boolean slice(World w, long end, boolean all) {
        if (rescued) return false;
        if (t == null) start();
        if (cur == null) {
            Chunk c = null; Host h = null;
            for (;;) {
                java.util.Map.Entry<Chunk, Host> e;
                synchronized (queue) {
                    Iterator<java.util.Map.Entry<Chunk, Host>> it = queue.entrySet().iterator();
                    if (!it.hasNext()) break;
                    e = it.next();
                    it.remove();
                }
                if (e.getValue().openhouse$deco_ok(e.getKey())) { c = e.getKey(); h = e.getValue(); break; }
            }
            if (c == null) return false;
            cur_h = h; cur_w = w; done = false; no = 0;
            cur = c;
            made++;
        }
        synchronized (Deco.class) {
            if (rescued || cur == null) return false;
            slices++;
            slice_end = end; whole = all;
            WorldThread.side = t;
            live = true;
            go.release();
        }
        back.acquireUninterruptibly();
        boolean d;
        synchronized (Deco.class) {
            live = false;
            WorldThread.side = null;
            d = done;
            if (d) { cur = null; cur_h = null; cur_w = null; }
        }
        if (d) {
            Throwable e = err; err = null;
            if (e instanceof RuntimeException r) throw r;
            if (e instanceof Error r) throw r;
            if (e != null) throw new RuntimeException(e);
        }
        return true;
    }

    static void start() {
        t = new Thread(Deco::loop, "OpenHouse world deco");
        t.setDaemon(true);
        t.start();

        Thread w = new Thread(() -> {
            for (;;) {
                try { Thread.sleep(40); } catch (InterruptedException e) { return; }
                long n = System.nanoTime();
                if (cur != null && !live && n - parked > 120_000_000L) try { rescue(n - parked > 1_500_000_000L && WorldThread.ticking && n - WorldThread.job_at > 1_500_000_000L); } catch (Throwable ignored) { }
            }
        }, "OpenHouse world deco watch");
        w.setDaemon(true);
        w.start();

        try { Mx.behind(t, 0); } catch (Throwable e) { mx_dead = true; OpenHouseMod.LOG.info("single player: this java can't say who holds a lock, decorations run whole"); }
        if (TELL) tell();
    }

    static void tell() {
        Thread w = new Thread(() -> {
            for (long said = 0;;) {
                try { Thread.sleep(4); } catch (InterruptedException e) { return; }
                long e = slice_end, now = System.nanoTime();
                if (!live || flat || whole || e == said || now - e < 12_000_000L) continue;
                said = e;
                StringBuilder b = new StringBuilder();
                for (Thread th : new Thread[] { t, WorldThread.game }) {
                    if (th == null) continue;
                    StackTraceElement[] st = th.getStackTrace();
                    b.append(th == t ? "deco " : " || game ").append(th.getState());
                    for (int i = 0; i < Math.min(7, st.length); i++) b.append(' ').append(st[i].getClassName().replaceAll(".*\\.", "")).append('.').append(st[i].getMethodName());
                }
                OpenHouseMod.LOG.info("deco late {} ms: {}", (now - e) / 1_000_000L, b);
            }
        }, "OpenHouse world deco tell");
        w.setDaemon(true);
        w.start();
    }

    static void loop() {
        for (;;) {
            go.acquireUninterruptibly();
            slice_t0 = seen = System.nanoTime(); cnt = 0;
            try { cur_h.openhouse$deco_go(cur); } catch (Throwable e) { err = e; }
            done = true;
            if (rescued) {
                if (err != null) OpenHouseMod.LOG.warn("single player: the decoration that went on beside the tick threw", err);
                synchronized (Deco.class) { err = null; cur = null; cur_h = null; cur_w = null; WorldThread.side = null; rescued = false; soft = false; }
                continue;
            }
            back.release();
        }
    }

    public static void check() {
        if (--cnt > 0) return;
        cnt = soft ? 1 : 16;
        if (!mine()) return;
        if (soft) { if (no == 0 && !WorldThread.light.isHeldByCurrentThread() && !WorldThread.ents.isHeldByCurrentThread() && clean()) step_back(); return; }
        if (whole) return;
        long now = System.nanoTime();
        if (now - seen > gap) gap = now - seen;
        seen = now;
        if (now - slice_t0 < MIN_NS || !stop(now, slice_end)) return;
        if (no > 0) { making++; return; }
        if (WorldThread.light.isHeldByCurrentThread() || WorldThread.ents.isHeldByCurrentThread()) return;
        if (now < look_at) return;
        if (!clean()) { dirty++; look_at = now + 50_000L; return; }
        stops++;
        park();
    }

    public static boolean can_wait() { return live && !whole && !flat && no == 0 && mine(); }
    public static boolean wait_here() {
        if (!live || whole || no > 0 || !mine() || WorldThread.light.isHeldByCurrentThread() || WorldThread.ents.isHeldByCurrentThread() || !clean()) return false;
        waiting = true;
        park();
        return true;
    }

    static void park() {
        World w = cur_w;
        boolean imm = w.scheduledUpdatesAreImmediate, fall = BlockLogicFallingBlock.fallInstantly, decay = BlockLogicLeavesBase.enableDecay;
        w.scheduledUpdatesAreImmediate = false; BlockLogicFallingBlock.fallInstantly = false; BlockLogicLeavesBase.enableDecay = true;
        parked = System.nanoTime();
        if (soft) synchronized (Deco.class) { rescued = false; soft = false; WorldThread.side = null; }
        else back.release();
        go.acquireUninterruptibly();
        w.scheduledUpdatesAreImmediate = imm; BlockLogicFallingBlock.fallInstantly = fall; BlockLogicLeavesBase.enableDecay = decay;
        slice_t0 = seen = System.nanoTime(); look_at = 0;
    }
    static void step_back() { stops++; park(); }

    static final java.util.Set<String> bad = java.util.concurrent.ConcurrentHashMap.newKeySet();
    static final String[] FINE = { "net.minecraft.core.world.generate.", "net.minecraft.core.world.chunk.", "net.minecraft.core.world.pos.",
        "net.minecraft.core.world.biome.", "net.minecraft.core.world.noise.", "net.minecraft.core.world.type.", "net.minecraft.core.util.", "net.minecraft.client.world." };
    static final ClassValue<Boolean> FRAME_OK = new ClassValue<>() {
        @Override protected Boolean computeValue(Class<?> c) {
            Class<?> h = c;
            try { h = c.getNestHost(); } catch (Throwable ignored) { }
            for (Class<?> k : new Class<?>[] { c, h })
                if (Block.class.isAssignableFrom(k) || BlockLogic.class.isAssignableFrom(k) || Entity.class.isAssignableFrom(k) || TileEntity.class.isAssignableFrom(k)
                    || Item.class.isAssignableFrom(k)) return false;
            String n = c.getName();
            if (!n.startsWith("net.minecraft.")) return true;
            if (World.class.isAssignableFrom(c) || WorldFeature.class.isAssignableFrom(c)) return true;
            for (String f : FINE) if (n.startsWith(f)) return true;
            return n.equals("net.minecraft.core.world.WorldSource") || n.equals("net.minecraft.core.world.MutableWorldSource");
        }
    };
    static final StackWalker WALK = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE);
    static boolean clean() {
        return WALK.walk(fs -> {
            for (Iterator<StackWalker.StackFrame> it = fs.iterator(); it.hasNext();) {
                StackWalker.StackFrame f = it.next();
                Class<?> c = f.getDeclaringClass();
                if (c == Deco.class) { if (f.getMethodName().equals("loop")) return true; continue; }
                if (!FRAME_OK.get(c)) { if (TELL) why.merge(c.getName().replaceAll(".*\\.", ""), 1, Integer::sum); return false; }
                if (!bad.isEmpty() && bad.contains(c.getName() + "." + f.getMethodName())) return false;
            }
            return true;
        });
    }
    static final class Mx {
        static final ThreadMXBean B = ManagementFactory.getThreadMXBean();

        static ThreadInfo behind(Thread th, long me) {
            if (th == null || th == Thread.currentThread()) return null;
            ThreadInfo i = B.getThreadInfo(th.getId());
            return i != null && i.getLockOwnerId() == me ? i : null;
        }

        static java.util.List<String> held_in(Thread th, java.lang.management.LockInfo want) {
            java.util.List<String> l = new ArrayList<>();
            if (want == null) return l;
            ThreadInfo[] i = B.getThreadInfo(new long[] { th.getId() }, true, false);
            if (i.length == 1 && i[0] != null) for (java.lang.management.MonitorInfo m : i[0].getLockedMonitors()) {
                StackTraceElement f = m.getLockedStackFrame();
                if (f != null && m.getIdentityHashCode() == want.getIdentityHashCode() && m.getClassName().equals(want.getClassName())) l.add(f.getClassName() + "." + f.getMethodName());
            }
            return l;
        }
    }

    static void rescue(boolean stall) {
        if (cur == null || live || rescued || mx_dead || t == null) return;
        ThreadInfo who = null;
        try {
            long me = t.getId();
            who = Mx.behind(WorldThread.thread, me);
            if (who == null) who = Mx.behind(WorldThread.game, me);
        } catch (Throwable e) { mx_dead = true; return; }
        if (who == null && !stall) return;
        java.util.List<String> in = new ArrayList<>();
        synchronized (Deco.class) {
            if (cur == null || live || rescued || done) return;
            try { if (who != null) in = Mx.held_in(t, who.getLockInfo()); } catch (Throwable ignored) { }
            if (in.isEmpty()) { off = true; whole = true; }
            else { bad.addAll(in); whole = false; soft = true; }
            rescued = true;
            WorldThread.side = t;
            go.release();
        }
        rescues++;
        if (in.isEmpty()) OpenHouseMod.LOG.warn(who != null ? "single player: something's waiting on a lock a stopped decoration holds, decorations run whole in this world from here on"
            : "single player: the world tick isn't getting anywhere with a decoration stopped half way, decorations run whole in this world from here on");
        else OpenHouseMod.LOG.info("single player: a stopped decoration held a lock something else wanted (taken in {}), decorations don't stop inside that any more", in);
    }

    public static void finish(World w) {
        if (cur == null) return;
        WorldThread.hot++;
        flat = false;

        for (long t0 = System.nanoTime(); cur != null && System.nanoTime() - t0 < 2_000_000_000L;) {
            if (rescued || live) Thread.onSpinWait();
            else slice(w != null ? w : cur_w, Long.MAX_VALUE, true);
        }
    }
    static void drop(World w) {
        try { finish(w); } finally { synchronized (queue) { queue.clear(); } off = false; }
    }
}
