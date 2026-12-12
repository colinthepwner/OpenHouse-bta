package openhouse.mod.mixin;

import net.minecraft.client.render.customatlas.CustomAtlasHandler;
import openhouse.mod.Splash;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CustomAtlasHandler.class, remap = false)
public abstract class SplashAtlasMixin {
    @Inject(method = "loadAtlas", at = @At("HEAD"), require = 0)
    private static void openhouse$splash_atlas(net.minecraft.client.render.texturepack.TexturePack pack, net.minecraft.client.render.customatlas.Atlas atlas, String a, String b, CallbackInfo ci) {
        try { Splash.step("Stitching texture atlases"); } catch (Throwable ignored) { }
    }
}
