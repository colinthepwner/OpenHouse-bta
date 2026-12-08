package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.render.camera.ICamera;
import net.minecraft.client.render.terrain.ChunkRenderer;
import openhouse.mod.DirtyFast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ChunkRenderer.class, remap = false)
public abstract class DirtyFastChunkMixin implements DirtyFast.Cached {
    @Unique private float openhouse$d;
    @Unique private int openhouse$f;
    @Override public float openhouse$dist() { return openhouse$d; }
    @Override public void openhouse$dist(float d) { openhouse$d = d; }
    @Override public int openhouse$frame() { return openhouse$f; }
    @Override public void openhouse$frame(int f) { openhouse$f = f; }

    @WrapOperation(method = "distanceToCameraSquared", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/camera/ICamera;getX(F)D"), require = 0)
    private double openhouse$x(ICamera c, float pt, Operation<Double> op) { return openhouse$cam(c, pt, op, 0); }
    @WrapOperation(method = "distanceToCameraSquared", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/camera/ICamera;getY(F)D"), require = 0)
    private double openhouse$y(ICamera c, float pt, Operation<Double> op) { return openhouse$cam(c, pt, op, 1); }
    @WrapOperation(method = "distanceToCameraSquared", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/camera/ICamera;getZ(F)D"), require = 0)
    private double openhouse$z(ICamera c, float pt, Operation<Double> op) { return openhouse$cam(c, pt, op, 2); }

    @Unique
    private static double openhouse$cam(ICamera c, float pt, Operation<Double> op, int axis) {
        if (DirtyFast.OFF || !DirtyFast.inside || c != DirtyFast.camera || pt != 1.0F || !DirtyFast.main()) return op.call(c, pt);
        if (DirtyFast.cam_frame != DirtyFast.frame) {
            DirtyFast.cx = c.getX(1.0F); DirtyFast.cy = c.getY(1.0F); DirtyFast.cz = c.getZ(1.0F);
            DirtyFast.cam_frame = DirtyFast.frame;
        }
        double v = axis == 0 ? DirtyFast.cx : axis == 1 ? DirtyFast.cy : DirtyFast.cz;
        if (DirtyFast.CHECK) {
            DirtyFast.cam_checked++;
            if (Double.doubleToLongBits(op.call(c, pt)) != Double.doubleToLongBits(v)) DirtyFast.cam_wrong++;
        }
        return v;
    }
}
