package openhouse.mod.lod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.option.GameSettings;
import net.minecraft.client.option.enums.LeavesQuality;
import net.minecraft.client.render.block.model.BlockModel;
import net.minecraft.client.render.culling.CameraFrustum;
import net.minecraft.client.render.terrain.ChunkRendererMultiDraw;
import net.minecraft.client.render.terrain.TerrainRendererMultiDraw;
import net.minecraft.client.render.terrain.VertexBuffer;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import net.minecraft.client.render.tessellator.TessellatorTerrainImpl;
import net.minecraft.core.world.WorldSource;
import net.minecraft.core.world.pos.TilePos;
import net.minecraft.core.world.pos.TilePosc;
import openhouse.mod.lod.Lod;
import openhouse.mod.lod.LodMesh;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ChunkRendererMultiDraw.class, remap = false)
public abstract class LodMeshMixin implements LodMesh.Chunk {
    @Shadow @Final private static TessellatorTerrainImpl TESSELLATOR;
    @Shadow @Final private TerrainRendererMultiDraw terrainRenderer;
    @Unique private final VertexBuffer.Entry<?>[] openhouse$e = new VertexBuffer.Entry<?>[2];
    @Unique private final boolean[] openhouse$v = new boolean[2];

    @Override public VertexBuffer.Entry<?>[] openhouse$lod() { return openhouse$e; }
    @Override public boolean[] openhouse$lodVis() { return openhouse$v; }
    @Override public TilePos openhouse$lodPos() { return ((openhouse.mod.CaveCull.Node) (Object) this).openhouse$pos(); }

    @WrapOperation(method = "renderBlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/block/model/BlockModel;render(Lnet/minecraft/client/render/tessellator/TessellatorGeneral;Lnet/minecraft/core/world/WorldSource;Lnet/minecraft/core/world/pos/TilePosc;)Z"), require = 0)
    private boolean openhouse$split(BlockModel<?> m, TessellatorGeneral t, WorldSource w, TilePosc p, Operation<Boolean> op) {
        if (Lod.dead || t != TESSELLATOR || !LodMesh.is_leaves_model(m) || m.renderLayer() != 0 || GameSettings.LEAVES_QUALITY.value != LeavesQuality.FANCY)
            return op.call(m, t, w, p);
        try {
            return LodMesh.split(terrainRenderer, openhouse$lodPos(), w, p, tess -> op.call(m, tess, w, p));
        } catch (Throwable e) {
            Lod.broke(e);
            Lod.mode = Lod.NORMAL;
            return op.call(m, t, w, p);
        }
    }

    @WrapOperation(method = "rebuild", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/terrain/TerrainRendererMultiDraw;chunkRendered(Lnet/minecraft/client/render/terrain/ChunkRendererMultiDraw;Lnet/minecraft/client/render/tessellator/TessellatorTerrainImpl;I)V"), require = 0)
    private void openhouse$upload(TerrainRendererMultiDraw tr, ChunkRendererMultiDraw cr, TessellatorTerrainImpl t, int pass, Operation<Void> op) {
        op.call(tr, cr, t, pass);
        try { LodMesh.upload(tr, ((openhouse.mod.lod.LodTerrain) tr).openhouse$vertexConfig(), this, ((ChunkRendererMultiDraw) (Object) this).visible); } catch (Throwable e) { Lod.broke(e); }
    }

    @Inject(method = "cull", at = @At("TAIL"), require = 0)
    private void openhouse$band(CameraFrustum f, float pt, CallbackInfo ci) {
        try { LodMesh.cull(terrainRenderer, this, ((ChunkRendererMultiDraw) (Object) this).visible); } catch (Throwable e) { Lod.broke(e); }
    }
}
