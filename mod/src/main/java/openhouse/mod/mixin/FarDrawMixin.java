package openhouse.mod.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.render.WorldRenderer;
import openhouse.mod.far.Far;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = WorldRenderer.class, remap = false)
public abstract class FarDrawMixin {
    @Inject(method = "renderWorld", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/FogManager;setupFog(IFFLnet/minecraft/client/render/FogManager$FogState;)Lnet/minecraft/client/render/FogManager$FogState;", ordinal = 0, shift = At.Shift.AFTER), require = 0)
    private void openhouse$far(float pt, long until, CallbackInfo ci) { Far.frame(Minecraft.getMinecraft(), pt); }

    @Inject(method = "renderWorld", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/RenderGlobal;renderEntities(Lnet/minecraft/client/render/camera/ICamera;F)V", ordinal = 0), require = 0)
    private void openhouse$far_hand(float pt, long until, CallbackInfo ci) { Far.hand(); }
}
