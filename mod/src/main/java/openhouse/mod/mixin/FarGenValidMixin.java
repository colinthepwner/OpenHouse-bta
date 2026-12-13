package openhouse.mod.mixin;

import net.minecraft.client.world.chunk.provider.ChunkProviderThreadedClient;
import net.minecraft.core.world.pos.ChunkPosc;
import openhouse.mod.far.FarGen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ChunkProviderThreadedClient.class, remap = false)
public abstract class FarGenValidMixin {
    @Inject(method = "isChunkValid", at = @At("RETURN"), cancellable = true, require = 0)
    private void openhouse$fg_valid(ChunkPosc p, CallbackInfoReturnable<Boolean> ci) {
        if (!ci.getReturnValueZ() && FarGen.held(p.x(), p.z())) ci.setReturnValue(true);
    }
}
