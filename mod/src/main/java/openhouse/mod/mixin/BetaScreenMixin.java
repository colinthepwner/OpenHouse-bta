package openhouse.mod.mixin;

import net.minecraft.client.gui.Screen;
import openhouse.mod.beta.client.Views;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Screen.class, remap = false)
public abstract class BetaScreenMixin {
    @Inject(method = "render", at = @At("TAIL"), require = 0)
    private void openhouse$beta_buttons(int mx, int my, float pt, CallbackInfo ci) {
        if (openhouse.mod.beta.ml.ModLoader.any()) Views.drawn((Screen) (Object) this, mx, my);
    }
    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$beta_click(int mx, int my, int btn, CallbackInfo ci) {
        if (openhouse.mod.beta.ml.ModLoader.any() && Views.clicked((Screen) (Object) this, mx, my, btn)) ci.cancel();
    }
}
