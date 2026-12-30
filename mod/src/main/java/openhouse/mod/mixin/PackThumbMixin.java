package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.render.texture.TextureBuffered;
import net.minecraft.client.render.texturepack.TexturePackCustom;
import net.minecraft.client.render.texturepack.TexturePackDefault;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = { TexturePackCustom.class, TexturePackDefault.class }, remap = false)
public abstract class PackThumbMixin {
    @WrapOperation(method = "disposeOfTexturePack", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/texture/TextureBuffered;delete()Z"), require = 0)
    private boolean openhouse$drawn(TextureBuffered tex, Operation<Boolean> op) { return tex != null && op.call(tex); }
}
