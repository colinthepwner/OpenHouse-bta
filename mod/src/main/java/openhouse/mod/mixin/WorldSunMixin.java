package openhouse.mod.mixin;

import net.minecraft.core.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = World.class, remap = false)
public abstract class WorldSunMixin {
    @Inject(method = "getCelestialAngle(F)F", at = @At("RETURN"), cancellable = true, require = 0)
    private void openhouse$hosts(float pt, CallbackInfoReturnable<Float> cir) {
        try { cir.setReturnValue(openhouse.mod.Sun.angle((World) (Object) this, cir.getReturnValue())); } catch (Throwable ignored) { }
    }
}
