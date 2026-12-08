package openhouse.mod.server;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.ConcurrentLinkedQueue;
import openhouse.mod.NickRules;
import net.minecraft.core.net.handler.PacketHandler;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.entity.player.PlayerServer;

public final class Nicks {
    private Nicks() { }

    private static final ConcurrentLinkedQueue<Object[]> q = new ConcurrentLinkedQueue<>();

    public static void got(PacketHandler from, byte[] d) {
        if (q.size() > 64) return;
        q.add(new Object[] { from, NickRules.clean(new String(d, 1, d.length - 1, StandardCharsets.UTF_8)) });
    }

    public static void tick(MinecraftServer s) {
        Object[] e;
        while ((e = q.poll()) != null) {
            PlayerServer p = null;
            for (PlayerServer x : VoiceRelay.players(s)) if (x.playerNetServerHandler == e[0]) { p = x; break; }
            String n = (String) e[1];
            if (p == null || n.equals(p.nickname)) continue;
            p.nickname = n;
            p.hadNicknameSet = true;
            s.playerList.updatePlayerProfile(p.username, p.nickname, p.uuid, p.score, p.chatColor, true, p.isOperator());
            ServerRoom.LOG.info(n.isEmpty() ? "{} took their nickname off" : "{} goes by {} now", p.username, n);
        }
    }
}
