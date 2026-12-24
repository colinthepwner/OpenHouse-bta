package openhouse.mod.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.minecraft.client.net.thread.ThreadConnectToServer", remap = false)
public abstract class OldConnectMixin {
    @Shadow @Final String hostName;
    @Shadow @Final int port;

    @Inject(method = "run", at = @At("HEAD"), require = 0)
    private void openhouse$where(CallbackInfo ci) {
        openhouse.mod.OpenHouseMod.connectingTo(hostName, port);
        openhouse.mod.OpenHouseMod.on_server(null, hostName, port);
    }

    @ModifyArg(method = "run", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/net/packet/Packet2Handshake;<init>(Ljava/lang/String;)V"), require = 0)
    private String openhouse$handshake(String name) {
        String t = openhouse.mod.LocalServer.hostToken(hostName, port);
        return t != null ? t : openhouse.mod.OpenHouseMod.handshakeName(openhouse.mod.OpenHouseMod.targetFor(hostName, port), name);
    }
}
