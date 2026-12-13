package openhouse.mod.mixin;

import net.minecraft.client.world.chunk.provider.ChunkProviderThreadedClient;
import net.minecraft.core.world.chunk.Chunk;
import net.minecraft.core.world.chunk.provider.ChunkProviderThreaded;
import net.minecraft.core.world.pos.ChunkPosc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ChunkProviderThreaded.class, remap = false)
public abstract class LoadedFastMixin {
    @Shadow private Chunk lastQueriedChunk;

    @Unique private final Chunk[] openhouse$lf = new Chunk[1024];
    @Unique private final Thread openhouse$lf_main = Thread.currentThread();

    @Inject(method = "isChunkLoaded", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$lf_hit(ChunkPosc p, CallbackInfoReturnable<Boolean> ci) {
        if (Thread.currentThread() != openhouse$lf_main || !((Object) this instanceof ChunkProviderThreadedClient)) return;
        int x = p.x(), z = p.z();
        Chunk c = openhouse$lf[(x * 31 + z) & 1023];
        if (c != null && c.isLoaded && c.isAtLocation(x, z)) ci.setReturnValue(true);
    }

    @Inject(method = "isChunkLoaded", at = @At("RETURN"), require = 0)
    private void openhouse$lf_keep(ChunkPosc p, CallbackInfoReturnable<Boolean> ci) {
        if (!ci.getReturnValueZ() || Thread.currentThread() != openhouse$lf_main) return;
        Chunk c = lastQueriedChunk;
        if (c != null && c.isLoaded && c.isAtLocation(p.x(), p.z())) openhouse$lf[(p.x() * 31 + p.z()) & 1023] = c;
    }
}
