package openhouse.mod.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Screen;
import openhouse.mod.WorldThread;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Minecraft.class, remap = false)
public abstract class WorldThreadSinkScreenMixin {
    @Inject(method = "displayScreen", at = @At("HEAD"), cancellable = true)
    private void openhouse$wt(Screen s, CallbackInfo ci) {
        if (!WorldThread.here()) return;
        Minecraft self = (Minecraft) (Object) this;
        WorldThread.soon(() -> self.displayScreen(s));
        ci.cancel();
    }
}
