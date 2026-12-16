package openhouse.mod.mixin;

import net.minecraft.client.render.renderer.GLRenderer;
import openhouse.mod.beta.client.Pack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GLRenderer.class, remap = false)
public abstract class BetaDrawPackBufMixin {
    @Inject(method = "render(IIIILnet/minecraft/client/render/renderer/DrawMode;)V", at = @At("HEAD"), require = 0)
    private static void openhouse$beta_pack(CallbackInfo ci) { if (Pack.any()) Pack.flush(); }
}
