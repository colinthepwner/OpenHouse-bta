package openhouse.mod.beta.mp;

import net.minecraft.core.net.handler.PacketHandler;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.game.NetClientHandler;
import openhouse.mod.beta.game.NetHandler;
import openhouse.mod.beta.game.Packet;
import openhouse.mod.beta.ml.BaseModMp;
import openhouse.mod.beta.ml.ModLoaderMp;
import openhouse.mod.beta.ml.Packet230ModLoader;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class Wire {
    private Wire() { }

    public static final String CHANNEL = "openhouse:rubeb";
    public static final byte HELLO = 0, MOD = 1, TILE = 2, SPAWN = 3, JUMP = 5, WANT = 6, FILES = 7, NUMBERS = 8, OWN = 9, SOUND = 10, TURN = 11, FEEL = 12, KEYS = 13, STATS = 14, ASK = 15, HAVE = 16;
    static final int PIECE = 30000, MAX = 4 << 20;

    private static final Map<PacketHandler, ByteArrayOutputStream> parts = Collections.synchronizedMap(new WeakHashMap<>());

    public static List<byte[]> pieces(byte[] m) {
        List<byte[]> l = new ArrayList<>();
        for (int i = 0; i == 0 || i < m.length; i += PIECE) {
            int n = Math.min(PIECE, m.length - i);
            byte[] b = new byte[n + 1];
            b[0] = (byte) (i + n < m.length ? 1 : 0);
            System.arraycopy(m, i, b, 1, n);
            l.add(b);
        }
        return l;
    }

    public static void got(PacketHandler h, byte[] d) {
        if (d == null || d.length < 1) return;
        byte[] m;
        ByteArrayOutputStream b = parts.get(h);
        if (d[0] == 0 && b == null) m = java.util.Arrays.copyOfRange(d, 1, d.length);
        else {
            if (b == null) parts.put(h, b = new ByteArrayOutputStream());
            b.write(d, 1, d.length - 1);
            if (b.size() > MAX) { parts.remove(h); Beta.log_once("a beta mod message over " + MAX + " bytes: dropped"); return; }
            if (d[0] != 0) return;
            parts.remove(h);
            m = b.toByteArray();
        }
        if (m.length == 0) return;
        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(m));
            byte op = in.readByte();
            if (op == ASK) { if (!h.isServerHandler()) openhouse.mod.beta.client.Answer.to(h); }
            else if (op == HAVE) { if (h.isServerHandler()) openhouse.mod.beta.server.Door.got(h, hello(in)); }
            else if (h.isServerHandler()) openhouse.mod.beta.server.MpServer.got(h, op, in);
            else openhouse.mod.beta.client.MpClient.got(h, op, in);
        } catch (Throwable t) {
            Beta.log_once("beta mod message " + m[0] + ": " + t);
        }
    }

    public static boolean asks(byte[] d) { return d != null && d.length == 2 && d[0] == 0 && d[1] == ASK; }

    public interface Fill { void to(DataOutputStream o) throws IOException; }
    public static byte[] make(byte op, Fill f) {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        try { DataOutputStream o = new DataOutputStream(b); o.writeByte(op); f.to(o); } catch (IOException e) { throw new IllegalArgumentException(e.getMessage(), e); }
        return b.toByteArray();
    }

    public static byte[] packet(Packet p) {
        if (p instanceof Packet230ModLoader) return mod_packet((Packet230ModLoader) p);
        int id = p == null ? -1 : p.getPacketId();
        if (id >= 0) return make(OWN, o -> { o.writeInt(id); p.writePacketData(o); });
        Beta.log_once("a mod sends " + (p == null ? "no packet" : p.getClass().getName()) + " and never mapped it");
        return null;
    }
    static final NetHandler CLIENT = new NetClientHandler();
    public static void own(DataInputStream in, NetHandler from) throws IOException {
        int id = in.readInt();
        Packet p = Packet.getNewPacket(id);
        if (p == null) { Beta.log_once("packet " + id + ": no mod here has that one"); return; }
        p.readPacketData(in);
        p.processPacket(from == null ? CLIENT : from);
    }
    public static byte[] mod_packet(Packet230ModLoader p) { return make(MOD, p::writePacketData); }
    public static Packet230ModLoader mod_packet(DataInputStream in) throws IOException { Packet230ModLoader p = new Packet230ModLoader(); p.readPacketData(in); return p; }

    public static byte[] hello() {
        List<BaseModMp> l = ModLoaderMp.mods();
        return make(HELLO, o -> { o.writeShort(l.size()); for (BaseModMp m : l) o.writeUTF(m.toString()); });
    }
    public static List<String> hello(DataInputStream in) throws IOException {
        List<String> l = new ArrayList<>();
        for (int n = in.readUnsignedShort(); n > 0; n--) l.add(in.readUTF());
        return l;
    }

    public static List<String> missing(List<String> theirs) {
        List<String> l = new ArrayList<>(theirs);
        for (BaseModMp m : ModLoaderMp.mods()) l.remove(m.toString());
        return l;
    }
}
