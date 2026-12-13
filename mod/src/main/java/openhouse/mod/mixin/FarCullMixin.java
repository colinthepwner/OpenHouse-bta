package openhouse.mod.mixin;

import net.minecraft.client.render.culling.CameraFrustum;
import net.minecraft.client.render.terrain.ChunkRenderer;
import net.minecraft.core.world.pos.TilePos;
import openhouse.mod.far.Far;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ChunkRenderer.class, remap = false)
public abstract class FarCullMixin {
    @Shadow public boolean visible;
    @Shadow @Final protected TilePos pos;
    @Shadow protected boolean compiled;

    @Inject(method = "cull", at = @At("TAIL"), require = 0)
    private void openhouse$edge(CameraFrustum frustum, float pt, CallbackInfo ci) {
        if (!compiled) Far.unbuilt(pos.x >> 4, pos.z >> 4);
        if (visible && Far.hidden(pos.x >> 4, pos.z >> 4)) visible = false;
    }
}
