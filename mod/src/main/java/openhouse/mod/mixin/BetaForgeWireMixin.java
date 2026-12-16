package openhouse.mod.mixin;

import net.minecraft.core.block.Block;
import net.minecraft.core.block.BlockLogicWireRedstone;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.world.WorldSource;
import net.minecraft.core.world.pos.TilePos;
import openhouse.mod.beta.Beta;
import openhouse.mod.beta.forge.IConnectRedstone;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = BlockLogicWireRedstone.class, remap = false)
public abstract class BetaForgeWireMixin {
    @Inject(method = "shouldConnectTo(Lnet/minecraft/core/world/WorldSource;Lnet/minecraft/core/world/pos/TilePos;Lnet/minecraft/core/util/helper/Side;)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private static void openhouse$beta_wire(WorldSource w, TilePos at, Side side, CallbackInfoReturnable<Boolean> ci) {
        Block<?> b = w.getBlockType(at);
        if (b == null || !(b.getLogic() instanceof IConnectRedstone)) return;

        int dir = side == Side.SOUTH ? 0 : side == Side.WEST ? 1 : side == Side.NORTH ? 2 : side == Side.EAST ? 3 : -1;
        try { ci.setReturnValue(((IConnectRedstone) b.getLogic()).canConnectRedstone(w, at.x, at.y, at.z, dir)); }
        catch (Throwable t) { Beta.log_once("wire beside " + b.getLogic().getClass().getName() + ": " + t); }
    }

    @Inject(method = "shouldConnectTo(Lnet/minecraft/core/world/WorldSource;IIII)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private static void openhouse$beta_wire7(WorldSource w, int x, int y, int z, int d, CallbackInfoReturnable<Boolean> ci) {
        openhouse$beta_wire(w, new TilePos(x, y, z), d == 0 ? Side.NORTH : d == 1 ? Side.EAST : d == 2 ? Side.SOUTH : d == 3 ? Side.WEST : Side.NONE, ci);
    }
}
