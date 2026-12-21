package openhouse.mod.mixin;

import net.minecraft.client.render.WorldRenderer;
import openhouse.mod.MeshBudget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = WorldRenderer.class, remap = false)
public abstract class MeshBudgetFrameMixin {
    @Inject(method = "renderWorld", at = @At("HEAD"), require = 0)
    private void openhouse$frame(float pt, long until, CallbackInfo ci) { MeshBudget.frame(); openhouse.mod.Gl7Frame.frame(); }
}
