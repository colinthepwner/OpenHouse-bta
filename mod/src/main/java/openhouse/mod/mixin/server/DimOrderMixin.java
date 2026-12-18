package openhouse.mod.mixin.server;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectCollection;
import net.minecraft.core.world.Dimension;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = MinecraftServer.class, remap = false)
public abstract class DimOrderMixin {
    @WrapOperation(method = "initWorld", at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/ints/Int2ObjectMap;values()Lit/unimi/dsi/fastutil/objects/ObjectCollection;", ordinal = 0), require = 0)

    private ObjectCollection<Dimension> openhouse$overworld_first(Int2ObjectMap<Dimension> m, Operation<ObjectCollection<Dimension>> op) {
        ObjectCollection<Dimension> v = op.call(m);
        for (Object o : v) if (!(o instanceof Dimension)) return v;
        ObjectArrayList<Dimension> l = new ObjectArrayList<>(v);
        l.sort((a, b) -> a.id == 0 ? (b.id == 0 ? 0 : -1) : b.id == 0 ? 1 : Integer.compare(a.id, b.id));
        return l;
    }
}
