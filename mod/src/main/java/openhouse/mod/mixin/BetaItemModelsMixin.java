package openhouse.mod.mixin;

import net.minecraft.client.render.item.model.ItemModelDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ItemModelDispatcher.class, remap = false)
public abstract class BetaItemModelsMixin {
    @Inject(method = "reload", at = @At("TAIL"), require = 0)
    private void openhouse$beta_items(CallbackInfo ci) {
        try { openhouse.mod.beta.client.BetaItemModels.add((ItemModelDispatcher) (Object) this); } catch (Throwable t) { System.out.println("[RUBE beta] item models: " + t); }
    }
}
