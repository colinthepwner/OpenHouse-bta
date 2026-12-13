package openhouse.mod.mixin;

import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.world.chunk.provider.ChunkProviderThreadedClient;
import net.minecraft.core.world.World;
import net.minecraft.core.world.chunk.Chunk;
import net.minecraft.core.world.chunk.ChunkLoader;
import net.minecraft.core.world.chunk.provider.ChunkProviderThreaded;
import net.minecraft.core.world.pos.ChunkPos;
import openhouse.mod.far.FarGen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ChunkProviderThreaded.class, remap = false)
public abstract class FarGenMixin implements FarGen.Prov {
    @Shadow @Final protected World world;
    @Shadow @Final protected ChunkLoader chunkLoader;
    @Shadow @Final protected ChunkProviderThreaded.ChunkGenThread genThread;
    @Shadow @Final protected Map<ChunkPos, Chunk> preparedUndecoratedChunks;
    @Shadow @Final protected Set<Chunk> positionsToCheckIfCanDecorate;

    @Override public boolean openhouse$fg_busy() {
        List<?> q = ((FarGenQueueMixin) genThread).openhouse$fg_queue();
        synchronized (q) { if (!q.isEmpty()) return true; }
        synchronized (preparedUndecoratedChunks) { if (!preparedUndecoratedChunks.isEmpty()) return true; }
        synchronized (positionsToCheckIfCanDecorate) { return !positionsToCheckIfCanDecorate.isEmpty(); }
    }
    @Override public boolean openhouse$fg_exists(int x, int z) { try { return chunkLoader.chunkExists(world, x, z); } catch (Throwable t) { return true; } }
    @Override public World openhouse$fg_world() { return world; }

    @Inject(method = "tick", at = @At("TAIL"), require = 0)
    private void openhouse$fg_tick(CallbackInfoReturnable<Boolean> ci) {
        if (!((Object) this instanceof ChunkProviderThreadedClient)) return;
        try { FarGen.tick(this); } catch (Throwable t) { FarGen.off(t); }
    }
}
