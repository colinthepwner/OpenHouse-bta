package openhouse.mod.mixin;

import net.minecraft.core.world.chunk.Chunk;
import net.minecraft.core.world.chunk.provider.ChunkProviderThreaded;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = ChunkProviderThreaded.class, remap = false)
public interface WorldThreadChunkAccess {
    @Invoker("addChunk") void openhouse$wt_add(Chunk c);
    @Invoker("handleDecoration") boolean openhouse$wt_deco(Chunk c);
    @Invoker("saveChunk") void openhouse$wt_save(Chunk c);
}
