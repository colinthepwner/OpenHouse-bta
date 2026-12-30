package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.input.InputHandler;
import openhouse.mod.JoyEarly;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = InputHandler.class, remap = false)
public abstract class JoyEarlyMixin {
    @WrapOperation(method = {"initGLFW", "poll"}, at = @At(value = "INVOKE", target = "Lorg/lwjgl/glfw/GLFW;glfwJoystickPresent(I)Z"), require = 0)
    private static boolean openhouse$joy(int jid, Operation<Boolean> op) { return !JoyEarly.hold() && op.call(jid); }
}
