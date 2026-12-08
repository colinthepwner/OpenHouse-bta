package openhouse.mod.mixin;

import net.minecraft.client.render.culling.CameraFrustum;
import net.minecraft.client.render.terrain.ChunkRenderer;
import openhouse.mod.FrameCache;
import org.joml.primitives.AABBdc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = ChunkRenderer.class, remap = false)
public abstract class FrustumFastMixin {
    @Redirect(method = "cull", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/culling/CameraFrustum;isVisible(Lorg/joml/primitives/AABBdc;F)Z"), require = 0)
    private boolean openhouse$visible(CameraFrustum f, AABBdc bb, float pt) {
        return FrameCache.visible(f, bb, pt);
    }
}
