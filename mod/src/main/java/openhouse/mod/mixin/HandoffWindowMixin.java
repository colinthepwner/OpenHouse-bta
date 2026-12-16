package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.render.window.GameWindowGLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GameWindowGLFW.class, remap = false)
public abstract class HandoffWindowMixin {
    @WrapOperation(method = { "init", "updateWindowState" }, at = @At(value = "INVOKE", target = "Lorg/lwjgl/glfw/GLFW;glfwShowWindow(J)V"), require = 0)
    private void openhouse$held(long w, Operation<Void> op) {
        if (openhouse.mod.Handoff.hold(w)) return;
        op.call(w);
    }

    @Inject(method = "updateWindowState", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$later(CallbackInfo ci) { if (openhouse.mod.Handoff.waiting()) ci.cancel(); }

    @Inject(method = "init", at = @At("HEAD"), require = 0)
    private void openhouse$off(CallbackInfo ci) { openhouse.mod.Handoff.lwjgl2_hold(this); }

    @Inject(method = "init", at = @At("RETURN"), require = 0)
    private void openhouse$still_off(CallbackInfo ci) { openhouse.mod.Handoff.lwjgl2_check(this); }
}
