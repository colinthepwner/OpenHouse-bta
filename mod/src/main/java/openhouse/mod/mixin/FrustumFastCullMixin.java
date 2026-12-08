package openhouse.mod.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.render.RenderGlobal;
import net.minecraft.client.render.culling.CameraFrustum;
import openhouse.mod.DirtyFast;
import openhouse.mod.FrameCache;
import net.minecraft.client.render.terrain.ChunkRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = RenderGlobal.class, remap = false)
public abstract class FrustumFastCullMixin {
    @Shadow private ChunkRenderer[] chunkRenderers;

    @Inject(method = "cull", at = @At("HEAD"), require = 0)
    private void openhouse$in(CameraFrustum f, float pt, CallbackInfo ci) {
        if (!DirtyFast.main()) return;
        FrameCache.cull_cam = Minecraft.getMinecraft().activeCamera;
        FrameCache.cull_pt = pt;
        FrameCache.cam_read = false;
        FrameCache.renderers = chunkRenderers;
        FrameCache.cols_ready = false;
        FrameCache.in_cull = true;
    }
    @Inject(method = "cull", at = @At("RETURN"), require = 0)
    private void openhouse$out(CameraFrustum f, float pt, CallbackInfo ci) {
        FrameCache.in_cull = false;
    }
}
