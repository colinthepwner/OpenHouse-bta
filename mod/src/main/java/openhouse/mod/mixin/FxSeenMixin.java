package openhouse.mod.mixin;

import net.minecraft.client.render.RenderGlobal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = RenderGlobal.class, remap = false)
public abstract class FxSeenMixin {
    @Inject(method = "addParticle(Ljava/lang/String;DDDDDDIDZ)V", at = @At("HEAD"), require = 0)
    private void openhouse$seen_far(String name, double x, double y, double z, double vx, double vy, double vz, int data, double dist, boolean sent, CallbackInfo ci) {
        openhouse.mod.Fx.seen(name, x, y, z);
    }

    @Inject(method = "addParticle(Ljava/lang/String;DDDDDDIZ)V", at = @At("HEAD"), require = 0)
    private void openhouse$seen(String name, double x, double y, double z, double vx, double vy, double vz, int data, boolean sent, CallbackInfo ci) {
        openhouse.mod.Fx.seen(name, x, y, z);
    }

    @Inject(method = "addParticle(Ljava/lang/String;DDDDDDD)V", at = @At("HEAD"), require = 0)
    private void openhouse$seen71_far(String name, double x, double y, double z, double vx, double vy, double vz, double dist, CallbackInfo ci) {
        openhouse.mod.Fx.seen(name, x, y, z);
    }

    @Inject(method = "addParticle(Ljava/lang/String;DDDDDD)V", at = @At("HEAD"), require = 0)
    private void openhouse$seen71(String name, double x, double y, double z, double vx, double vy, double vz, CallbackInfo ci) {
        openhouse.mod.Fx.seen(name, x, y, z);
    }
}
