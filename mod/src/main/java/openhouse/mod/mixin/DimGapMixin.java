package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Map;
import net.minecraft.core.world.Dimension;
import net.minecraft.core.world.type.WorldType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.minecraft.core.world.type.WorldTypeGroups$Group", remap = false)
public abstract class DimGapMixin {
    @WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Ljava/util/Objects;requireNonNull(Ljava/lang/Object;)Ljava/lang/Object;"), require = 0)
    private Object openhouse$hole(Object dim, Operation<Object> op) { return dim; }

    @WrapOperation(method = "<init>", at = @At(value = "FIELD", target = "Lnet/minecraft/core/world/Dimension;defaultWorldType:Lnet/minecraft/core/world/type/WorldType;"), require = 0)
    private WorldType openhouse$hole_type(Dimension dim, Operation<WorldType> op) { return dim == null ? null : op.call(dim); }

    @WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"), require = 0)
    private Object openhouse$fill(Map<Object, Object> types, Object dim, Object type, Operation<Object> op) {
        for (Dimension d : Dimension.getDimensionList().values()) if (d != null && d.defaultWorldType != null) types.putIfAbsent(d, d.defaultWorldType);
        return dim == null || type == null ? null : op.call(types, dim, type);
    }

    @WrapOperation(method = "get", at = @At(value = "INVOKE", target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;"), require = 0)
    private Object openhouse$late(Map<Object, Object> types, Object dim, Operation<Object> op) {
        Object t = op.call(types, dim);
        return t != null || !(dim instanceof Dimension) ? t : ((Dimension) dim).defaultWorldType;
    }
}
