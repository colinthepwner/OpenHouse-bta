package openhouse.mod.server;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.entity.player.PlayerServer;
import openhouse.mod.voice.VoiceWire;

public final class SunServer {
    private SunServer() { }
    private static long at;

    static void tick(MinecraftServer srv) {
        long now = System.currentTimeMillis();
        if (now - at < 1000) return;
        at = now;
        for (PlayerServer p : VoiceRelay.players(srv)) {
            if (p.world == null || !VoiceRelay.knows(p.playerNetServerHandler)) continue;
            float a0 = p.world.getCelestialAngle(0f), a1 = p.world.getCelestialAngle(1f);
            byte[] d = new byte[9];
            d[0] = VoiceWire.SUN;
            AfkServer.put(d, 1, Float.floatToIntBits(a0));
            AfkServer.put(d, 5, Float.floatToIntBits(a1));
            VoiceRelay.send(p, d);
        }
    }
}
