package openhouse.mod.mixin;

import net.minecraft.client.render.WorldRenderer;
import openhouse.mod.Splash;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = WorldRenderer.class, remap = false)
public abstract class SplashDoneMixin {
    @Inject(method = "updateCameraAndRender", at = @At("HEAD"), require = 0)
    private void openhouse$splash_frame(float pt, CallbackInfo ci) { try { Splash.frame(); } catch (Throwable ignored) { } }

    @Inject(method = "updateCameraAndRender", at = @At("RETURN"), require = 0)
    private void openhouse$splash_over(float pt, CallbackInfo ci) { try { Splash.over(); } catch (Throwable ignored) { } }
}
