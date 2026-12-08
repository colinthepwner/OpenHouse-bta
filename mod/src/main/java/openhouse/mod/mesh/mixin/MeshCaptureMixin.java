package openhouse.mod.mesh.mixin;

import net.minecraft.client.render.terrain.ChunkRendererMultiDraw;
import net.minecraft.client.render.terrain.TerrainRendererMultiDraw;
import net.minecraft.client.render.tessellator.TessellatorTerrainImpl;
import openhouse.mod.mesh.Mesh;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = TerrainRendererMultiDraw.class, remap = false)
public abstract class MeshCaptureMixin {
    @Inject(method = "chunkRendered", at = @At("HEAD"), require = 0)
    private void openhouse$cap(ChunkRendererMultiDraw cr, TessellatorTerrainImpl t, int pass, CallbackInfo ci) {
        if (Mesh.CHECK) Mesh.captured(cr, t, pass);
    }
}
