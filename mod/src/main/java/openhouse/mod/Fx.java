package openhouse.mod;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.PlayerLocalMultiplayer;
import net.minecraft.core.net.packet.PacketCustomPayload;
import openhouse.mod.voice.VoiceWire;

public final class Fx {
    private Fx() { }

    static final long NEAR_MS = 1500;
    static final double NEAR = 1.5;
    static final int LEARN = 20;
    static final float COPIES = 0.7f;

    static final class In { int site, data; String name; double x, y, z, vx, vy, vz, dist; }
    private static final ConcurrentLinkedQueue<In> q = new ConcurrentLinkedQueue<>();

    static final int RING = 512;
    static final int[] own_h = new int[RING];
    static final double[] own_x = new double[RING], own_y = new double[RING], own_z = new double[RING];
    static final long[] own_t = new long[RING];
    static int own_at;

    static final int SENT_RING = 128;
    static final int[] got_h = new int[SENT_RING], got_site = new int[SENT_RING];
    static final double[] got_x = new double[SENT_RING], got_y = new double[SENT_RING], got_z = new double[SENT_RING];
    static final long[] got_t = new long[SENT_RING];
    static int got_at;
    static long last_got;

    static final Map<Integer, int[]> stats = new HashMap<>();
    static final Set<Integer> mute = new HashSet<>();
    static boolean spawning, on;

    public static void got(byte[] d) {
        try {
            ByteBuffer b = ByteBuffer.wrap(d, 1, d.length - 1);
            int n = b.getShort() & 0xFFFF;
            for (int i = 0; i < n && q.size() < 2048; i++) {
                In e = new In();
                e.site = b.getShort() & 0xFFFF;
                byte[] nm = new byte[b.get() & 0xFF];
                b.get(nm);
                e.name = new String(nm, StandardCharsets.UTF_8);
                e.x = b.getDouble(); e.y = b.getDouble(); e.z = b.getDouble();
                e.vx = b.getFloat(); e.vy = b.getFloat(); e.vz = b.getFloat();
                e.data = b.getInt(); e.dist = b.getFloat();
                q.add(e);
            }
        } catch (RuntimeException ignored) { }
    }

    public static void seen(String name, double x, double y, double z) {
        if (spawning) { reached = true; return; }
        if (!on || name == null) return;
        int h = name.hashCode();
        long now = System.currentTimeMillis();
        int i = own_at++ & (RING - 1);
        own_h[i] = h; own_x[i] = x; own_y[i] = y; own_z[i] = z; own_t[i] = now;
        if (now - last_got > NEAR_MS) return;
        for (int k = 0; k < SENT_RING; k++) {
            if (got_h[k] != h || now - got_t[k] > NEAR_MS || !near(got_x[k], got_y[k], got_z[k], x, y, z)) continue;
            got_t[k] = 0;
            copy(got_site[k]);
            return;
        }
    }

    static boolean near(double ax, double ay, double az, double bx, double by, double bz) {
        double dx = ax - bx, dy = ay - by, dz = az - bz;
        return dx * dx + dy * dy + dz * dz <= NEAR * NEAR;
    }

    static boolean have_own(int h, double x, double y, double z, long now) {
        for (int k = 0; k < RING; k++) {
            if (own_h[k] != h || now - own_t[k] > NEAR_MS || !near(own_x[k], own_y[k], own_z[k], x, y, z)) continue;
            own_t[k] = 0;
            return true;
        }
        return false;
    }

    static int[] stat(int site) { return stats.computeIfAbsent(site, k -> new int[2]); }

    static void copy(int site) {
        int[] s = stat(site);
        s[1]++;
        if (s[0] + s[1] >= LEARN && s[1] >= COPIES * (s[0] + s[1]) && mute.add(site)) tell_mute(site);
    }

    static final boolean TEST = System.getenv("OPENHOUSE_TEST_FX") != null;
    static int spawned_n, copies_n, said;

