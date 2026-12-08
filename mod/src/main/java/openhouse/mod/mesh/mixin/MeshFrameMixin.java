package openhouse.mod.mesh.mixin;

import net.minecraft.client.render.WorldRenderer;
import openhouse.mod.mesh.Mesh;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = WorldRenderer.class, remap = false)
public abstract class MeshFrameMixin {
    @Inject(method = "renderWorld", at = @At("HEAD"), require = 0)
    private void openhouse$frame(float pt, long until, CallbackInfo ci) { Mesh.new_frame(); }
}
