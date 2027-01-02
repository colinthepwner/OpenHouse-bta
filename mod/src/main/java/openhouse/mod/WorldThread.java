package openhouse.mod;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.ArrayDeque;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.locks.ReentrantLock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.camera.EntityCamera;
import net.minecraft.client.world.chunk.provider.ChunkProviderThreadedClient;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.world.World;

public final class WorldThread {
    private WorldThread() { }

    static final long LIGHT_NS = 35_000_000L;
    static final ConcurrentLinkedQueue<Runnable> later = new ConcurrentLinkedQueue<>();
    public static final ReentrantLock light = new ReentrantLock();
    static volatile Thread thread;
    public static volatile Thread side;
    static volatile boolean want;
    public static long hot;
    static volatile Future<?> job;
    static volatile World on;
    static volatile boolean hurry;

    static volatile boolean ticking;
    public static int owed;
    static final int OWE_MAX = 20;
    static World gave_up;
    static ExecutorService exec;
    public static long jobs, waited_ns, queued;
    static World said;
    static long j0, w0;

    static final ConcurrentLinkedQueue<Runnable> soon = new ConcurrentLinkedQueue<>();
    public static final ReentrantLock ents = new ReentrantLock();
    static boolean armed;
    public static volatile boolean passing;
    static volatile boolean in_pass;
    static boolean inline;
    public static volatile int etick;
    public static volatile Object cur;
    static final ArrayDeque<Object> cur_up = new ArrayDeque<>();
    static Entity root, player, cam;

    static final class Own {
        static final Own tick = new Own(), deco = new Own();
        final List<Entity> buf = new ObjectArrayList<>();
        final List<Object> boxes = new ObjectArrayList<>();
    }
    static Own own() { return Deco.mine() ? Own.deco : Own.tick; }
    public static List<Entity> buf() { return own().buf; }
    public static List<Object> boxes() { return own().boxes; }
    public static long pass_ns;

    public static boolean here() { Thread c = Thread.currentThread(); return c == thread || c == side; }
    static Thread mover() { Thread s = side; return s != null ? s : thread; }
    public static boolean busy() { Future<?> f = job; return f != null && !f.isDone(); }

    public static boolean on(World w) { return w != null && w == on; }

    static boolean running() { return on != null; }

    public static boolean use(Minecraft mc, World w) {
        if (!OptGuard.started) OptGuard.start();
        if (w == null || w == gave_up || mc.isMultiplayerWorld() || !OpenHouseMod.opt_on()) return false;
        if (!openhouse.gate.Gate.copy().isEmpty()) return false;
        return w.getChunkProvider() instanceof ChunkProviderThreadedClient;
    }

    public static void later(Runnable r) { queued++; later.add(r); }

    static long tick_at;
    public static boolean owe(World w) {
        beat = tick_at = System.nanoTime();
        if (w == null || w != on) { owed = 0; return false; }
        if (!ticking && owed == 0) return false;

        if (ticking && !stuck && System.nanoTime() - job_at > STUCK_NS) stuck();
        want = true;
        if (owed == 0) held_at = System.nanoTime();
        if (owed < OWE_MAX) { owed++; deferred++; }
        return true;
    }

    static final long STUCK_NS = 10_000_000_000L;
    static volatile long job_at;
    static boolean stuck;
    static void stuck() {
        stuck = true;
        Thread t = mover();
        Throwable where = new Throwable("the world thread is here");
        if (t != null) where.setStackTrace(t.getStackTrace());
        OpenHouseMod.LOG.warn("single player: the world tick has been going 10 s", where);
        OptGuard.stalled(where);
    }
    static void unstuck() { if (stuck) { stuck = false; OptGuard.unstalled(); } }

    static final long FROZE_NS = 8_000_000_000L;
    static volatile long beat;
    static volatile Thread game;
    static Thread dog;
    static void watch() {
        if (dog != null) return;
        dog = new Thread(() -> {
            long froze = 0, said = 0;
            int cnt = 0;
            while (true) {
                try { Thread.sleep(1000); } catch (InterruptedException e) { return; }
                long b = beat;
                boolean out = on != null && System.nanoTime() - b > FROZE_NS, dead = out && froze == 0 && dead_stop();
                cnt = dead ? cnt + 1 : 0;
                if (cnt == 3) { froze = b; try { froze(); } catch (Throwable ignored) { } }
                else if (froze != 0 && (on == null || beat != froze)) { froze = 0; if (!stuck) OptGuard.unstalled(); }
                else if (out && !dead && froze == 0 && said != b) { said = b; OpenHouseMod.LOG.info("single player: no frame in 8 s, the game thread is busy outside of java"); }
            }
        }, "OpenHouse world watch");
        dog.setDaemon(true);
        dog.start();
    }
    static boolean dead_stop() {
        Thread g = game;
        if (busy() || g == null || g.getState() != Thread.State.RUNNABLE) return true;
        StackTraceElement[] st = g.getStackTrace();
        return st.length == 0 || !st[0].isNativeMethod();
    }
    static void froze() {
        Thread g = game, t = mover();
        Throwable where = new Throwable("the game thread is here");
        if (g != null) where.setStackTrace(g.getStackTrace());
        if (t != null) { Throwable w = new Throwable("the world thread is here"); w.setStackTrace(t.getStackTrace()); where.initCause(w); }
        OpenHouseMod.LOG.warn("single player: the game thread hasn't moved in 8 s with the world on its own thread", where);
        OptGuard.stalled(where);
    }

