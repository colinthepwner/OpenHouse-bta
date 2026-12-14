package openhouse.mod.mixin;

import net.minecraft.client.render.ParticleEngine;
import net.minecraft.client.render.particle.Particle;
import openhouse.mod.WorldThread;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ParticleEngine.class, remap = false)
public abstract class WorldThreadSinkMixin {
    @Inject(method = "add", at = @At("HEAD"), cancellable = true)
    private void openhouse$wt(Particle p, CallbackInfo ci) {
        if (!WorldThread.here()) return;
        ParticleEngine self = (ParticleEngine) (Object) this;
        WorldThread.soon(() -> self.add(p));
        ci.cancel();
    }
}
