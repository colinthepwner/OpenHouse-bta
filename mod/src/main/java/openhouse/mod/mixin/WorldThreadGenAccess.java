package openhouse.mod.mixin;

import java.util.ArrayList;
import net.minecraft.core.world.chunk.provider.ChunkProviderThreaded;
import net.minecraft.core.world.pos.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = ChunkProviderThreaded.ChunkGenThread.class, remap = false)
public interface WorldThreadGenAccess {
    @Accessor("chunkQueueSet") ArrayList<ChunkPos> openhouse$wt_queue();
}
