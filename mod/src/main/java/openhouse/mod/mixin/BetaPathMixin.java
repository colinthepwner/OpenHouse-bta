package openhouse.mod.mixin;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.world.pathfinder.Node;
import net.minecraft.core.world.pathfinder.Path;
import openhouse.mod.beta.SEntity;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Path.class, remap = false)
public abstract class BetaPathMixin {
    @Shadow @Final private Node[] nodes;
    @Shadow private int index;

    @Inject(method = "getPos", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$beta(Entity e, CallbackInfoReturnable<Vector3dc> cir) {
        if (!(e instanceof SEntity.Beta)) return;
        double half = (int) (e.bbWidth + 1f) * 0.5;
        Node n = nodes[index];
        cir.setReturnValue(new Vector3d(n.x + half, n.y, n.z + half));
    }
    @Inject(method = "getPos(Lnet/minecraft/core/entity/Entity;)Lnet/minecraft/core/util/phys/Vec3;", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$beta7(Entity e, CallbackInfoReturnable<net.minecraft.core.util.phys.Vec3> cir) {
        if (!(e instanceof SEntity.Beta)) return;
        double half = (int) (e.bbWidth + 1f) * 0.5;
        Node n = nodes[index];
        cir.setReturnValue(openhouse.mod.beta.SVec3.make(n.x + half, n.y, n.z + half));
    }
}
