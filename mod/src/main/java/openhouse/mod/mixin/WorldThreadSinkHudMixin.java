package openhouse.mod.mixin;

import net.minecraft.client.gui.hud.HudIngame;
import openhouse.mod.WorldThread;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = HudIngame.class, remap = false)
public abstract class WorldThreadSinkHudMixin {
    @Inject(method = "addChatMessage", at = @At("HEAD"), cancellable = true)
    private void openhouse$wt(CharSequence s, CallbackInfo ci) {
        if (!WorldThread.here()) return;
        HudIngame self = (HudIngame) (Object) this;
        WorldThread.soon(() -> self.addChatMessage(s));
        ci.cancel();
    }
}
