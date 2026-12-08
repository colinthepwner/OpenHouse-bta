package openhouse.mod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.minecraft.core.lang.Language$Default", remap = false)
public abstract class LangGuessMixin {
    @Inject(method = "translateKey", at = @At("RETURN"), cancellable = true, require = 0)
    private void openhouse$guess(String key, CallbackInfoReturnable<String> cir) {
        if (key == null || !key.equals(cir.getReturnValue())) return;
        String g = openhouse.mod.LangGuess.guess(key);
        if (g != null) cir.setReturnValue(g);
    }
}
