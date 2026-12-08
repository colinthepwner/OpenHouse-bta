package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = World.class, remap = false)
public abstract class ChunkSettleMpMixin {
    @WrapOperation(method = "setChunkData", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/world/World;markBlocksDirty(IIIIII)V"), require = 0)
    private void openhouse$wider(World w, int x0, int y0, int z0, int x1, int y1, int z1, Operation<Void> op) {
        if (!openhouse.gate.Speed.on("chunksettle")) { op.call(w, x0, y0, z0, x1, y1, z1); return; }
        op.call(w, x0 - 1, y0 - 1, z0 - 1, x1 + 1, y1 + 1, z1 + 1);
    }
}
