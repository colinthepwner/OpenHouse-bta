package openhouse.mod.mixin.server;

import net.minecraft.core.net.packet.PacketContainerClose;
import net.minecraft.core.net.packet.PacketCustomPayload;
import net.minecraft.server.entity.player.PlayerServer;
import net.minecraft.server.net.handler.PacketHandlerServer;
import openhouse.mod.beta.server.ServerGuis;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PacketHandlerServer.class, remap = false)
public abstract class BetaGuiServerMixin {
    @Shadow private PlayerServer playerEntity;

    @Inject(method = "handlePackets", at = @At("HEAD"), require = 0)
    private void openhouse$beta_turn(CallbackInfo ci) { ServerGuis.turn(playerEntity); }
    @Inject(method = "handleCustomPayload", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$beta_gui(PacketCustomPayload p, CallbackInfo ci) {
        if (!openhouse.mod.beta.Guis.CH.equals(p.channel)) return;
        ServerGuis.got(playerEntity, p.data);
        ci.cancel();
    }
    @Inject(method = "handleContainerClose", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$beta_close(PacketContainerClose p, CallbackInfo ci) { if (ServerGuis.late_close(playerEntity, p.windowId)) ci.cancel(); }
}
