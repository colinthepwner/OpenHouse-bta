package openhouse.mod.mixin;

import net.minecraft.client.render.block.color.BlockColorDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = BlockColorDispatcher.class, remap = false)
public abstract class BetaDrawColorsMixin {
    @Inject(method = "reload", at = @At("TAIL"), require = 0)
    private void openhouse$beta_colors(CallbackInfo ci) {
        try { openhouse.mod.beta.client.BetaModels.colors((BlockColorDispatcher) (Object) this); } catch (Throwable t) { System.out.println("[RUBE beta] colours: " + t); }
    }
}
