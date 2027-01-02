package openhouse.mod.mixin.server;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.entity.EntityTrackerEntryImpl;
import openhouse.mod.Drops;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = EntityTrackerEntryImpl.class, remap = false)
public abstract class GoneDataMixin {
    @ModifyExpressionValue(method = "tick(Ljava/util/List;)V", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, target = "Lnet/minecraft/core/entity/Entity;additionalDataChanged:Z"), require = 0)
    private boolean openhouse$changed(boolean v) { return v && !Drops.gone(((EntityTrackerEntryImpl) (Object) this).trackedEntity); }

    @ModifyExpressionValue(method = "updatePlayerEntity", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, target = "Lnet/minecraft/core/entity/Entity;sendAdditionalData:Z"), require = 0)
    private boolean openhouse$first(boolean v) { return v && !Drops.gone(((EntityTrackerEntryImpl) (Object) this).trackedEntity); }
}
