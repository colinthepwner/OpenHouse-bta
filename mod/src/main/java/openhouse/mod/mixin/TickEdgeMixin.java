package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.world.World;
import openhouse.mod.TickEdge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = World.class, remap = false)
public abstract class TickEdgeMixin {
    @WrapOperation(method = "updateBlocksAndPlayCaveSounds", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/World;isChunkLoaded(II)Z"), require = 0)
    private boolean openhouse$edge(World w, int x, int z, Operation<Boolean> op) {
        if (!op.call(w, x, z)) return false;
        try { return TickEdge.ok(w, x, z); } catch (Throwable t) { return true; }
    }
}
