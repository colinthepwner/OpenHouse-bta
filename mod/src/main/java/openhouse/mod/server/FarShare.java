package openhouse.mod.server;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.locks.LockSupport;
import java.util.zip.Deflater;
import net.minecraft.core.net.handler.PacketHandler;
import net.minecraft.core.net.packet.PacketCustomPayload;
import net.minecraft.core.world.World;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.entity.player.PlayerServer;
import openhouse.mod.far.FarPack;
import openhouse.mod.far.FarRegion;
import openhouse.mod.voice.VoiceWire;

public final class FarShare {
    private FarShare() { }

    static final int MAX_ASK = 32, REACH = 64, RATE = 96 * 1024, MSG_RAW = 40 * 1024;

    static final class Job { PlayerServer p; File dir; long[] keys; }

    private static final ConcurrentLinkedQueue<Object[]> in = new ConcurrentLinkedQueue<>();
    private static final ConcurrentLinkedQueue<Job> jobs = new ConcurrentLinkedQueue<>();
    private static final Map<World, File> dirs = new WeakHashMap<>();
    private static volatile Thread worker;

    public static void got(PacketHandler from, byte[] d) {
        if (d.length < 3 || in.size() > 64) return;
        ByteBuffer b = ByteBuffer.wrap(d, 1, d.length - 1);
        int n = b.getShort() & 0xFFFF;
        if (n == 0 || n > MAX_ASK || d.length < 3 + n * 8) return;
        long[] k = new long[n];
        for (int i = 0; i < n; i++) k[i] = (long) b.getInt() << 32 | (b.getInt() & 0xFFFFFFFFL);
        in.add(new Object[] { from, k });
    }

    public static void tick(MinecraftServer s) {
        if (in.isEmpty()) return;
        Object[] e;
        while ((e = in.poll()) != null) {
            PlayerServer p = null;
            for (PlayerServer x : VoiceRelay.players(s)) if (x.playerNetServerHandler == e[0]) { p = x; break; }
            if (p == null || p.world == null) continue;
            File dir = dirs.computeIfAbsent(p.world, FarRegion::dir);
            if (dir == null) continue;
            int pcx = (int) Math.floor(p.x) >> 4, pcz = (int) Math.floor(p.z) >> 4;
            long[] k = (long[]) e[1];
            int n = 0;
            for (long v : k) if (Math.max(Math.abs((int) (v >> 32) - pcx), Math.abs((int) v - pcz)) <= REACH) k[n++] = v;
            if (n == 0) continue;
            Job j = new Job(); j.p = p; j.dir = dir; j.keys = java.util.Arrays.copyOf(k, n);
            jobs.add(j);
        }
        Thread t = worker;
        if (t == null || !t.isAlive()) {
            t = new Thread(FarShare::run, "openhouse far share");
            t.setDaemon(true); t.setPriority(Thread.MIN_PRIORITY + 1);
            worker = t; t.start();
        } else LockSupport.unpark(t);
    }

    private static final Map<PlayerServer, long[]> bucket = new WeakHashMap<>();
    private static final Map<File, FarRegion> regs = new HashMap<>();

    static void run() {
        long idle_since = System.nanoTime();
        try {
            while (true) {
                Job j = jobs.poll();
                if (j == null) {

                    if (!regs.isEmpty() && System.nanoTime() - idle_since > 5_000_000_000L) { for (FarRegion r : regs.values()) r.close(); regs.clear(); }
                    LockSupport.parkNanos(200_000_000L);
                    continue;
                }
                serve(j);
                idle_since = System.nanoTime();
            }
        } catch (Throwable t) {
            ServerRoom.LOG.info("far share stopped: {}", t.toString());
            for (FarRegion r : regs.values()) r.close();
            regs.clear();
        }
    }

    static void serve(Job j) throws Exception {
        FarRegion reg = regs.computeIfAbsent(j.dir, FarRegion::new);

        reg.close();
        ByteArrayOutputStream raw = new ByteArrayOutputStream(MSG_RAW + 8192);
        DataOutputStream o = new DataOutputStream(raw);
        int n = 0;
        for (int i = 0; i < j.keys.length; i++) {
            int cx = (int) (j.keys[i] >> 32), cz = (int) j.keys[i];
            com.mojang.nbt.tags.CompoundTag lv = null;
            try { lv = reg.level(cx, cz); } catch (Throwable t) { reg.close(); try { lv = reg.level(cx, cz); } catch (Throwable t2) { reg.close(); } }
            FarPack.pack(lv, cx, cz, o);
            n++;
            if (raw.size() >= MSG_RAW || i == j.keys.length - 1) { send(j.p, raw.toByteArray(), n); raw.reset(); n = 0; }
        }
    }

    static void send(PlayerServer p, byte[] body, int n) {
        Deflater df = new Deflater(6);
        byte[] src = new byte[body.length + 2];
        src[0] = (byte) (n >> 8); src[1] = (byte) n;
        System.arraycopy(body, 0, src, 2, body.length);
        df.setInput(src); df.finish();
        byte[] buf = new byte[src.length + 64];
        int len = df.deflate(buf);
        df.end();
        if (!df.finished() && len >= buf.length) return;
        byte[] out = new byte[len + 1];
        out[0] = VoiceWire.FAR_COLS;
        System.arraycopy(buf, 0, out, 1, len);
        if (out.length > 30000) return;

        long[] b;
        synchronized (bucket) { b = bucket.computeIfAbsent(p, k -> new long[] { RATE, System.nanoTime() }); }
        while (true) {
            long now = System.nanoTime();
            b[0] = Math.min(RATE, b[0] + (now - b[1]) * RATE / 1_000_000_000L); b[1] = now;
            if (b[0] >= out.length) { b[0] -= out.length; break; }
            LockSupport.parkNanos(20_000_000L);
        }
        if (p.playerNetServerHandler == null || p.playerNetServerHandler.netManager == null) return;
        p.playerNetServerHandler.netManager.addToSendQueue(new PacketCustomPayload(VoiceWire.CHANNEL, out));
    }
}
