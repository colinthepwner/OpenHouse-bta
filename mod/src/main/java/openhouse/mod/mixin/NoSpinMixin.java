package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.render.RenderGlobal;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.camera.ICamera;
import openhouse.mod.DirtyFast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = WorldRenderer.class, remap = false)
public abstract class NoSpinMixin {
    private static boolean openhouse$nowhere;

    @Inject(method = "renderWorld", at = @At("HEAD"), require = 0)
    private void openhouse$frame(float pt, long until, CallbackInfo ci) {
        openhouse$nowhere = false;
    }

    @WrapOperation(method = "renderWorld", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/RenderGlobal;updateDirtyChunks(Lnet/minecraft/client/render/camera/ICamera;)Z"), require = 0)
    private boolean openhouse$once(RenderGlobal rg, ICamera cam, Operation<Boolean> op) {
        if (!DirtyFast.NOSPIN) return op.call(rg, cam);
        if (openhouse$nowhere) { DirtyFast.spins_cut++; return true; }
        int before = DirtyFast.built;
        boolean done = op.call(rg, cam);
        openhouse$nowhere = DirtyFast.built == before;
        return done;
    }
}
