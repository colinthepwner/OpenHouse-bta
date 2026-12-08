package openhouse.mod.mixin;

import java.io.DataInputStream;
import java.io.IOException;
import net.minecraft.core.net.packet.PacketCustomPayload;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = PacketCustomPayload.class, remap = false)
public abstract class PayloadFullMixin {
    @Redirect(method = "read", at = @At(value = "INVOKE", target = "Ljava/io/DataInputStream;read([B)I"), require = 0)
    private int openhouse$whole(DataInputStream in, byte[] b) throws IOException {
        in.readFully(b);
        return b.length;
    }
}
