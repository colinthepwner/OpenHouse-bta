package openhouse.mod.beta.server;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.net.handler.PacketHandler;
import net.minecraft.core.net.packet.PacketCustomPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.entity.player.PlayerServer;
import openhouse.mod.beta.Beta;
import net.minecraft.core.block.entity.TileEntity;
import openhouse.mod.beta.ml.ModLoaderMp;
import openhouse.mod.beta.mp.Numbers;
import openhouse.mod.beta.mp.Wire;

import java.io.DataInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

public final class MpServer {
    private MpServer() { }

    private static final Set<PacketHandler> has_it = Collections.newSetFromMap(Collections.synchronizedMap(new WeakHashMap<>()));

    private static final Set<PacketHandler> sent_files = Collections.newSetFromMap(Collections.synchronizedMap(new WeakHashMap<>()));

    static List<PlayerServer> players() {
        MinecraftServer s = MinecraftServer.getInstance();
        return s == null || s.playerList == null ? Collections.emptyList() : new ArrayList<>(s.playerList.playerEntities);
    }
    static PlayerServer of(PacketHandler h) { for (PlayerServer p : players()) if (p.playerNetServerHandler == h) return p; return null; }
    public static boolean has(PlayerServer p) { return p.playerNetServerHandler != null && has_it.contains(p.playerNetServerHandler); }

    public static void got(PacketHandler h, byte op, DataInputStream in) throws IOException {
        PlayerServer p = of(h);
        if (p == null) return;
        if (op == Wire.HELLO) {
            boolean first = has_it.add(h);
            List<String> gone = Wire.missing(Wire.hello(in));
            send(p, Wire.hello());
            openhouse.mod.beta.Turns.left(p.username);
            if (!first) return;
            send(p, Wire.make(Wire.NUMBERS, Numbers::write));
            if (!gone.isEmpty()) Beta.log(p.username + " has beta mods this server hasn't: " + String.join(", ", gone));
            ModLoaderMp.HandleAllLogins(p);
        } else if (op == Wire.MOD) ModLoaderMp.HandleAllPackets(Wire.mod_packet(in), p);
        else if (op == Wire.JUMP) openhouse.mod.beta.Ride.steer(p, in.readByte() != 0, in.readByte() / 100F, in.readByte() / 100F);
        else if (op == Wire.KEYS) Feel.got(p, in);
        else if (op == Wire.STATS) openhouse.mod.beta.SStat.told(p, in);
        else if (op == Wire.WANT && sent_files.add(h)) send(p, Wire.make(Wire.FILES, Numbers::files));
        else if (op == Wire.OWN) Wire.own(in, new openhouse.mod.beta.game.NetServerHandler(p, p.mcServer));
    }

    public static void send(Player to, byte[] m) {
        if (!(to instanceof PlayerServer) || !has((PlayerServer) to)) return;
        for (byte[] b : Wire.pieces(m)) ((PlayerServer) to).playerNetServerHandler.sendPacket(new PacketCustomPayload(Wire.CHANNEL, b));
    }
    public static void send(Player to, openhouse.mod.beta.game.Packet p) { byte[] m = Wire.packet(p); if (m != null) send(to, m); }
    public static void send_all(byte[] m) { for (PlayerServer p : players()) send(p, m); }

    public static net.minecraft.core.world.World world(int dim) { return MinecraftServer.getInstance().getDimensionWorld(dim); }
    public static void travel(Player p, int dim) {
        MinecraftServer s = MinecraftServer.getInstance();
        if (!(p instanceof PlayerServer) || s == null) return;
        trips.put((PlayerServer) p, dim);
        if (now) { tick(); if (openhouse.mod.beta.game.Minecraft.theMinecraft.field_2806 == p) openhouse.mod.beta.game.Minecraft.theMinecraft.field_2804 = p.world; }
    }

    public static boolean now;
    private static final java.util.Map<PlayerServer, Integer> trips = new java.util.concurrent.ConcurrentHashMap<>();
    public static void tick() {
        openhouse.mod.beta.Ride.tick();
        for (PlayerServer p : trips.keySet()) {
            Integer dim = trips.remove(p);
            if (dim == null || p.removed || !p.isAlive() || p.dimension == dim) continue;
            MinecraftServer.getInstance().playerList.sendPlayerToOtherDimension(p, dim, null, true);
            openhouse.mod.beta.Dims.arrived(p);
        }
    }

    public static void off(Player to) {
        if (!(to instanceof PlayerServer)) return;
        openhouse.mod.beta.Ride.set_jump(to, false);
        PlayerServer p = (PlayerServer) to;
        if (p.playerNetServerHandler == null) return;
        p.playerNetServerHandler.sendPacket(new net.minecraft.core.net.packet.PacketSetRiding(p, null));
        if (p.xd != 0 || p.yd != 0 || p.zd != 0) p.playerNetServerHandler.sendPacket(new net.minecraft.core.net.packet.PacketSetEntityMotion(p));
    }

    public static boolean near(TileEntity t, double r) {
        for (PlayerServer p : players()) if (p.world == t.worldObj && has(p) && t.getDistanceFrom(p.x, p.y, p.z) < r * r) return true;
        return false;
    }
    public static void tile(TileEntity t, byte[] m) {
        double far = 16 * 16;
        for (PlayerServer p : players()) if (p.world == t.worldObj && has(p) && t.getDistanceFrom(p.x, p.y, p.z) < far * far) send(p, m);
    }
}
