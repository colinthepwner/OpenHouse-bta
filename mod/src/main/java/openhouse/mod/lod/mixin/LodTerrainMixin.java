package openhouse.mod.lod.mixin;

import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.client.render.renderer.Shaders;
import net.minecraft.client.render.terrain.ChunkRendererMultiDraw;
import net.minecraft.client.render.terrain.RegionBuffer;
import net.minecraft.client.render.terrain.RenderList;
import net.minecraft.client.render.terrain.RenderRegion;
import net.minecraft.client.render.terrain.TerrainRendererMultiDraw;
import net.minecraft.client.render.tessellator.TessellatorTerrainImpl;
import openhouse.mod.lod.Lod;
import openhouse.mod.lod.LodMesh;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = TerrainRendererMultiDraw.class, remap = false)
public abstract class LodTerrainMixin implements openhouse.mod.lod.LodTerrain {
    @Shadow @Final private TessellatorTerrainImpl.TerrainVertexConfig vertexConfig;
    @Shadow @Final private Vector3d renderPos;
    @Shadow @Final public RegionBuffer<TessellatorTerrainImpl.TerrainVertexConfig> regionBuffer;

    @Override public Object openhouse$vertexConfig() { return vertexConfig; }

    @Inject(method = "chunkDeleted", at = @At("HEAD"), require = 0)
    private void openhouse$gone(ChunkRendererMultiDraw cr, CallbackInfo ci) {
        try { LodMesh.delete((TerrainRendererMultiDraw) (Object) this, (LodMesh.Chunk) cr); } catch (Throwable e) { Lod.broke(e); }
    }

    @Inject(method = "renderSolidTerrain", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/tessellator/TessellatorTerrainImpl$TerrainVertexConfig;disable()V"), require = 0)
    private void openhouse$draw(float pt, CallbackInfo ci) {
        boolean fade = Lod.in_use && Lod.SHOW.isEmpty();
        try {
          try {
            for (RenderRegion<TessellatorTerrainImpl.TerrainVertexConfig> region : regionBuffer.getAllRegions()) {
                RenderList<?>[] lists = ((LodMesh.Region) region).openhouse$lists();
                boolean outer = lists[LodMesh.OUTER_I] != null && lists[LodMesh.OUTER_I].size() > 0;
                boolean deep = lists[LodMesh.DEEP_I] != null && lists[LodMesh.DEEP_I].size() > 0;
                if (!outer && !deep) continue;
                GLRenderer.pushFrame();
                GLRenderer.modelM4f().translate((float) ((double) (region.posX << 9) - renderPos.x), (float) (-renderPos.y), (float) ((double) (region.posZ << 9) - renderPos.z));
                GLRenderer.globalSetUniforms(Shaders.TERRAIN);

                if (outer) { Shaders.TERRAIN.uniformInt("ohLodPass", 0); lists[LodMesh.OUTER_I].draw(); }
                if (deep) {
                    Shaders.TERRAIN.uniformFloat("ohLodNear", (float) Lod.near);
                    Shaders.TERRAIN.uniformFloat("ohLodFar", (float) Lod.far);
                    Shaders.TERRAIN.uniformInt("ohLodPass", fade ? 1 : 0);
                    lists[LodMesh.DEEP_I].draw();
                }
                GLRenderer.popFrame();
            }
          } catch (Throwable e) { Lod.broke(e); }
        } finally {
            try { Shaders.TERRAIN.uniformInt("ohLodPass", 0); } catch (Throwable ignored) { }
        }
    }
}
