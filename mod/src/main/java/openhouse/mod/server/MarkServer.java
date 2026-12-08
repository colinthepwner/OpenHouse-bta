package openhouse.mod.server;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.net.handler.PacketHandler;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.entity.player.PlayerServer;
import openhouse.mod.cmds.Homes;
import openhouse.mod.cmds.Spot;
import openhouse.mod.voice.VoiceWire;

public final class MarkServer {
    private MarkServer() { }

    static final int CAP = 200;
    private static long at;
    private static final Map<PacketHandler, byte[]> sent = new HashMap<>();
    private static final Map<PacketHandler, Long> sent_at = new HashMap<>();

    static void tick(MinecraftServer srv) {
        long now = System.currentTimeMillis();
        if (now - at < 1000) return;
        at = now;
        Map<PacketHandler, byte[]> was = new HashMap<>(sent);
        sent.clear();
        for (PlayerServer p : VoiceRelay.players(srv)) {
            PacketHandler h = p.playerNetServerHandler;
            if (p.world == null || p.username == null || !VoiceRelay.knows(h)) continue;
            byte[] d = build(p);
            byte[] last = was.get(h);
            Long t = sent_at.get(h);
            sent.put(h, d);
            if (last != null && Arrays.equals(last, d) && t != null && now - t < 10000) continue;

            if (last == null && d.length == 3) continue;
            VoiceRelay.send(p, d);
            sent_at.put(h, now);
        }
        sent_at.keySet().retainAll(sent.keySet());
    }

    static byte[] build(PlayerServer p) {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        o.write(VoiceWire.MARKS); o.write(0); o.write(0);
        int n = 0;
        for (Map.Entry<String, Spot> e : Homes.peek(p, "#marks").entrySet()) {
            if (n >= CAP) break;
            if (e.getValue().dim != p.dimension) continue;
            one(o, 1 | (e.getValue().pub ? 2 : 0), e.getValue(), e.getKey(), "");
            n++;
        }
        List<Object[]> pub = Homes.public_marks(p);
        for (Object[] x : pub) {
            if (n >= CAP) break;
            Spot s = (Spot) x[2];
            if (s.dim != p.dimension) continue;
            one(o, 2, s, (String) x[1], (String) x[0]);
            n++;
        }
        byte[] d = o.toByteArray();
        d[1] = (byte) (n >>> 8); d[2] = (byte) n;
        return d;
    }

    static void one(ByteArrayOutputStream o, int flags, Spot s, String name, String owner) {
        o.write(flags);
        o.write(Spot.icon_id(s.icon));
        int[] v = { (int) Math.floor(s.x), (int) Math.floor(s.y), (int) Math.floor(s.z) };
        for (int i : v) { o.write(i >>> 24); o.write(i >>> 16); o.write(i >>> 8); o.write(i); }
        str(o, name);
        str(o, owner);
    }

    static void str(ByteArrayOutputStream o, String s) {
        byte[] b = s.getBytes(StandardCharsets.UTF_8);
        int n = Math.min(255, b.length);
        o.write(n);
        o.write(b, 0, n);
    }
}
