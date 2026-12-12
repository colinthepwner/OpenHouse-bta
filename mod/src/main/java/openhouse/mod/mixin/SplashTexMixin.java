package openhouse.mod.mixin;

import net.minecraft.client.render.TextureManager;
import openhouse.mod.Splash;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = TextureManager.class, remap = false)
public abstract class SplashTexMixin {
    @Inject(method = "refreshTextures", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$splash_refresh(java.util.List<Throwable> errs, CallbackInfo ci) {
        try {
            if (Splash.hold()) { ci.cancel(); return; }
            Splash.step("Reloading textures");
        } catch (Throwable ignored) { }
    }

    @Inject(method = "initDynamicTextures", at = @At("HEAD"), require = 0)
    private void openhouse$splash_anim(java.util.Collection<? super Throwable> errs, CallbackInfo ci) { try { Splash.step("Setting up animations"); } catch (Throwable ignored) { } }

    @Inject(method = "loadTexture", at = @At("HEAD"), require = 0)
    private void openhouse$splash_tex(String path, CallbackInfoReturnable<?> cir) {
        try { String m = Splash.mod_of(path); Splash.step(m == null ? null : "Loading " + m); } catch (Throwable ignored) { }
    }
}
