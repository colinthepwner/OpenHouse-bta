package openhouse.mod.mesh.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import net.minecraft.client.render.RenderGlobal;
import net.minecraft.client.render.camera.ICamera;
import net.minecraft.client.render.terrain.ChunkRenderer;
import openhouse.mod.mesh.Mesh;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = RenderGlobal.class, remap = false)
public abstract class MeshGlobalMixin {
    @Shadow @Final private List<ChunkRenderer> dirtyChunks;

    @Inject(method = "updateDirtyChunks", at = @At("RETURN"), require = 0)
    private void openhouse$tail(ICamera camera, CallbackInfoReturnable<Boolean> cir) {
        Mesh.dirty_tail(dirtyChunks);
    }

    @WrapOperation(method = "setDirty(IIIIII)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/terrain/ChunkRenderer;isDirty()Z"), require = 0)
    private boolean openhouse$changed(ChunkRenderer cr, Operation<Boolean> op) {
        ((Mesh.Slot) cr).openhouse$bump();
        return op.call(cr);
    }

    @Inject(method = "allChanged()V", at = @At("HEAD"), require = 0)
    private void openhouse$reload(CallbackInfo ci) { Mesh.renderers_changed(); }

    @Inject(method = "allChanged(ZZ)V", at = @At("HEAD"), require = 0)
    private void openhouse$recolour(boolean light, boolean season, CallbackInfo ci) { if (season) Mesh.all_stale(); }
}
