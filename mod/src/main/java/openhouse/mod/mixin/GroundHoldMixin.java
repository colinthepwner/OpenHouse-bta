package openhouse.mod.mixin;

import net.minecraft.client.entity.player.PlayerLocalMultiplayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PlayerLocalMultiplayer.class, remap = false)
public abstract class GroundHoldMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$hold(CallbackInfo ci) {
        try { if (openhouse.mod.GroundHold.hold((net.minecraft.core.entity.player.Player) (Object) this)) ci.cancel(); } catch (Throwable ignored) { }
    }
}
