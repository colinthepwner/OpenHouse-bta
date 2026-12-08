package openhouse.mod.mixin.server;

import net.minecraft.core.net.packet.PacketGuidebook;
import net.minecraft.server.net.handler.PacketHandlerServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PacketHandlerServer.class, remap = false)
public abstract class GuidebookKeepMixin {
    @Inject(method = "handleGuidebook", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$keep(PacketGuidebook p, CallbackInfo ci) { ci.cancel(); }
}
