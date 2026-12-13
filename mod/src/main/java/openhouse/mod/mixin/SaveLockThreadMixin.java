package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.concurrent.locks.Lock;
import net.minecraft.core.world.World;
import net.minecraft.core.world.chunk.Chunk;
import net.minecraft.core.world.chunk.ChunkLoaderRegion;
import openhouse.mod.SaveLock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.minecraft.core.world.chunk.ChunkLoaderRegionAsync$ChunkSaveThread", remap = false)
public abstract class SaveLockThreadMixin {
    @WrapOperation(method = "run", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/chunk/ChunkLoaderRegion;saveChunk(Lnet/minecraft/core/world/World;Lnet/minecraft/core/world/chunk/Chunk;)V"), require = 0)
    private void openhouse$write(ChunkLoaderRegion loader, World world, Chunk chunk, Operation<Void> op) {
        Lock lock;
        if (!SaveLock.ON || (lock = SaveLockAccess.openhouse$lock()) == null) { op.call(loader, world, chunk); return; }

        SaveLock.w = world; SaveLock.c = chunk;
        lock.unlock();
        try { op.call(loader, world, chunk); }
        finally { lock.lock(); SaveLock.c = null; SaveLock.w = null; }
    }
}
