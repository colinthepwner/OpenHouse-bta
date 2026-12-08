package openhouse.mod.mixin;

import net.minecraft.client.render.entity.MobRenderer;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import net.minecraft.core.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MobRenderer.class, remap = false)
public abstract class AfkHold8Mixin {
    @Inject(method = "render(Lnet/minecraft/client/render/tessellator/TessellatorGeneral;Lnet/minecraft/core/entity/Mob;DDDFF)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$later(TessellatorGeneral t, Mob m, double x, double y, double z, float yaw, float pt, CallbackInfo ci) {
        try { if (openhouse.mod.AfkLate8.hold(m)) ci.cancel(); } catch (Throwable ignored) { }
    }
}
