package openhouse.mod.beta.ml;

import openhouse.mod.beta.game.Packet;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

public class Packet230ModLoader extends Packet {
    private static final int MAX = 65535;
    public int modId, packetType;
    public int[] dataInt = new int[0];
    public float[] dataFloat = new float[0];
    public String[] dataString = new String[0];

    @Override public void readPacketData(DataInputStream in) throws IOException {
        modId = in.readInt();
        packetType = in.readInt();
        dataInt = new int[len(in, "ints")];
        for (int i = 0; i < dataInt.length; i++) dataInt[i] = in.readInt();
        dataFloat = new float[len(in, "floats")];
        for (int i = 0; i < dataFloat.length; i++) dataFloat[i] = in.readFloat();
        dataString = new String[len(in, "strings")];
        for (int i = 0; i < dataString.length; i++) {
            byte[] b = new byte[len(in, "letters")];
            in.readFully(b);
            dataString[i] = new String(b, StandardCharsets.UTF_8);
        }
    }
    static int len(DataInputStream in, String what) throws IOException {
        int n = in.readInt();

        if (n < 0 || n > MAX || n > in.available()) throw new IOException("packet 230 with " + n + " " + what);
        return n;
    }

    @Override public void writePacketData(DataOutputStream out) throws IOException {
        out.writeInt(modId);
        out.writeInt(packetType);
        out.writeInt(cap(dataInt == null ? 0 : dataInt.length, "ints"));
        if (dataInt != null) for (int v : dataInt) out.writeInt(v);
        out.writeInt(cap(dataFloat == null ? 0 : dataFloat.length, "floats"));
        if (dataFloat != null) for (float v : dataFloat) out.writeFloat(v);
        out.writeInt(cap(dataString == null ? 0 : dataString.length, "strings"));
        if (dataString != null) for (String s : dataString) {
            byte[] b = s == null ? new byte[0] : s.getBytes(StandardCharsets.UTF_8);
            out.writeInt(cap(b.length, "letters"));
            out.write(b);
        }
    }
    static int cap(int n, String what) throws IOException { if (n > MAX) throw new IOException("packet 230 with " + n + " " + what + ", " + MAX + " is the most"); return n; }

    @Override public int getPacketSize() {
        int n = 20 + (dataInt == null ? 0 : dataInt.length * 4) + (dataFloat == null ? 0 : dataFloat.length * 4);
        if (dataString != null) for (String s : dataString) n += 4 + (s == null ? 0 : s.length());
        return n;
    }
}
