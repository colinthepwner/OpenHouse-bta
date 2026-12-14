package openhouse.mod.mixin;

import net.minecraft.core.util.debug.Debug;
import openhouse.mod.WorldThread;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Debug.class, remap = false)
public abstract class WorldThreadDebugMixin {
    @Inject(method = {"push", "change", "pop"}, at = @At("HEAD"), cancellable = true)
    private static void openhouse$wt(CallbackInfo ci) { if (WorldThread.here()) ci.cancel(); }
}
