package openhouse.mod.mixin;

import net.minecraft.core.lang.I18n;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = I18n.class, remap = false)
public abstract class BetaLangMixin {
    @Inject(method = "reload", at = @At("TAIL"), require = 0)
    private void openhouse$beta_names(String lang, CallbackInfo ci) {
        try { openhouse.mod.beta.ml.ModLoader.names_back((I18n) (Object) this); } catch (Throwable ignored) { }

        try { Class.forName("openhouse.v8.Lang7").getMethod("again", I18n.class).invoke(null, this); } catch (ReflectiveOperationException | LinkageError ignored) { }
    }
}
