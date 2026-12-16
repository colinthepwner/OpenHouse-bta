package openhouse.mod.mixin.server;

import net.minecraft.server.entity.player.PlayerServer;
import openhouse.mod.beta.server.ServerGuis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PlayerServer.class, remap = false)
public abstract class BetaGuiTickMixin {
    @Inject(method = "tick", at = @At("HEAD"), require = 0)
    private void openhouse$beta_turn(CallbackInfo ci) { ServerGuis.turn((PlayerServer) (Object) this); }
    @Inject(method = "tick", at = @At("TAIL"), require = 0)
    private void openhouse$beta_tick(CallbackInfo ci) { ServerGuis.tick((PlayerServer) (Object) this); }
}
