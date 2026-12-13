package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.render.RenderGlobal;
import net.minecraft.client.render.terrain.ChunkRenderer;
import openhouse.mod.MeshBudget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = RenderGlobal.class, remap = false)
public abstract class MeshBudgetMixin {
    @WrapOperation(method = "updateDirtyChunks", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/terrain/ChunkRenderer;rebuild(Z)Z", ordinal = 0), require = 0)
    private boolean openhouse$near(ChunkRenderer cr, boolean force, Operation<Boolean> op) {
        long t = System.nanoTime();
        try { return op.call(cr, force); } finally { MeshBudget.spent(System.nanoTime() - t, false); }
    }

    @WrapOperation(method = "updateDirtyChunks", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/terrain/ChunkRenderer;rebuild(Z)Z", ordinal = 1), require = 0)
    private boolean openhouse$far(ChunkRenderer cr, boolean force, Operation<Boolean> op) {
        if (!MeshBudget.go_far()) return false;
        long t = System.nanoTime();
        try { return op.call(cr, force); } finally { MeshBudget.spent(System.nanoTime() - t, true); }
    }
}
