package openhouse.mod.mixin;

import net.minecraft.client.render.RenderGlobal;
import net.minecraft.client.render.camera.ICamera;
import net.minecraft.core.util.phys.HitResult;
import openhouse.mod.beta.client.Eye;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = RenderGlobal.class, remap = false)
public abstract class BetaDrawOutlineMixin {
    @Inject(method = "drawBlockBreaking", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$beta_cracks(ICamera c, HitResult.Tile hit, float pt, CallbackInfo ci) { if (openhouse.mod.beta.ml.ModLoader.any() && Eye.outline(hit, pt)) ci.cancel(); }
    @Inject(method = "drawSelectionBox", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$beta_outline(ICamera c, HitResult hit, float pt, CallbackInfo ci) { if (openhouse.mod.beta.ml.ModLoader.any() && Eye.outline(hit, pt)) ci.cancel(); }
}
