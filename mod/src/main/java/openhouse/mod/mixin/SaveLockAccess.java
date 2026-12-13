package openhouse.mod.mixin;

import java.util.concurrent.locks.Lock;
import net.minecraft.core.world.chunk.ChunkLoaderRegionAsync;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = ChunkLoaderRegionAsync.class, remap = false)
public interface SaveLockAccess {
    @Accessor("lockChunksToSave")
    static Lock openhouse$lock() { throw new AssertionError(); }
}
