package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.world.World;
import net.minecraft.core.world.chunk.ChunkLoaderRegion;
import net.minecraft.core.world.chunk.ChunkLoaderRegionAsync;
import openhouse.mod.SaveLock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ChunkLoaderRegionAsync.class, remap = false)
public abstract class SaveLockMixin {

    @WrapOperation(method = "chunkExists", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/chunk/ChunkLoaderRegion;chunkExists(Lnet/minecraft/core/world/World;II)Z"), require = 0)
    private boolean openhouse$exists(ChunkLoaderRegion loader, World world, int x, int z, Operation<Boolean> op) {
        return SaveLock.writing(world, x, z) || op.call(loader, world, x, z);
    }

    @Inject(method = "isSaving", at = @At("RETURN"), cancellable = true, require = 0)
    private void openhouse$saving(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && SaveLock.c != null) cir.setReturnValue(true);
    }
}
