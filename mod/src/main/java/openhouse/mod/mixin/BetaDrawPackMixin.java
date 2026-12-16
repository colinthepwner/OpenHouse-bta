package openhouse.mod.mixin;

import net.minecraft.client.render.tessellator.TessellatorFont;
import net.minecraft.client.render.tessellator.TessellatorParticleShader;
import net.minecraft.client.render.tessellator.TessellatorShader;
import openhouse.mod.beta.client.Pack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = { TessellatorShader.class, TessellatorFont.class, TessellatorParticleShader.class }, remap = false)
public abstract class BetaDrawPackMixin {
    @Inject(method = "draw()V", at = @At("HEAD"), require = 0)
    private void openhouse$beta_pack(CallbackInfo ci) { if (Pack.any()) Pack.flush(); }
}
