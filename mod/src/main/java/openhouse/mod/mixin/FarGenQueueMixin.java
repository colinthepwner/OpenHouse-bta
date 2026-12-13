package openhouse.mod.mixin;

import java.util.ArrayList;
import net.minecraft.core.world.chunk.provider.ChunkProviderThreaded;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = ChunkProviderThreaded.ChunkGenThread.class, remap = false)
public interface FarGenQueueMixin {
    @Accessor("chunkQueueSet") ArrayList<?> openhouse$fg_queue();
}
