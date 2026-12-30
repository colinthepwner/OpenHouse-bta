package openhouse.mod.mixin;

import net.minecraft.client.render.window.GameWindowGLFW;
import openhouse.mod.JoyEarly;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GameWindowGLFW.class, remap = false)
public abstract class JoyEarlyFreeMixin {
    @Inject(method = "free", at = @At("HEAD"), require = 0)
    private void openhouse$joy_done(CallbackInfo ci) { JoyEarly.finish(); }
}
