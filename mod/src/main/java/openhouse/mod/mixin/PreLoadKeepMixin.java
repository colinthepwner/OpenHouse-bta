package openhouse.mod.mixin;

import net.minecraft.client.world.chunk.provider.ChunkProviderThreadedClient;
import net.minecraft.core.world.pos.ChunkPosc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ChunkProviderThreadedClient.class, remap = false)
public abstract class PreLoadKeepMixin {
    @Inject(method = "isChunkValid", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$keep(ChunkPosc p, CallbackInfoReturnable<Boolean> cir) {
        try { if (openhouse.mod.PreLoad.keep(p.x(), p.z())) cir.setReturnValue(true); } catch (Throwable ignored) { }
    }
}