    public static boolean pay(World w) {
        if (w == null || w != on) { owed = 0; return false; }
        if (owed == 0 || ticking) return false;
        if (held_at != 0) {
            long h = System.nanoTime() - held_at;
            held_at = 0;
            if (h > held_max) held_max = h;
            held_hist[h < 5_000_000L ? 0 : h < 10_000_000L ? 1 : h < 25_000_000L ? 2 : h < 50_000_000L ? 3 : 4]++;
        }
        owed--;
        tick_at = System.nanoTime();
        return true;
    }
    public static long deferred;

    static long held_at;
    public static long held_max;
    public static final int[] held_hist = new int[5];
    static long d0;
    public static void soon(Runnable r) { soon.add(r); }
    public static void drain_soon() {
        Runnable r;
        while ((r = soon.poll()) != null) r.run();
        if (!ticking) while ((r = hooks.poll()) != null) r.run();
    }

    static final ConcurrentLinkedQueue<Runnable> hooks = new ConcurrentLinkedQueue<>();
    static final java.util.Map<String, java.lang.invoke.MethodHandle> hook_h = new java.util.concurrent.ConcurrentHashMap<>();
    public static long hooked;
    public static void hook(Object self, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci, Class<?> in, String name) throws Throwable {
        String k = in.getName() + "." + name;
        java.lang.invoke.MethodHandle h = hook_h.get(k);
        if (h == null) {
            java.lang.reflect.Method m = in.getDeclaredMethod(name, org.spongepowered.asm.mixin.injection.callback.CallbackInfo.class);
            m.setAccessible(true);
            h = java.lang.invoke.MethodHandles.lookup().unreflect(m).asType(java.lang.invoke.MethodType.methodType(void.class, Object.class, org.spongepowered.asm.mixin.injection.callback.CallbackInfo.class));
            hook_h.put(k, h);
        }
        if (!here()) { h.invokeExact(self, ci); return; }
        java.lang.invoke.MethodHandle go = h;
        if (hooked++ == 0) OpenHouseMod.LOG.info("single player: another mod's every-tick hook stays on the game thread ({})", name);
        hooks.add(() -> {
            try { go.invokeExact(self, ci); }
            catch (RuntimeException | Error e) { throw e; }
            catch (Throwable t) { throw new RuntimeException(t); }
        });
    }

    public static boolean apart(World w) { return w == on && !here() && busy(); }

    public static boolean locks(World w) { return w == on && busy(); }

    public static boolean pass_now() { return in_pass && here(); }
    public static boolean skip(Entity e) { return (in_pass && here() || inline) && e != null && (e == root || e == player || e == cam); }

    public static void unarm(World w) {
        if (!armed) return;
        armed = false;
        inline = true;
        try { w.updateEntities(); } finally { inline = false; }
    }

    public static void arm(Minecraft mc, World w) {
        etick++;
        split(w);
        player = mc.thePlayer;
        cam = mc.activeCamera instanceof EntityCamera ec && ec.mob != player ? ec.mob : null;
        root = tick_root(w, player);
        Entity r2 = tick_root(w, cam);
        if (root == null) root = r2;
        else if (r2 != null && r2 != root) cam = r2;
        armed = true;
    }

    static Entity tick_root(World w, Entity e) {
        if (e == null || e.world != w) return null;
        Entity r = e;
        while (r.vehicle instanceof Entity v && !v.isRemoved() && v.getPassenger() == r) r = v;
        if (!w.entities.contains(r)) return null;
        if (r.vehicle != null) {
            if (!r.vehicle.isRemoved() && r.vehicle.getPassenger() == r) return r;
            r.vehicle.setPassenger(null);
            r.vehicle = null;
        }
        if (!r.removed) w.updateEntity(r);
        return r;
    }

    static void split(World w) {
        if (!(w.entities instanceof SplitList)) {
            openhouse.mod.mixin.WorldThreadListAccess a = (openhouse.mod.mixin.WorldThreadListAccess) w;
            a.openhouse$wt_entities(new SplitList<>(w, w.entities));
            a.openhouse$wt_weather(new SplitList<>(w, w.weatherEffects));
            a.openhouse$wt_tiles(new SplitList<>(w, w.tileEntityList));
        }
    }

