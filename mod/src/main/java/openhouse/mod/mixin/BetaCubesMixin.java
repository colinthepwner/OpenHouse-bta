package openhouse.mod.mixin;

import org.joml.primitives.AABBd;
import java.util.ArrayList;
import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.world.World;
import openhouse.mod.beta.SEntity;
import org.joml.primitives.AABBdc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(value = World.class, remap = false)
public abstract class BetaCubesMixin {
    @Inject(method = "getCubes", at = @At("RETURN"), require = 0)
    private void openhouse$beta_box(Entity e, AABBdc box, CallbackInfoReturnable<List<AABBdc>> cir) {
        if (e instanceof SEntity.Beta && SEntity.bumps(e.getClass())) SEntity.bump((World) (Object) this, e, box, cir.getReturnValue());
    }
    @Inject(method = "getCubes(Lnet/minecraft/core/entity/Entity;Lnet/minecraft/core/util/phys/AABB;)Ljava/util/List;", at = @At("RETURN"), require = 0)
    private void openhouse$beta_box7(Entity e, AABB box, CallbackInfoReturnable<List<AABB>> cir) {
        if (!(e instanceof SEntity.Beta) || !SEntity.bumps(e.getClass())) return;
        List<AABBdc> got = new ArrayList<>();
        SEntity.bump((World) (Object) this, e, new AABBd(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ), got);
        for (AABBdc b : got) cir.getReturnValue().add(AABB.getPermanentBB(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ()));
    }
}
