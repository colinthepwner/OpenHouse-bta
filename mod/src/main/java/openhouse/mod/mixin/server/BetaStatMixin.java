package openhouse.mod.mixin.server;

import net.minecraft.core.achievement.stat.Stat;
import net.minecraft.server.entity.player.PlayerServer;
import openhouse.mod.beta.SStat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PlayerServer.class, remap = false)
public abstract class BetaStatMixin {
    @Inject(method = "addStat", at = @At("HEAD"), require = 0)
    private void openhouse$beta_given(Stat s, int n, CallbackInfo ci) { if (openhouse.mod.beta.ml.ModLoader.any()) SStat.given((PlayerServer) (Object) this, s, n); }
}
