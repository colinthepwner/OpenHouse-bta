package openhouse.mod.mixin;

import net.minecraft.client.gui.container.ScreenContainerAbstract;
import net.minecraft.client.option.GameSettings;
import openhouse.mod.beta.Keys;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ScreenContainerAbstract.class, remap = false)
public abstract class BetaGuideKeyMixin {
    @Inject(method = "checkKeybind", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$beta_key(int slot, int key, int btn, CallbackInfoReturnable<Boolean> ci) {
        if ((GameSettings.KEY_SHOW_RECIPE.isKeyOrMouse(key, btn) || GameSettings.KEY_SHOW_USAGE.isKeyOrMouse(key, btn)) && !GameSettings.KEY_INVENTORY.isKeyOrMouse(key, btn) && Keys.taken(key)) ci.setReturnValue(false);
    }

    @Inject(method = "keyPressed(CIII)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$beta_key7(char c, int key, int mx, int my, CallbackInfo ci) {
        if (openhouse.gate.Gate.v7() && (GameSettings.KEY_SHOW_RECIPE.isKeyOrMouse(key, -1) || GameSettings.KEY_SHOW_USAGE.isKeyOrMouse(key, -1)) && !GameSettings.KEY_INVENTORY.isKeyOrMouse(key, -1) && Keys.taken(key)) ci.cancel();
    }
}
