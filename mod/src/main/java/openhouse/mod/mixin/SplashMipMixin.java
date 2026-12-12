package openhouse.mod.mixin;

import net.minecraft.client.render.texture.Texture;
import openhouse.mod.Splash;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Texture.class, remap = false)
public abstract class SplashMipMixin {
    @Inject(method = "generateMipmaps", at = @At("HEAD"), require = 0)
    private void openhouse$splash_mip(java.nio.ByteBuffer buf, java.awt.image.BufferedImage im, int lvls, boolean b, CallbackInfo ci) {
        try { Splash.step("Generating mipmaps"); } catch (Throwable ignored) { }
    }
}
