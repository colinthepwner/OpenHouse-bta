package openhouse.mod.mixin;

import net.minecraft.client.render.WorldRenderer;
import openhouse.mod.beta.client.Eye;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = WorldRenderer.class, remap = false)
public abstract class BetaDrawEyeMixin {
    @Inject(method = "getProjectionMatrix", at = @At("HEAD"), require = 0)
    private void openhouse$beta_frame(Matrix4f m, float pt, CallbackInfoReturnable<Matrix4f> cir) {
        try { if (openhouse.mod.beta.ml.ModLoader.any()) Eye.frame(); } catch (Throwable t) { System.out.println("[RUBE beta] view: " + t); }
    }
    @Inject(method = "getProjectionMatrix", at = @At("RETURN"), require = 0)
    private void openhouse$beta_shift(Matrix4f m, float pt, CallbackInfoReturnable<Matrix4f> cir) { if (openhouse.mod.beta.ml.ModLoader.any()) Eye.shift(m); }

    @Inject(method = "getFOVModifier", at = @At("HEAD"), require = 0)
    private void openhouse$beta_frame7(float pt, boolean world, CallbackInfoReturnable<Float> cir) {
        if (!world || !openhouse.gate.Gate.v7()) return;
        try { if (openhouse.mod.beta.ml.ModLoader.any()) Eye.frame(); } catch (Throwable t) { System.out.println("[RUBE beta] view: " + t); }
    }

    @Inject(method = "getFOVModifier", at = @At("RETURN"), cancellable = true, require = 0)
    private void openhouse$beta_fov(float pt, boolean world, CallbackInfoReturnable<Float> cir) {
        if (world && openhouse.mod.beta.ml.ModLoader.any()) cir.setReturnValue(Eye.fov(cir.getReturnValueF()));
    }
}
