package openhouse.mod.mixin;

import net.minecraft.client.net.handler.PacketHandlerClient;
import net.minecraft.core.net.packet.PacketCustomPayload;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PacketHandlerClient.class, remap = false)
public abstract class BetaGuiClientMixin {
    @Inject(method = "handleCustomPayload", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$beta_gui(PacketCustomPayload p, CallbackInfo ci) {
        if (!openhouse.mod.beta.Guis.CH.equals(p.channel)) return;
        openhouse.mod.beta.client.ClientGuis.got(p.data);
        ci.cancel();
    }
}
