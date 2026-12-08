package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import net.minecraft.core.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = World.class, remap = false)
public abstract class PlayerListOnceMixin {
    @WrapOperation(method = "entityJoinedWorld", at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z"), require = 0)
    private boolean openhouse$once(List<Object> l, Object o, Operation<Boolean> op) {

        if (o instanceof net.minecraft.core.entity.player.Player && l.contains(o)) return false;
        return op.call(l, o);
    }
}
