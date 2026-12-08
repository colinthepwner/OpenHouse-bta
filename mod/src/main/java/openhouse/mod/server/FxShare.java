package openhouse.mod.server;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.core.net.handler.PacketHandler;
import net.minecraft.core.world.World;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.entity.player.PlayerServer;
import openhouse.mod.voice.VoiceWire;

public final class FxShare {
    private FxShare() { }

    public static final boolean OFF = "off".equals(System.getProperty("openhouse.fx"));
    static final int PER_PLAYER = 64;
    static final int QUEUE_MAX = 4096;
    static final double MIN_DIST = 16, MAX_DIST = 64;

    static final class Fx {
        final World w; final String name; final double x, y, z; final float vx, vy, vz, dist; final int data, site;
        Fx(World w, String name, double x, double y, double z, double vx, double vy, double vz, int data, double dist, int site) {
            this.w = w; this.name = name; this.x = x; this.y = y; this.z = z; this.vx = (float) vx; this.vy = (float) vy; this.vz = (float) vz;
            this.data = data; this.dist = (float) Math.max(MIN_DIST, Math.min(MAX_DIST, dist)); this.site = site;
        }
    }

    private static final List<Fx> q = new ArrayList<>();
    private static final ConcurrentLinkedQueue<int[]> mutes_in = new ConcurrentLinkedQueue<>();
    private static final Map<String, Integer> site_ids = new HashMap<>();
    private static final List<String> site_names = new ArrayList<>();
    private static final Set<String> muted = new HashSet<>();
    private static boolean loaded;
    private static final StackWalker WALK = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE);

    public static void spawned(World w, String name, double x, double y, double z, double vx, double vy, double vz, int data, double dist) {
        if (OFF || w == null || name == null || name.isEmpty() || name.length() > 64) return;
        String site = site(w.getClass());
        synchronized (q) {
            if (!loaded) load();
            if (site == null || muted.contains(site) || q.size() >= QUEUE_MAX) return;
            Integer id = site_ids.get(site);
            if (id == null) {
                if (site_names.size() >= 0xFFFF) return;
                site_ids.put(site, id = site_names.size());
                site_names.add(site);
            }
            q.add(new Fx(w, name, x, y, z, vx, vy, vz, data, dist, id));
        }
    }

    public static void spawned_any(Object w, String name, double x, double y, double z, double vx, double vy, double vz) {
        spawned((World) w, name, x, y, z, vx, vy, vz, 0, 16);
    }

    static String site(Class<?> world) {
        return WALK.walk(s -> {
            StringBuilder b = new StringBuilder();
            boolean past = false;
            int got = 0;
            for (java.util.Iterator<StackWalker.StackFrame> it = s.iterator(); it.hasNext(); ) {
                StackWalker.StackFrame f = it.next();
                String c = f.getClassName();

                if (f.getDeclaringClass().isAssignableFrom(world)) { past = true; continue; }
                if (!past) continue;
                if (got > 0) b.append(" < ");
                b.append(c).append('.').append(f.getMethodName()).append('@').append(f.getByteCodeIndex());
                if (++got == 2) break;
            }
            return got == 0 ? null : b.toString();
        });
    }

    public static void got(PacketHandler from, byte[] d) {
        if (d.length >= 3 && mutes_in.size() < 256) mutes_in.add(new int[] { (d[1] & 0xFF) << 8 | d[2] & 0xFF });
    }

    static final boolean TEST = System.getenv("OPENHOUSE_TEST_FX") != null;
    static int ticks, sent_n;
    static final Set<String> said = new HashSet<>();

    public static void tick(MinecraftServer s) {
        ticks++;
        if (TEST && ticks % 20 == 0) for (PlayerServer p : VoiceRelay.players(s)) if (p.world != null) p.world.spawnParticle("heart", p.x, p.y + 2.2, p.z, 0, 0, 0, 0, false);
        if (TEST && ticks % 200 == 0) synchronized (q) {
            for (String n : site_names) if (said.add(n)) ServerRoom.LOG.info("[fx] site {}: {}", site_ids.get(n), n);
            ServerRoom.LOG.info("[fx] {} sites, {} muted, {} effects sent so far", site_names.size(), muted.size(), sent_n);
        }
        int[] m;
        while ((m = mutes_in.poll()) != null) {
            synchronized (q) {
                if (m[0] >= site_names.size() || !muted.add(site_names.get(m[0]))) continue;
                ServerRoom.LOG.info("effects from {} stay with each player's own game (they make those themselves)", site_names.get(m[0]));
                save();
            }
        }
        List<Fx> l;
        synchronized (q) {
            if (q.isEmpty()) return;
            l = new ArrayList<>(q);
            q.clear();
        }
        List<PlayerServer> ps = VoiceRelay.players(s);
        if (ps.isEmpty()) return;
        List<Fx> near = new ArrayList<>();
        for (PlayerServer p : ps) {
            if (p.world == null || !VoiceRelay.knows(p.playerNetServerHandler)) continue;
            near.clear();
            for (Fx f : l) {
                if (f.w != p.world) continue;
                double dx = p.x - f.x, dy = p.y - f.y, dz = p.z - f.z;
                if (dx * dx + dy * dy + dz * dz <= f.dist * f.dist) { near.add(f); if (near.size() >= PER_PLAYER) break; }
            }
            if (!near.isEmpty()) { VoiceRelay.send(p, pack(near)); sent_n += near.size(); }
        }
    }

    static byte[] pack(List<Fx> l) {
        int size = 3;
        byte[][] names = new byte[l.size()][];
        for (int i = 0; i < l.size(); i++) { names[i] = l.get(i).name.getBytes(StandardCharsets.UTF_8); size += 2 + 1 + names[i].length + 24 + 12 + 4 + 4; }
        ByteBuffer b = ByteBuffer.allocate(size);
        b.put(VoiceWire.FX).putShort((short) l.size());
        for (int i = 0; i < l.size(); i++) {
            Fx f = l.get(i);
            b.putShort((short) f.site).put((byte) names[i].length).put(names[i]);
            b.putDouble(f.x).putDouble(f.y).putDouble(f.z).putFloat(f.vx).putFloat(f.vy).putFloat(f.vz).putInt(f.data).putFloat(f.dist);
        }
        return b.array();
    }

    static File file() { return new File("openhouse", "fx-muted.txt"); }

    static void load() {
        loaded = true;
        try { if (file().isFile()) for (String l : Files.readAllLines(file().toPath(), StandardCharsets.UTF_8)) if (!l.isEmpty() && !l.startsWith("#")) muted.add(l.trim()); }
        catch (Throwable t) { ServerRoom.LOG.warn("can't read {}: {}", file(), t.toString()); }
    }

    static void save() {
        try {
            file().getParentFile().mkdirs();
            List<String> out = new ArrayList<>();
            out.add("# effect call sites every player's game already makes for itself: OpenHouse doesn't send these. delete to relearn");
            out.addAll(muted);
            Files.write(file().toPath(), out, StandardCharsets.UTF_8);
        } catch (Throwable t) { ServerRoom.LOG.warn("can't save {}: {}", file(), t.toString()); }
    }
}
