package openhouse.mod.server;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.CommandNode;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeSet;
import net.minecraft.core.net.command.CommandSource;
import net.minecraft.core.net.handler.PacketHandler;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.entity.player.PlayerServer;
import openhouse.mod.voice.VoiceWire;

public final class RootServer {
    private RootServer() { }

    private static long at, lv_at;
    private static byte[] last_built;
    private static final Map<PacketHandler, byte[]> sent = new HashMap<>();

    static void tick(MinecraftServer srv) {
        long now = System.currentTimeMillis();
        if (now - lv_at < 1000) return;
        lv_at = now;
        if (now - at >= 5000 || last_built == null) {
            at = now;
            byte[] d = build(srv);
            if (d == null) return;
            last_built = d;
        }

        Map<PacketHandler, byte[]> keep = new HashMap<>();
        for (PlayerServer p : VoiceRelay.players(srv)) {
            PacketHandler h = p.playerNetServerHandler;
            if (h == null || !VoiceRelay.knows(h)) continue;
            byte[] d = Arrays.copyOf(last_built, last_built.length + 1);
            d[d.length - 1] = (byte) level(srv, p);
            byte[] was = sent.get(h);
            if (was == null || !Arrays.equals(was, d)) VoiceRelay.send(p, d);
            keep.put(h, d);
        }
        sent.clear();
        sent.putAll(keep);
    }

    static int level(MinecraftServer srv, PlayerServer p) {
        if (ServerRoom.LAN && ServerRoom.isLanHostName(p.username)) return 2;
        if (is_op(srv, p)) return 2;
        return openhouse.mod.cmds.Perms.is_temp(p) ? 1 : 0;
    }

    static boolean is_op(MinecraftServer srv, PlayerServer p) {
        Object pl = srv.playerList;
        for (java.lang.reflect.Method m : pl.getClass().getMethods()) {
            if (!m.getName().equals("isOp") || m.getParameterCount() != 1) continue;
            Class<?> t = m.getParameterTypes()[0];
            try {
                if (t == java.util.UUID.class && p.uuid != null && (Boolean) m.invoke(pl, p.uuid)) return true;
                if (t == String.class && p.username != null && (Boolean) m.invoke(pl, p.username)) return true;
            } catch (ReflectiveOperationException | RuntimeException ignored) { }
        }
        return false;
    }

    static byte[] build(MinecraftServer srv) {
        CommandDispatcher<CommandSource> disp;
        try { disp = LazyCommands.dispatcher(srv); } catch (Throwable t) { return null; }
        if (disp == null) return null;
        TreeSet<String> names = new TreeSet<>();
        for (CommandNode<CommandSource> n : disp.getRoot().getChildren()) if (n.getName() != null && !n.getName().isEmpty()) names.add(n.getName());
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        o.write(VoiceWire.ROOTS);
        int cnt = Math.min(names.size(), 0xFFFF);
        o.write(cnt >>> 8); o.write(cnt);
        int i = 0;
        for (String n : names) {
            if (i++ >= cnt) break;
            byte[] b = n.getBytes(StandardCharsets.UTF_8);
            int ln = Math.min(255, b.length);
            o.write(ln); o.write(b, 0, ln);
        }
        return o.toByteArray();
    }
}
