package openhouse.mod.mixin;

import net.minecraft.client.gui.toasts.GuiElementToastsHud;
import net.minecraft.client.gui.toasts.IToastable;
import openhouse.mod.WorldThread;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GuiElementToastsHud.class, remap = false)
public abstract class WorldThreadSinkToastMixin {
    @Inject(method = "addToast", at = @At("HEAD"), cancellable = true)
    private void openhouse$wt(IToastable t, CallbackInfo ci) {
        if (!WorldThread.here()) return;
        GuiElementToastsHud self = (GuiElementToastsHud) (Object) this;
        WorldThread.soon(() -> self.addToast(t));
        ci.cancel();
    }
}
