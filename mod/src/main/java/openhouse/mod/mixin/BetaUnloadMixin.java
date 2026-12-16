package openhouse.mod.mixin;

import net.minecraft.core.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;

@Mixin(Chunk.class)
public abstract class BetaUnloadMixin {
    @Redirect(method = "onUnload", at = @At(value = "INVOKE", target = "Ljava/util/Map;values()Ljava/util/Collection;"), require = 0)
    private Collection<Object> openhouse$copy(Map<Object, Object> m) { return new ArrayList<>(m.values()); }
}
