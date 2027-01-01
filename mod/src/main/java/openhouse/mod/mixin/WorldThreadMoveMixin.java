package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.List;
import net.minecraft.core.entity.Entity;
import openhouse.mod.WorldThread;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = Entity.class, remap = false)
public abstract class WorldThreadMoveMixin {
    @SuppressWarnings("rawtypes")
    @ModifyExpressionValue(method = "move", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, target = "Lnet/minecraft/core/world/World;collidingBoundingBoxes:Ljava/util/List;"))
    private List openhouse$wt_boxes(List l) { return WorldThread.here() ? WorldThread.boxes() : l; }
}
