package openhouse.mod.mixin;

import net.minecraft.client.render.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = WorldRenderer.class, remap = false)
public abstract class BetaFrameMixin {
    @Inject(method = "updateCameraAndRender", at = @At("TAIL"), require = 0)
    private void openhouse$beta_frame(float pt, CallbackInfo ci) {
        if (openhouse.mod.beta.ml.ModLoader.any()) openhouse.mod.beta.client.ClientGuis.frame(pt);
    }
}
