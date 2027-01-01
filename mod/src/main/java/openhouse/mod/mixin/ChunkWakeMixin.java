package openhouse.mod.mixin;

import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.world.pos.ChunkPos;
import net.minecraft.core.world.chunk.provider.ChunkProviderThreaded;
import net.minecraft.core.world.pos.ChunkPosc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ChunkProviderThreaded.ChunkGenThread.class, remap = false)
public abstract class ChunkWakeMixin {
    @Shadow @Final private AtomicBoolean sleeping;
    @Shadow @Final private ArrayList<ChunkPos> chunkQueueSet;

    @Inject(method = "queueChunk", at = @At("RETURN"), require = 0)
    private void openhouse$wake(ChunkPosc p, CallbackInfo ci) {
        if (!sleeping.get()) return;
        Thread t = (Thread) (Object) this;
        if (t.getState() != Thread.State.TIMED_WAITING) return;
        boolean any;
        synchronized (chunkQueueSet) { any = !chunkQueueSet.isEmpty(); }
        if (any) t.interrupt();
    }
}
