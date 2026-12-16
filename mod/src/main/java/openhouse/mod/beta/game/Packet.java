package openhouse.mod.beta.game;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public abstract class Packet {
    public final long creationTimeMillis = System.currentTimeMillis();
    public boolean isChunkDataPacket;

    public static final Map<Integer, Class<?>> KINDS = new ConcurrentHashMap<>();
    public static final Map<Class<?>, Integer> IDS = new ConcurrentHashMap<>();
    public static void addIdClassMapping(int id, boolean client, boolean server, Class<?> c) {
        if (KINDS.putIfAbsent(id, c) != null) throw new IllegalArgumentException("Duplicate packet id:" + id);
        IDS.put(c, id);
    }
    public static Packet getNewPacket(int id) {
        Class<?> c = KINDS.get(id);
        try { return c == null ? null : (Packet) c.getDeclaredConstructor().newInstance(); }
        catch (ReflectiveOperationException e) { openhouse.mod.beta.Beta.log_once("packet " + id + ": " + e); return null; }
    }
    public final int getPacketId() { return IDS.getOrDefault(getClass(), -1); }
    public void processPacket(NetHandler h) { }

    public abstract void readPacketData(DataInputStream in) throws IOException;
    public abstract void writePacketData(DataOutputStream out) throws IOException;
    public abstract int getPacketSize();

    public static void writeString(String s, DataOutputStream out) throws IOException {
        if (s.length() > 32767) throw new IOException("String too big");
        out.writeShort(s.length());
        out.writeChars(s);
    }
    public static String readString(DataInputStream in, int max) throws IOException {
        int n = in.readShort();
        if (n < 0 || n > max) throw new IOException("Received string length longer than maximum allowed (" + n + " > " + max + ")");
        StringBuilder b = new StringBuilder(n);
        for (int i = 0; i < n; i++) b.append(in.readChar());
        return b.toString();
    }
}
