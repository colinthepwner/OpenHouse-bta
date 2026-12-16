package openhouse.mod.beta.client;

import net.minecraft.client.net.handler.PacketHandlerClient;
import net.minecraft.core.net.handler.PacketHandler;
import net.minecraft.core.net.packet.PacketCustomPayload;
import openhouse.mod.beta.ml.Boot;
import openhouse.mod.beta.mp.Wire;

import java.util.List;

public final class Answer {
    private Answer() { }

    public static void to(PacketHandler h) {
        List<String> l = Boot.ids();
        byte[] m = Wire.make(Wire.HAVE, o -> { o.writeShort(l.size()); for (String s : l) o.writeUTF("beta_" + s); });
        for (byte[] b : Wire.pieces(m)) ((PacketHandlerClient) h).addToSendQueue(new PacketCustomPayload(Wire.CHANNEL, b));
    }
}
