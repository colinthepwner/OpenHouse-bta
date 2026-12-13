package openhouse.mod.mixin;

import java.util.List;
import net.minecraft.core.world.chunk.provider.ChunkProviderThreaded;
import net.minecraft.core.world.pos.ChunkPos;
import net.minecraft.core.world.pos.ChunkPosc;
import openhouse.mod.TickEdge;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ChunkProviderThreaded.class, remap = false)
public abstract class TickEdgeValidMixin implements TickEdge.Valid {
    @Shadow protected abstract boolean isChunkValid(ChunkPosc p);
    @Shadow @Final protected ChunkProviderThreaded.ChunkGenThread genThread;
    @Override public boolean openhouse$valid(ChunkPos p) { return isChunkValid(p); }
    @Override public boolean openhouse$idle() {
        List<?> q = ((TickEdgeQueueMixin) genThread).openhouse$queue();
        synchronized (q) { return q.isEmpty(); }
    }

    @Inject(method = "tick", at = @At("HEAD"), require = 0)
    private void openhouse$tick(CallbackInfoReturnable<Boolean> ci) { if ((Object) this instanceof net.minecraft.client.world.chunk.provider.ChunkProviderThreadedClient) TickEdge.tick(); }
}
