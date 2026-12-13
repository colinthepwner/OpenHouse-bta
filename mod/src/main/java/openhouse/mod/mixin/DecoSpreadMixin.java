package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.world.chunk.provider.ChunkProviderThreadedClient;
import net.minecraft.core.world.chunk.Chunk;
import net.minecraft.core.world.chunk.provider.ChunkProviderThreaded;
import net.minecraft.core.world.pos.ChunkPos;
import openhouse.mod.DecoSpread;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ChunkProviderThreaded.class, remap = false)
public abstract class DecoSpreadMixin {
    @Shadow @Final protected Set<Chunk> positionsToCheckIfCanDecorate;
    @Shadow @Final protected Map<ChunkPos, Chunk> loadedChunks;

    @Inject(method = "tick", at = @At("HEAD"), require = 0)
    private void openhouse$tick(CallbackInfoReturnable<Boolean> ci) { if (sp()) DecoSpread.tick(positionsToCheckIfCanDecorate.size()); }

    @Inject(method = "tick", at = @At("RETURN"), require = 0)
    private void openhouse$ticked(CallbackInfoReturnable<Boolean> ci) { if (sp()) DecoSpread.flush(positionsToCheckIfCanDecorate, loadedChunks); }

    private boolean sp() { return (Object) this instanceof ChunkProviderThreadedClient; }

    @WrapOperation(method = "handleDecoration", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/chunk/provider/ChunkProviderThreaded;decorate(Lnet/minecraft/core/world/chunk/Chunk;)V"), require = 0)
    private void openhouse$deco(ChunkProviderThreaded self, Chunk c, Operation<Void> op) {
        if (!sp()) { op.call(self, c); return; }
        if (!DecoSpread.go(c)) return;
        DecoSpread.start();
        try { op.call(self, c); } finally { DecoSpread.end(); }
    }
}
