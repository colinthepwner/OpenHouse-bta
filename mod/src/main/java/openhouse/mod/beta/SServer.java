package openhouse.mod.beta;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.entity.EntityTrackerImpl;
import net.minecraft.server.entity.player.PlayerServer;
import openhouse.mod.beta.game.NetServerHandler;
import openhouse.mod.beta.game.Packet;
import openhouse.mod.beta.mp.Wire;
import openhouse.mod.beta.server.MpServer;

public final class SServer {
    public static MinecraftServer get_mcServer(PlayerServer p) { return p.mcServer; }
    public static NetServerHandler get_playerNetServerHandler(PlayerServer p) { return new NetServerHandler(p, p.mcServer); }
    public static EntityTrackerImpl getEntityTracker(MinecraftServer s, int dim) { return s.getEntityTracker(dim); }

    public static void sendPacketToTrackedPlayers(EntityTrackerImpl t, Entity e, Packet p) { send(e, p, false); }
    public static void sendPacketToTrackedPlayersAndTrackedEntity(EntityTrackerImpl t, Entity e, Packet p) { send(e, p, true); }

    static void send(Entity e, Packet p, boolean self) {
        byte[] d = Wire.packet(p);
        if (d != null) for (Player q : e.world.players) if ((q != e || self) && q.distanceToSqr(e) < 160 * 160) MpServer.send(q, d);
    }
    private SServer() { }
}
