package openhouse.mod.lod.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.option.GameSettings;
import net.minecraft.client.render.RenderGlobal;
import net.minecraft.client.render.camera.ICamera;
import net.minecraft.client.render.culling.CameraFrustum;
import net.minecraft.client.render.renderer.Shaders;
import openhouse.mod.lod.Lod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = RenderGlobal.class, remap = false)
public abstract class LodCullMixin {
    @Inject(method = "cull", at = @At("HEAD"), require = 0)
    private void openhouse$frame(CameraFrustum f, float pt, CallbackInfo ci) {
        ICamera cam = Minecraft.getMinecraft().activeCamera;
        if (cam == null) return;
        boolean shader_ok = Shaders.TERRAIN != null && Shaders.TERRAIN.getUniform("ohLodPass") != -1;
        Minecraft mc = Minecraft.getMinecraft();
        double proj_y = net.minecraft.client.render.renderer.GLRenderer.projectionM4f().m11();
        Lod.frame(cam.getX(pt), cam.getY(pt), cam.getZ(pt), (Integer) GameSettings.RENDER_DISTANCE.value, shader_ok, proj_y, mc.gameWindow.getHeightPixels());
    }
}
