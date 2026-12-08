package openhouse.mod.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.render.RenderGlobal;
import net.minecraft.client.render.camera.ICamera;
import net.minecraft.client.render.culling.CameraFrustum;
import net.minecraft.client.render.terrain.ChunkRenderer;
import openhouse.mod.CaveCull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = RenderGlobal.class, remap = false)
public abstract class CaveCullMixin {
    @Shadow private ChunkRenderer[] chunkRenderers;

    @Inject(method = "cull", at = @At("HEAD"), require = 0)
    private void openhouse$walk(CameraFrustum frustum, float pt, CallbackInfo ci) {
        openhouse.mod.ChunkSettle.apply(Minecraft.getMinecraft().currentWorld);
        ICamera cam = Minecraft.getMinecraft().activeCamera;
        if (cam == null) { CaveCull.walk(null, 0, 0, 0); return; }
        CaveCull.walk(chunkRenderers, cam.getX(pt), cam.getY(pt), cam.getZ(pt));
    }
}
