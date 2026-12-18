package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.minecraft.core.world.type.WorldTypeGroups$Group", remap = false)
public abstract class DimGapMixin {
    @WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/ints/Int2ObjectMap;get(I)Ljava/lang/Object;"), require = 0)
    private Object openhouse$nth(Int2ObjectMap<?> dims, int n, Operation<Object> op) {
        int[] ids = dims.keySet().toIntArray();
        java.util.Arrays.sort(ids);
        return n >= 0 && n < ids.length ? op.call(dims, ids[n]) : null;
    }
}
