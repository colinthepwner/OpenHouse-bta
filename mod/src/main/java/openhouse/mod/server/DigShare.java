package openhouse.mod.server;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.net.handler.PacketHandler;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.entity.player.PlayerServer;
import openhouse.mod.voice.VoiceWire;

public final class DigShare {
    private DigShare() { }

    static final double REACH = 6.5;
    static final int STALE = 8;
    static final int FORGET = 20;
    static final double SHOW = 64;

    static final class Entry {
        final World w; final int x, y, z;
        float p, ok;
        int idle, sent = -1;
        final Map<PlayerServer, int[]> miners = new HashMap<>();
        Entry(World w, int x, int y, int z) { this.w = w; this.x = x; this.y = y; this.z = z; }
    }

    private static final ConcurrentLinkedQueue<Object[]> q = new ConcurrentLinkedQueue<>();
    private static final Map<String, Entry> on = new HashMap<>();
    private static final Map<PlayerServer, Entry> mine = new HashMap<>();
    private static int tick;

    static final boolean DEBUG = System.getenv("OPENHOUSE_TEST_DIG") != null;
    static int said;
    public static void dbg(String m) { if (DEBUG && said++ < 60) ServerRoom.LOG.info("[dig] " + m); }

    public static void got(PacketHandler from, byte[] d) {
        if (d.length < 14 || q.size() > 512) return;
        ByteBuffer b = ByteBuffer.wrap(d, 1, 13);
        q.add(new Object[] { from, b.getInt(), b.getInt(), b.getInt(), d[13] & 0xFF });
    }

    static String key(World w, int x, int y, int z) { return System.identityHashCode(w) + ":" + x + ":" + y + ":" + z; }

    public static void tick(MinecraftServer s) {
        tick++;
        Object[] e;
        while ((e = q.poll()) != null) {
            PlayerServer p = null;
            for (PlayerServer x : VoiceRelay.players(s)) if (x.playerNetServerHandler == e[0]) { p = x; break; }
            if (p == null) { dbg("claim from nobody we know"); continue; }
            int x = (Integer) e[1], y = (Integer) e[2], z = (Integer) e[3], side = (Integer) e[4];
            Entry was = mine.remove(p);
            if (was != null) was.miners.remove(p);
            if (side == 255 || p.world == null) continue;
            String k = key(p.world, x, y, z);
            Entry en = on.get(k);
            if (en == null) on.put(k, en = new Entry(p.world, x, y, z));
            en.miners.put(p, new int[] { tick, side });
            dbg(p.username + " mining " + x + " " + y + " " + z + " side " + side + ", counts " + counts(p, en) + " (BTA has them on " + java.util.Arrays.toString(DigMining.at(p.playerController)) + ")");
            mine.put(p, en);
        }
        List<Entry> changed = new ArrayList<>();
        for (Iterator<Entry> it = on.values().iterator(); it.hasNext(); ) {
            Entry en = it.next();
            Block<?> b = en.w.getBlockType(new TilePos(en.x, en.y, en.z));
            boolean gone = b == null || b == Blocks.AIR;
            float add = 0, add_ok = 0;
            for (Iterator<Map.Entry<PlayerServer, int[]>> mi = en.miners.entrySet().iterator(); mi.hasNext() && !gone; ) {
                Map.Entry<PlayerServer, int[]> m = mi.next();
                PlayerServer p = m.getKey();
                if (tick - m.getValue()[0] > STALE || !counts(p, en)) { mi.remove(); mine.remove(p, en); continue; }
                float f = b.getStrength(en.w, new TilePos(en.x, en.y, en.z), Side.fromId(m.getValue()[1]), p);
                if (f <= 0 || f >= 1) continue;
                add += f;
                if (p.canHarvestBlock(b)) add_ok += f;
            }
            if (!gone && add > 0) { en.p = Math.min(1, en.p + add); en.ok = Math.min(en.p, en.ok + add_ok); en.idle = 0; }
            else en.idle++;

            if (gone || en.miners.isEmpty() || en.idle > FORGET) {
                en.p = 0;
                for (PlayerServer p : new ArrayList<>(en.miners.keySet())) mine.remove(p, en);
                it.remove();
            }
            int now = Math.round(en.p * 255);
            if (now != en.sent && (now == 0 || tick % 2 == 0)) { en.sent = now; changed.add(en); }
        }
        if (!changed.isEmpty()) { show(s, changed); for (Entry en : changed) dbg("shared " + en.x + " " + en.y + " " + en.z + " now " + en.p); }
    }

    static boolean counts(PlayerServer p, Entry en) {
        if (p.world != en.w || p.playerController == null || !p.getGamemode().hasBlockBreakingAnimation()) return false;
        int[] m = DigMining.at(p.playerController);
        if (m == null || m[0] != en.x || m[1] != en.y || m[2] != en.z) return false;
        double dx = p.x - (en.x + 0.5), dy = p.y - (en.y + 0.5), dz = p.z - (en.z + 0.5);
        return dx * dx + dy * dy + dz * dz <= REACH * REACH;
    }

    static void show(MinecraftServer s, List<Entry> l) {
        for (PlayerServer p : VoiceRelay.players(s)) {
            List<Entry> near = new ArrayList<>();
            for (Entry en : l) {
                double dx = p.x - en.x, dz = p.z - en.z;
                if (p.world == en.w && dx * dx + dz * dz <= SHOW * SHOW) near.add(en);
            }
            if (near.isEmpty()) continue;
            ByteBuffer b = ByteBuffer.allocate(3 + near.size() * 13);
            b.put(VoiceWire.DIG_SHOW).putShort((short) near.size());
            for (Entry en : near) b.putInt(en.x).putInt(en.y).putInt(en.z).put((byte) Math.round(en.p * 255));
            VoiceRelay.send(p, b.array());
        }
    }

    public static float progress(World w, int x, int y, int z) {
        Entry en = on.get(key(w, x, y, z));
        return en == null ? 0 : en.p;
    }

    public static boolean mostly_wrong_tool(World w, int x, int y, int z) {
        Entry en = on.get(key(w, x, y, z));
        return en != null && en.p > 0 && en.ok < en.p * 0.5f;
    }

    public static void broke(World w, int x, int y, int z) {
        Entry en = on.remove(key(w, x, y, z));
        if (en == null) return;
        for (PlayerServer p : new ArrayList<>(en.miners.keySet())) mine.remove(p, en);
        en.p = 0;
        MinecraftServer s = MinecraftServer.getInstance();
        if (s != null) { List<Entry> l = new ArrayList<>(); l.add(en); show(s, l); }
    }
}