    static void tell_mute(int site) {
        if (TEST) OpenHouseMod.LOG.info("[fx] site {} muted: {} spawned, {} were copies of mine", site, stat(site)[0], stat(site)[1]);
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || !(mc.thePlayer instanceof PlayerLocalMultiplayer)) return;
        try { ((PlayerLocalMultiplayer) mc.thePlayer).sendQueue.addToSendQueue(new PacketCustomPayload(VoiceWire.CHANNEL, new byte[] { VoiceWire.FX_MUTE, (byte) (site >> 8), (byte) site })); } catch (Throwable ignored) { }
    }

    public static void tick(Minecraft mc) {
        boolean now_on = mc.thePlayer instanceof PlayerLocalMultiplayer && mc.currentWorld != null && openhouse.mod.voice.Voice.server_has_voice();
        if (now_on != on) { on = now_on; stats.clear(); mute.clear(); q.clear(); }
        if (!on) return;
        long now = System.currentTimeMillis();
        In e;
        while ((e = q.poll()) != null) {
            if (mute.contains(e.site)) continue;
            int h = e.name.hashCode();
            if (have_own(h, e.x, e.y, e.z, now)) { copy(e.site); copies_n++; continue; }
            stat(e.site)[0]++;
            spawning = true;
            try { spawn(mc, e); spawned_n++; }
            catch (Throwable t) { mute.add(e.site); if (TEST) OpenHouseMod.LOG.info("[fx] can't spawn {}: {}", e.name, t.toString()); }
            finally { spawning = false; }
            if (TEST && said++ % 20 == 0) OpenHouseMod.LOG.info("[fx] got {} at {} {} {} (site {}): {} spawned, {} copies skipped so far", e.name, (int) e.x, (int) e.y, (int) e.z, e.site, spawned_n, copies_n);
            int i = got_at++ & (SENT_RING - 1);
            got_h[i] = h; got_site[i] = e.site; got_x[i] = e.x; got_y[i] = e.y; got_z[i] = e.z; got_t[i] = now;
            last_got = now;
        }
    }

    static void spawn(Minecraft mc, In e) throws Exception {
        Object w = mc.currentWorld;
        if (!old) {

            reached = false;
            try { mc.currentWorld.spawnParticle(e.name, e.x, e.y, e.z, e.vx, e.vy, e.vz, e.data, e.dist, false); if (reached) return; }
            catch (LinkageError x) { }
            old = true;
            if (TEST) OpenHouseMod.LOG.info("[fx] the plain spawn call didn't reach this game's renderer: going by the world's own method");
        }
        if (old_m == null) old_m = find_spawn(w.getClass(), true);

        if (old_m == null) old_m = find_spawn(w.getClass(), false);
        if (old_m == null) throw new NoSuchMethodException("spawnParticle");
        Class<?>[] p = old_m.getParameterTypes();
        Object[] a = new Object[p.length];
        a[0] = e.name; a[1] = e.x; a[2] = e.y; a[3] = e.z; a[4] = e.vx; a[5] = e.vy; a[6] = e.vz;
        for (int i = 7; i < p.length; i++) a[i] = p[i] == int.class ? (Object) e.data : p[i] == double.class ? (Object) e.dist : p[i] == boolean.class ? (Object) false : null;
        old_m.invoke(w, a);
    }
    static boolean old, reached;
    static java.lang.reflect.Method old_m;

    static java.lang.reflect.Method find_spawn(Class<?> c, boolean by_name) {
        java.lang.reflect.Method best = null;
        boolean tie = false;
        for (java.lang.reflect.Method m : c.getMethods()) {
            Class<?>[] p = m.getParameterTypes();
            if (m.getReturnType() != void.class || p.length < 7 || p.length > 10 || p[0] != String.class) continue;
            if (by_name && !m.getName().equals("spawnParticle")) continue;
            boolean ok = true;
            for (int i = 1; i < 7; i++) ok &= p[i] == double.class;
            for (int i = 7; i < p.length; i++) ok &= p[i] == int.class || p[i] == double.class || p[i] == boolean.class;
            if (!ok) continue;
            if (best == null || p.length > best.getParameterCount()) { best = m; tie = false; }
            else if (p.length == best.getParameterCount()) tie = true;
        }
        return tie && !by_name ? null : best;
    }
}
