package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.io.DataInputStream;
import java.io.IOException;
import net.minecraft.core.net.packet.PacketCustomPayload;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = PacketCustomPayload.class, remap = false)
public abstract class PayloadFullMixin {
    @WrapOperation(method = "read", at = @At(value = "INVOKE", target = "Ljava/io/DataInputStream;read([B)I"), require = 0)
    private int openhouse$whole(DataInputStream in, byte[] b, Operation<Integer> op) throws IOException {
        in.readFully(b);
        return b.length;
    }
}
