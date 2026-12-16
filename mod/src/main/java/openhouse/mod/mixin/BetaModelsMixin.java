package openhouse.mod.mixin;

import net.minecraft.client.render.block.model.BlockModelDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = BlockModelDispatcher.class, remap = false)
public abstract class BetaModelsMixin extends net.minecraft.client.util.dispatch.Dispatcher<net.minecraft.core.block.Block<?>, net.minecraft.client.render.block.model.BlockModel<?>> {
    @Inject(method = "reload", at = @At("TAIL"), require = 0)
    private void openhouse$beta_models(CallbackInfo ci) {
        try { openhouse.mod.beta.client.BetaModels.add(dispatches); } catch (Throwable t) { System.out.println("[RUBE beta] models: " + t); }
    }
}
