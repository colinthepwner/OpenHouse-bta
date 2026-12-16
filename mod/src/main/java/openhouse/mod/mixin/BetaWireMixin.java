package openhouse.mod.mixin;

import net.minecraft.core.net.handler.PacketHandler;
import net.minecraft.core.net.packet.PacketCustomPayload;
import openhouse.mod.beta.mp.Wire;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PacketCustomPayload.class, remap = false)
public abstract class BetaWireMixin {
    @Shadow public String channel;
    @Shadow public byte[] data;

    @Inject(method = "handlePacket", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$beta_wire(PacketHandler h, CallbackInfo ci) {
        if (!Wire.CHANNEL.equals(channel)) return;
        ci.cancel();
        if (openhouse.mod.beta.ml.ModLoader.any() || Wire.asks(data)) Wire.got(h, data);
    }
}
