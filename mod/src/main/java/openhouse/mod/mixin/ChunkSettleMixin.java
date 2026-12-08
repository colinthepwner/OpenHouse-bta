package openhouse.mod.mixin;

import net.minecraft.core.world.World;
import net.minecraft.core.world.chunk.Chunk;
import net.minecraft.core.world.chunk.provider.ChunkProviderThreaded;
import openhouse.mod.ChunkSettle;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ChunkProviderThreaded.class, remap = false)
public abstract class ChunkSettleMixin {
    @Shadow @Final protected World world;

    @Inject(method = "decorate", at = @At("HEAD"), require = 0)
    private void openhouse$decorating(Chunk c, CallbackInfo ci) {
        ChunkSettle.was_bare = !c.isTerrainPopulated;
    }
    @Inject(method = "decorate", at = @At("TAIL"), require = 0)
    private void openhouse$decorated(Chunk c, CallbackInfo ci) {
        if (ChunkSettle.was_bare) ChunkSettle.decorated(world, c.pos.x, c.pos.z);
    }
    @Inject(method = "addChunk", at = @At("TAIL"), require = 0)
    private void openhouse$added(Chunk c, CallbackInfo ci) {
        ChunkSettle.added(world, c.pos.x, c.pos.z);
    }
}
