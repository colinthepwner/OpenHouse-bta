package openhouse.mod.mixin;

import net.minecraft.core.net.packet.PacketCustomPayload;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(value = PacketCustomPayload.class, remap = false)
public abstract class PayloadBigMixin {
    private static final int BIG = 1 << 21;

    @ModifyConstant(method = "<init>(Ljava/lang/String;[B)V", constant = @Constant(intValue = 32768), require = 0)
    private int openhouse$big_bytes(int was) { return BIG; }

    @ModifyConstant(method = "<init>(Ljava/lang/String;Ljava/nio/ByteBuffer;)V", constant = @Constant(intValue = 32768), require = 0)
    private int openhouse$big_buf(int was) { return BIG; }
}
