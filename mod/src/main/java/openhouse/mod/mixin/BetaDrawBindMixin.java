package openhouse.mod.mixin;

import net.minecraft.client.render.TextureManager;
import net.minecraft.client.render.tessellator.TessellatorFont;
import net.minecraft.client.render.texture.Texture;
import net.minecraft.client.render.texture.stitcher.AtlasStitcher;
import openhouse.mod.beta.client.Pages;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = { Texture.class, TextureManager.class, TessellatorFont.class, AtlasStitcher.class }, targets = "net.minecraft.client.render.tessellator.TessellatorFont$FontRenderBuffer", remap = false)
public abstract class BetaDrawBindMixin {
    @ModifyArg(method = { "bind", "unbind", "bindTexture(I)V", "updateTextureData", "createTexture", "draw", "render" }, at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL41;glBindTexture(II)V"), index = 1, require = 0)
    private int openhouse$beta_bind(int tex) { Pages.on = -1; return tex; }
}
