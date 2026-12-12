package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Screen;
import openhouse.mod.ScreenGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = Minecraft.class, remap = false)
public abstract class ScreenGuardMixin {
    @WrapOperation(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Screen;updateEvents()V"), require = 0)
    private void openhouse$input(Screen s, Operation<Void> op) {
        try { op.call(s); }
        catch (Throwable t) { if (!ScreenGuard.caught((Minecraft) (Object) this, s, t)) throw t; }
    }

    @WrapOperation(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Screen;tick()V"), require = 0)
    private void openhouse$tick(Screen s, Operation<Void> op) {
        try { op.call(s); }
        catch (Throwable t) { if (!ScreenGuard.caught((Minecraft) (Object) this, s, t)) throw t; }
    }
}
