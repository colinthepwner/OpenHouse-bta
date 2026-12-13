package openhouse.mod.mixin;

import net.minecraft.client.render.FogManager;
import openhouse.mod.far.Far;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = FogManager.class, remap = false)
public abstract class FarFogMixin {
    @Inject(method = "setupFog", at = @At("RETURN"), require = 0)
    private void openhouse$far(int mode, float far, float pt, FogManager.FogState dest, CallbackInfoReturnable<FogManager.FogState> cir) {
        FogManager.FogState s = cir.getReturnValue();
        Far.fog(s == null ? dest : s, mode, far);
    }
}
