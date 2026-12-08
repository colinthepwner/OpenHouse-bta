package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.render.DirtyChunkRendererSorter;
import net.minecraft.client.render.RenderGlobal;
import net.minecraft.client.render.camera.ICamera;
import net.minecraft.client.render.terrain.ChunkRenderer;
import openhouse.mod.DirtyFast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = RenderGlobal.class, remap = false)
public abstract class DirtyFastMixin {
    @Inject(method = "updateDirtyChunks", at = @At("HEAD"), require = 0)
    private void openhouse$frame(ICamera camera, CallbackInfoReturnable<Boolean> cir) {
        if (DirtyFast.main()) DirtyFast.begin(camera);
    }

    @Inject(method = "updateDirtyChunks", at = @At("RETURN"), require = 0)
    private void openhouse$done(ICamera camera, CallbackInfoReturnable<Boolean> cir) {
        DirtyFast.end();
    }

    @WrapOperation(method = "updateDirtyChunks", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/terrain/ChunkRenderer;distanceToCameraSquared(Lnet/minecraft/client/render/camera/ICamera;)F"), require = 0)
    private float openhouse$dist(ChunkRenderer cr, ICamera camera, Operation<Float> op) {
        if (DirtyFast.OFF || camera != DirtyFast.camera) return op.call(cr, camera);
        return dist(cr, camera, op);
    }

    @WrapOperation(method = "updateDirtyChunks", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/terrain/ChunkRenderer;rebuild(Z)Z"), require = 0)
    private boolean openhouse$built(ChunkRenderer cr, boolean force, Operation<Boolean> op) {
        boolean ok = op.call(cr, force);
        if (ok) DirtyFast.built++;
        return ok;
    }

    @WrapOperation(method = "updateDirtyChunks", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/DirtyChunkRendererSorter;compare(Lnet/minecraft/client/render/terrain/ChunkRenderer;Lnet/minecraft/client/render/terrain/ChunkRenderer;)I"), require = 0)
    private int openhouse$compare(DirtyChunkRendererSorter s, ChunkRenderer a, ChunkRenderer b, Operation<Integer> op) {
        if (DirtyFast.OFF || s.getClass() != DirtyChunkRendererSorter.class || !(DirtyFast.camera instanceof ICamera)) return op.call(s, a, b);
        if (DirtyFast.CHECK) {
            int mine = mine(a, b), theirs = op.call(s, a, b);
            DirtyFast.checked++;
            if (mine != theirs) DirtyFast.wrong++;
            return theirs;
        }
        return mine(a, b);
    }

    private static int mine(ChunkRenderer a, ChunkRenderer b) {

        if (a == b) return 0;
        if (a.visible && !b.visible) return 1;
        if (b.visible && !a.visible) return -1;
        ICamera cam = (ICamera) DirtyFast.camera;
        double da = dist(a, cam, null), db = dist(b, cam, null);
        if (da < db) return 1;
        if (da > db) return -1;
        return a.id >= b.id ? -1 : 1;
    }

    private static float dist(ChunkRenderer cr, ICamera cam, Operation<Float> op) {
        DirtyFast.Cached c = (DirtyFast.Cached) cr;
        if (c.openhouse$frame() == DirtyFast.frame) return c.openhouse$dist();
        float d = op != null ? op.call(cr, cam) : cr.distanceToCameraSquared(cam);
        c.openhouse$dist(d);
        c.openhouse$frame(DirtyFast.frame);
        return d;
    }
}
