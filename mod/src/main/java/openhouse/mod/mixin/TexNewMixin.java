package openhouse.mod.mixin;

import net.minecraft.client.render.texture.stitcher.IconCoordinate;
import net.minecraft.client.render.texture.stitcher.TextureRegistry;
import net.minecraft.core.util.collection.NamespaceID;
import openhouse.mod.TexNew;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TextureRegistry.class)
public abstract class TexNewMixin {
    @Inject(method = "getTexture(Lnet/minecraft/core/util/collection/NamespaceID;)Lnet/minecraft/client/render/texture/stitcher/IconCoordinate;", at = @At("HEAD"), cancellable = true, require = 0)
    private static void openhouse$old_name(NamespaceID id, CallbackInfoReturnable<IconCoordinate> cir) {
        if (id == null || !"minecraft".equals(id.namespace())) return;
        String now = TexNew.of(id.value());
        if (now != null) cir.setReturnValue(TextureRegistry.getTexture("minecraft:" + now));
    }
}