    static void publish(World w) {
        if (w.entities instanceof SplitList<?> s) s.publish();
        if (w.weatherEffects instanceof SplitList<?> s) s.publish();
        if (w.tileEntityList instanceof SplitList<?> s) s.publish();
    }

    static void pass(World w) {
        long t0 = System.nanoTime();
        in_pass = true;
        try { w.updateEntities(); }
        finally {
            in_pass = false; cur = null; cur_up.clear();
            publish(w);
            passing = false;
            pass_ns += System.nanoTime() - t0;
        }
    }

    public static void enter(Object o) { if (here()) { cur_up.push(cur == null ? cur_up : cur); cur = o; } }
    public static void leave(Object o) {
        ((Stamped) o).openhouse$stamp(etick);
        if (here()) { Object p = cur_up.poll(); cur = p == cur_up ? null : p; }
    }

    public static float pt(Object o, float pt) {
        if (!passing || !(o instanceof Stamped s)) return pt;
        if (cur == o) { long t = System.nanoTime(); while (cur == o && System.nanoTime() - t < 2_000_000L) Thread.onSpinWait(); }
        return passing && s.openhouse$stamp() != etick ? 1f : pt;
    }

    public static void submit(World w, Runnable tick) {
        if (exec == null) exec = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "OpenHouse world"); t.setDaemon(true); thread = t; return t; });
        if (on != w && w != said) { said = w; j0 = jobs; w0 = waited_ns; d0 = deferred; OpenHouseMod.LOG.info("single player: the world ticks on its own thread"); }
        OptGuard.running(on != w);
        unstuck();
        beat = System.nanoTime();
        game = Thread.currentThread();
        watch();
        on = w;
        jobs++;
        boolean p = armed;
        armed = false;
        publish(w);
        passing = p;
        ticking = true;
        want = false;
        hot++;
        job_at = System.nanoTime();

        net.minecraft.core.Timer tm = Minecraft.getMinecraft().timer;

        long due = owed > 0 ? job_at : tick_at + (long) ((1F - tm.ticks) * 1e9 / Math.max(1F, tm.ticksPerSecond));
        job = exec.submit(() -> {
            long t0 = System.nanoTime();
            try {
                if (p) pass(w); tick.run();
                if (System.nanoTime() > due) Deco.late[0]++;
                Deco.run(w, due);
            } finally { ticking = false; }

            while (!hurry && System.nanoTime() - t0 < LIGHT_NS && w.updatingLighting()) if (light.hasQueuedThreads()) Thread.yield();
        });
    }

    public static void await() {
        if (here()) return;
        Future<?> f = job;
        if (f != null) {
            long t0 = System.nanoTime();
            hurry = true;
            try {

                try { f.get(10, java.util.concurrent.TimeUnit.SECONDS); }
                catch (java.util.concurrent.TimeoutException te) {
                    if (!stuck) stuck();
                    f.get();
                    unstuck();
                }
            }
            catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            catch (ExecutionException e) { gave_up(e.getCause()); }
            finally { hurry = false; if (job == f) job = null; waited_ns += System.nanoTime() - t0; passing = false; ticking = false; }
        }
        drain_soon();
        Runnable r;
        while ((r = later.poll()) != null) r.run();
    }

    static void gave_up(Throwable t) {
        World was = on;
        gave_up = on;
        on = null;
        passing = false;
        try { Deco.drop(was); } catch (Throwable e) { OpenHouseMod.LOG.warn("single player: a decoration left half done threw", e); }
        OpenHouseMod.LOG.warn("single player: the world tick hit something on its own thread, so this world ticks on the game thread from here on", t);
        OptGuard.threw(t);
    }

    static String state(World w, List<String> st) {
        if (w != on) return "the world ticks on the game thread";
        Thread t = mover();
        if (ticking && st != null && t != null) for (StackTraceElement e : t.getStackTrace()) st.add("\tat " + e);
        return (ticking ? "the world tick has been going " + (System.nanoTime() - job_at) / 1_000_000L + " ms on its own thread" : "the world thread is idle") + ", " + owed + " ticks owed";
    }

    public static void left() {
        await();
        try { Deco.drop(on); } catch (Throwable e) { OpenHouseMod.LOG.warn("single player: a decoration left half done threw", e); }
        if (on != null && jobs > j0) OpenHouseMod.LOG.info(String.format("single player: %d world ticks on its own thread, the game waited %.2f ms a tick on average, %d ticks drawn past", jobs - j0, (waited_ns - w0) / 1e6 / (jobs - j0), deferred - d0));
        if (on != null) OptGuard.left();
        on = null;
        owed = 0;
        armed = false;
        root = player = cam = null;
    }
}
