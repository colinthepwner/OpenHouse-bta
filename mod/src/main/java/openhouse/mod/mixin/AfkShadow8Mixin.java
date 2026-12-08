package openhouse.mod.mixin;

import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import net.minecraft.core.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = EntityRenderer.class, remap = false)
public abstract class AfkShadow8Mixin {
    @Inject(method = "postRender", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$later(TessellatorGeneral t, Entity e, double x, double y, double z, float yaw, float pt, CallbackInfo ci) {
        try { if (openhouse.mod.AfkLate8.waiting(e)) ci.cancel(); } catch (Throwable ignored) { }
    }
}
