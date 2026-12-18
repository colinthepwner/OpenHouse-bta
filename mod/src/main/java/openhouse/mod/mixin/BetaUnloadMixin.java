package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;

@Mixin(Chunk.class)
public abstract class BetaUnloadMixin {
    @WrapOperation(method = "onUnload", at = @At(value = "INVOKE", target = "Ljava/util/Map;values()Ljava/util/Collection;"), require = 0)
    private Collection<Object> openhouse$copy(Map<Object, Object> m, Operation<Collection<Object>> op) { return new ArrayList<>(op.call(m)); }
}
