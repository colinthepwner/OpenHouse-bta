package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.render.terrain.ChunkRendererMultiDraw;
import net.minecraft.core.world.chunk.ChunkCache;
import net.minecraft.core.world.pos.TilePos;
import openhouse.mod.CaveCull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ChunkRendererMultiDraw.class, remap = false)
public abstract class CaveCullBuildMixin {
    @WrapOperation(method = "rebuild", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/chunk/ChunkCache;allLoaded()Z"), require = 0)
    private boolean openhouse$graph(ChunkCache cache, Operation<Boolean> op) {
        boolean ok = op.call(cache);
        if (ok && !CaveCull.OFF) {
            CaveCull.Node n = (CaveCull.Node) this;
            TilePos p = n.openhouse$pos();
            try { n.openhouse$graph(CaveCull.graph(cache, p.x, p.y, p.z, 16, 16, 16)); } catch (Throwable t) { n.openhouse$graph(-1L); }
        }
        return ok;
    }
}
