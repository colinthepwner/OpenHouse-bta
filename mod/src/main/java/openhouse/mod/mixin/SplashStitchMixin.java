package openhouse.mod.mixin;

import net.minecraft.client.render.texture.stitcher.AtlasStitcher;
import net.minecraft.client.render.texture.stitcher.IconCoordinate;
import openhouse.mod.Splash;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = AtlasStitcher.class, remap = false)
public abstract class SplashStitchMixin {
    @Inject(method = "getImage", at = @At("HEAD"), require = 0)
    private void openhouse$splash_img(String path, IconCoordinate ic, CallbackInfoReturnable<?> cir) {
        try { String m = ic == null || ic.namespaceId == null ? null : Splash.mod_name(ic.namespaceId.namespace()); Splash.step(m == null ? null : "Loading " + m); } catch (Throwable ignored) { }
    }
}
