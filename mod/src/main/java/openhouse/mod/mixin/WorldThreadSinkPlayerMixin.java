package openhouse.mod.mixin;

import net.minecraft.client.entity.player.PlayerLocal;
import net.minecraft.core.achievement.stat.Stat;
import openhouse.mod.WorldThread;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PlayerLocal.class, remap = false)
public abstract class WorldThreadSinkPlayerMixin {
    @Inject(method = "addStat", at = @At("HEAD"), cancellable = true)
    private void openhouse$wt0(Stat s, int n, CallbackInfo ci) {
        if (!WorldThread.here()) return;
        PlayerLocal self = (PlayerLocal) (Object) this;
        WorldThread.soon(() -> self.addStat(s, n));
        ci.cancel();
    }
    @Inject(method = "revokeAchievement", at = @At("HEAD"), cancellable = true)
    private void openhouse$wt1(Stat s, CallbackInfo ci) {
        if (!WorldThread.here()) return;
        PlayerLocal self = (PlayerLocal) (Object) this;
        WorldThread.soon(() -> self.revokeAchievement(s));
        ci.cancel();
    }
}
