package openhouse.mod.mixin.server;

import net.minecraft.server.world.WorldManager;
import net.minecraft.server.world.WorldServer;
import openhouse.mod.server.FxShare;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = WorldManager.class, remap = false)
public abstract class FxForwardMixin {
    @Shadow @Final private WorldServer worldServer;

    @Inject(method = "addParticle(Ljava/lang/String;DDDDDDIDZ)V", at = @At("HEAD"), require = 0)
    private void openhouse$fx_far(String name, double x, double y, double z, double vx, double vy, double vz, int data, double dist, boolean sent, CallbackInfo ci) {
        if (!sent) try { FxShare.spawned(worldServer, name, x, y, z, vx, vy, vz, data, dist); } catch (Throwable ignored) { }
    }

    @Inject(method = "addParticle(Ljava/lang/String;DDDDDDIZ)V", at = @At("HEAD"), require = 0)
    private void openhouse$fx(String name, double x, double y, double z, double vx, double vy, double vz, int data, boolean sent, CallbackInfo ci) {
        if (!sent) try { FxShare.spawned(worldServer, name, x, y, z, vx, vy, vz, data, 16); } catch (Throwable ignored) { }
    }

    @Inject(method = "addParticle(Ljava/lang/String;DDDDDDD)V", at = @At("HEAD"), require = 0)
    private void openhouse$fx71_far(String name, double x, double y, double z, double vx, double vy, double vz, double dist, CallbackInfo ci) {
        try { FxShare.spawned(worldServer, name, x, y, z, vx, vy, vz, 0, dist); } catch (Throwable ignored) { }
    }

    @Inject(method = "addParticle(Ljava/lang/String;DDDDDD)V", at = @At("HEAD"), require = 0)
    private void openhouse$fx71(String name, double x, double y, double z, double vx, double vy, double vz, CallbackInfo ci) {
        try { FxShare.spawned(worldServer, name, x, y, z, vx, vy, vz, 0, 16); } catch (Throwable ignored) { }
    }
}
