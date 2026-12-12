package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Screen;
import net.minecraft.client.render.WorldRenderer;
import openhouse.mod.ScreenGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = WorldRenderer.class, remap = false)
public abstract class ScreenGuardDrawMixin {
    @WrapOperation(method = "updateCameraAndRender", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Screen;render(IIF)V"), require = 0)
    private void openhouse$draw(Screen s, int mx, int my, float pt, Operation<Void> op) {
        try { op.call(s, mx, my, pt); }
        catch (Throwable t) { if (!ScreenGuard.caught(((WorldRenderer) (Object) this).mc, s, t)) throw t; }
    }
}
