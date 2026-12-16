package openhouse.mod.mixin;

import net.minecraft.client.render.ParticleEngine;
import net.minecraft.client.render.camera.ICamera;
import net.minecraft.core.world.World;
import openhouse.mod.beta.client.Brush;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ParticleEngine.class, remap = false, priority = 500)
public abstract class BetaDrawParticlesMixin {
    @Inject(method = "tick", at = @At("HEAD"), require = 0)
    private void openhouse$beta_tick(CallbackInfo ci) {
        try { if (Brush.sparks()) Brush.effects().updateEffects(); } catch (Throwable t) { openhouse.mod.beta.Beta.log_once("particles: " + t); }
    }
    @Inject(method = "setWorld", at = @At("TAIL"), require = 0)
    private void openhouse$beta_world(World w, CallbackInfo ci) {
        try { if (Brush.sparks()) Brush.effects().clearEffects(w); } catch (Throwable t) { openhouse.mod.beta.Beta.log_once("particles: " + t); }
    }
    @Inject(method = "renderParticles", at = @At("TAIL"), require = 0)
    private void openhouse$beta_flat(ICamera c, float pt, CallbackInfo ci) { if (Brush.sparks()) Brush.particles(c, pt, false); }
    @Inject(method = "renderLitParticles", at = @At("TAIL"), require = 0)
    private void openhouse$beta_lit(ICamera c, float pt, CallbackInfo ci) { if (Brush.sparks()) Brush.particles(c, pt, true); }
}
