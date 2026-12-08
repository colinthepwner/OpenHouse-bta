package openhouse.mod.mixin;

import net.minecraft.core.lang.Language;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Language.class, remap = false)
public abstract class LangGuessFormatMixin {
    @Inject(method = "translateKeyAndFormat", at = @At("RETURN"), cancellable = true, require = 0)
    private void openhouse$guess(String key, Object[] args, CallbackInfoReturnable<String> cir) {
        if (key == null || !key.equals(cir.getReturnValue())) return;
        String g = openhouse.mod.LangGuess.guess(key);
        if (g != null) cir.setReturnValue(g);
    }
}
