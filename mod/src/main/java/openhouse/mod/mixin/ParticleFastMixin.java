package openhouse.mod.mixin;

import java.util.List;
import net.minecraft.client.render.ParticleEngine;
import net.minecraft.client.render.particle.Particle;
import openhouse.mod.DirtyFast;
import openhouse.mod.ParticleFast;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ParticleEngine.class, remap = false)
public abstract class ParticleFastMixin {
    @Shadow @Final private List<Particle>[] particles;

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$tick(CallbackInfo ci) {
        if (ParticleFast.OFF || !DirtyFast.main()) return;
        ParticleFast.tick(particles);
        ci.cancel();
    }

    @Inject(method = "add", at = @At("HEAD"), require = 0)
    private void openhouse$add(Particle p, CallbackInfo ci) { ParticleFast.adding(); }
}
