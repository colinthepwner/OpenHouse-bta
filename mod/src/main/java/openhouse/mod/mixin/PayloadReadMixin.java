package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.io.DataInputStream;
import java.io.IOException;
import net.minecraft.core.net.packet.Packet;
import net.minecraft.core.net.packet.PacketCustomPayload;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = Packet.class, remap = false)
public abstract class PayloadReadMixin {
    @WrapOperation(method = "readPacket", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/net/packet/Packet;read(Ljava/io/DataInputStream;)V"), require = 0)
    private static void openhouse$big_read(Packet p, DataInputStream in, Operation<Void> op) throws IOException {
        if (!(p instanceof PacketCustomPayload)) { op.call(p, in); return; }
        PacketCustomPayload c = (PacketCustomPayload) p;
        c.channel = Packet.readStringUTF8(in, 128);
        int len = in.readInt();
        if (len > 0 && len < 1 << 21) { c.data = new byte[len]; in.readFully(c.data); }
    }
}
