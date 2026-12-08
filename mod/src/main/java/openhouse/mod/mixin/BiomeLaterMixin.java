package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import net.minecraft.core.world.biome.data.BiomeRangeLookup;
import openhouse.mod.BiomeLater;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = BiomeRangeLookup.class, remap = false)
public abstract class BiomeLaterMixin {
    @WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Ljava/util/concurrent/ExecutorService;submit(Ljava/lang/Runnable;)Ljava/util/concurrent/Future;"), require = 0)
    private Future<?> openhouse$keep(ExecutorService pool, Runnable job, Operation<Future<?>> op) {
        Future<?> f = op.call(pool, job);
        if (!BiomeLater.OFF) BiomeLater.add(f);
        return f;
    }

    @WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Ljava/util/concurrent/Future;get()Ljava/lang/Object;"), require = 0)
    private Object openhouse$dontWait(Future<?> f, Operation<Object> op) {
        return BiomeLater.OFF ? op.call(f) : null;
    }

    @Inject(method = "getBiome", at = @At("HEAD"), require = 0)
    private void openhouse$ready(double t, double h, double a, double v, CallbackInfoReturnable<?> ci) {
        BiomeLater.ready();
    }
}
