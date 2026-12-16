package openhouse.mod.mixin;

import net.minecraft.core.data.registry.Registries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Registries.class, remap = false)
public abstract class BetaRecipesMixin {
    @Inject(method = "<init>", at = @At("TAIL"), require = 0)
    private void openhouse$beta_recipes(CallbackInfo ci) {
        try { openhouse.mod.beta.ml.ModLoader.flush_recipes(); } catch (Throwable t) { System.out.println("[RUBE beta] recipes: " + t); }
    }
}
