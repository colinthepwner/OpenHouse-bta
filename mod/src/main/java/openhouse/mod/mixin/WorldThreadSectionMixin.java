package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.world.World;
import net.minecraft.core.world.chunk.Chunk;
import net.minecraft.core.world.chunk.ChunkSection;
import openhouse.mod.WorldThread;
import org.joml.primitives.AABBdc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = Chunk.class, remap = false)
public abstract class WorldThreadSectionMixin {
    @Shadow @Final public World world;

    private boolean openhouse$wt_w() { return WorldThread.locks(world); }
    private boolean openhouse$wt_r() { return !WorldThread.here() && WorldThread.locks(world); }

    @WrapOperation(method = "addEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/chunk/ChunkSection;addEntity(Lnet/minecraft/core/entity/Entity;)V"))
    private void openhouse$wt_add(ChunkSection s, Entity e, Operation<Void> op) {
        if (!openhouse$wt_w()) { op.call(s, e); return; }
        WorldThread.ents.lock(); try { op.call(s, e); } finally { WorldThread.ents.unlock(); }
    }
    @WrapOperation(method = "removeEntityAtIndex", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/chunk/ChunkSection;removeEntity(Lnet/minecraft/core/entity/Entity;)V"))
    private void openhouse$wt_rem(ChunkSection s, Entity e, Operation<Void> op) {
        if (!openhouse$wt_w()) { op.call(s, e); return; }
        WorldThread.ents.lock(); try { op.call(s, e); } finally { WorldThread.ents.unlock(); }
    }

    @WrapOperation(method = "getEntitiesWithin(Lnet/minecraft/core/entity/Entity;Lorg/joml/primitives/AABBdc;Ljava/util/List;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/chunk/ChunkSection;getEntitiesWithin(Lnet/minecraft/core/entity/Entity;Lorg/joml/primitives/AABBdc;Ljava/util/List;)V"))
    private void openhouse$wt_q0(ChunkSection s, Entity ex, AABBdc bb, List<Entity> out, Operation<Void> op) {
        if (!openhouse$wt_r()) { op.call(s, ex, bb, out); return; }
        WorldThread.ents.lock(); try { op.call(s, ex, bb, out); } finally { WorldThread.ents.unlock(); }
    }
    @WrapOperation(method = "getCollidableEntitiesWithin", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/chunk/ChunkSection;getCollidableEntitiesWithin(Lorg/joml/primitives/AABBdc;Ljava/util/List;)V"))
    private void openhouse$wt_q1(ChunkSection s, AABBdc bb, List<Entity> out, Operation<Void> op) {
        if (!openhouse$wt_r()) { op.call(s, bb, out); return; }
        WorldThread.ents.lock(); try { op.call(s, bb, out); } finally { WorldThread.ents.unlock(); }
    }
    @WrapOperation(method = "getEntitiesWithin(Ljava/lang/Class;Lorg/joml/primitives/AABBdc;Ljava/util/List;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/chunk/ChunkSection;getEntitiesWithin(Ljava/lang/Class;Lorg/joml/primitives/AABBdc;Ljava/util/List;)V"))
    private void openhouse$wt_q2(ChunkSection s, Class<?> c, AABBdc bb, List<?> out, Operation<Void> op) {
        if (!openhouse$wt_r()) { op.call(s, c, bb, out); return; }
        WorldThread.ents.lock(); try { op.call(s, c, bb, out); } finally { WorldThread.ents.unlock(); }
    }
    @WrapOperation(method = "getEntitiesWithinRadius", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/chunk/ChunkSection;getEntitiesWithinRadius(Ljava/lang/Class;DDDDLjava/util/List;)V"))
    private void openhouse$wt_q3(ChunkSection s, Class<?> c, double x, double y, double z, double r, List<?> out, Operation<Void> op) {
        if (!openhouse$wt_r()) { op.call(s, c, x, y, z, r, out); return; }
        WorldThread.ents.lock(); try { op.call(s, c, x, y, z, r, out); } finally { WorldThread.ents.unlock(); }
    }
}
