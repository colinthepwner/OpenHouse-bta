package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.world.World;
import openhouse.mod.WorldThread;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = World.class, remap = false)
public abstract class WorldThreadMobMixin {

    @WrapOperation(method = {"updateEntities", "updateEntityWithOptionalForce"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/World;updateEntity(Lnet/minecraft/core/entity/Entity;)V"))
    private void openhouse$wt_skip(World w, Entity e, Operation<Void> op) { if (!WorldThread.skip(e)) op.call(w, e); }

    @Inject(method = "updateEntityWithOptionalForce", at = @At("HEAD"))
    private void openhouse$wt_in(Entity e, boolean force, CallbackInfo ci) { WorldThread.enter(e); }
    @Inject(method = "updateEntityWithOptionalForce", at = @At("RETURN"))
    private void openhouse$wt_out(Entity e, boolean force, CallbackInfo ci) { WorldThread.leave(e); }

    @WrapOperation(method = "updateTileEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/block/entity/TileEntity;tick()V"))
    private void openhouse$wt_te(TileEntity te, Operation<Void> op) { WorldThread.enter(te); op.call(te); WorldThread.leave(te); }

    @ModifyExpressionValue(method = "*", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, target = "Lnet/minecraft/core/world/World;entityBuffer:Ljava/util/List;"))
    private List<Entity> openhouse$wt_buf(List<Entity> l) { return WorldThread.here() ? WorldThread.buf() : l; }
    @SuppressWarnings({"unchecked", "rawtypes"})
    @ModifyExpressionValue(method = "*", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, target = "Lnet/minecraft/core/world/World;collidingBoundingBoxes:Ljava/util/List;"))
    private List openhouse$wt_boxes(List l) { return WorldThread.here() ? WorldThread.boxes() : l; }
}
