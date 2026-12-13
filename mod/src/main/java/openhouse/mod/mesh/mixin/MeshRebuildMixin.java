package openhouse.mod.mesh.mixin;

import net.minecraft.client.render.terrain.ChunkRendererMultiDraw;
import net.minecraft.client.render.terrain.TerrainRendererMultiDraw;
import openhouse.mod.mesh.Mesh;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ChunkRendererMultiDraw.class, remap = false, priority = 1100)
public abstract class MeshRebuildMixin implements Mesh.Tr {
    @Shadow @Final private TerrainRendererMultiDraw terrainRenderer;
    @Override public TerrainRendererMultiDraw openhouse$tr() { return terrainRenderer; }

    @Inject(method = "rebuild", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$mesh(boolean priority, CallbackInfoReturnable<Boolean> cir) {
        int r = Mesh.rebuild((ChunkRendererMultiDraw) (Object) this, priority);
        if (r >= 0) { cir.setReturnValue(r == 1); Mesh.after((ChunkRendererMultiDraw) (Object) this, priority, r == 1); }
    }

    @Inject(method = "rebuild", at = @At("RETURN"), require = 0)
    private void openhouse$checked(boolean priority, CallbackInfoReturnable<Boolean> cir) {
        if (Mesh.CHECK) Mesh.check_end((ChunkRendererMultiDraw) (Object) this, cir.getReturnValueZ());
    }
}
