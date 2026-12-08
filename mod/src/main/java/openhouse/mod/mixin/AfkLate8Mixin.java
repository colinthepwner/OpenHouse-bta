package openhouse.mod.mixin;

import net.minecraft.client.render.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = WorldRenderer.class, remap = false)
public abstract class AfkLate8Mixin {
    @Inject(method = "renderWorld(FJ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/LightmapHelper;disableLightmapRendering()V", ordinal = 1), require = 0)
    private void openhouse$late(float pt, long until, CallbackInfo ci) { openhouse.mod.AfkLate8.draw(pt); }
}
