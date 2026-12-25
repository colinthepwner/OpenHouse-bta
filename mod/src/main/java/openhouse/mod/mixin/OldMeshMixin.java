package openhouse.mod.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import net.minecraft.client.render.terrain.ChunkRendererMultiDraw;
import net.minecraft.client.render.tessellator.TessellatorTerrainImpl;
import net.minecraft.core.block.Block;
import net.minecraft.core.world.chunk.ChunkCache;
import net.minecraft.core.world.pos.TilePos;
import openhouse.mod.OldMesh;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ChunkRendererMultiDraw.class, remap = false)
public abstract class OldMeshMixin {
    @Shadow @Final private static TessellatorTerrainImpl TESSELLATOR;
    @Shadow @Final private TilePos min;
    @Shadow @Final private TilePos max;

    @Inject(method = "rebuild", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/block/model/BlockModelDispatcher;getInstance()Lnet/minecraft/client/render/block/model/BlockModelDispatcher;"), require = 0)
    private void openhouse$old_cell(boolean priority, CallbackInfoReturnable<Boolean> cir, @Local ChunkCache cc, @Local TilePos pos, @Local(index = 7) int pass, @Local Block<?> block) {
        if (!OldMesh.off) OldMesh.cell(this, cc, TESSELLATOR, min, max, pos, pass, block);
    }

    @Inject(method = "rebuild", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/terrain/TerrainRendererMultiDraw;chunkRendered(Lnet/minecraft/client/render/terrain/ChunkRendererMultiDraw;Lnet/minecraft/client/render/tessellator/TessellatorTerrainImpl;I)V"), require = 0)
    private void openhouse$old_drew(boolean priority, CallbackInfoReturnable<Boolean> cir, @Local(index = 9) LocalBooleanRef drew) {
        if (OldMesh.drew) { OldMesh.drew = false; drew.set(true); }
    }
}
