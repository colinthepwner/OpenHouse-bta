package openhouse.mod.lod.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.render.shader.ShaderProviderInternal;
import openhouse.mod.lod.LodShader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ShaderProviderInternal.class, remap = false)
public abstract class LodShaderMixin {
    @ModifyReturnValue(method = "getShaderSource", at = @At("RETURN"), require = 0)
    private String openhouse$fade(String src, String path) {
        return LodShader.patch(path, src);
    }
}
