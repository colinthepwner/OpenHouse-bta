package openhouse.mod.mixin;

import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePosc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = World.class, remap = false)
public abstract class SameDataMixin {
    @Inject(method = "setBlockDataNotify(Lnet/minecraft/core/world/pos/TilePosc;I)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$same(TilePosc p, int data, CallbackInfoReturnable<Boolean> cir) {
        World w = (World) (Object) this;
        if (!p.inBounds(w)) return;
        if (openhouse.mod.SameDataGuard.skip(w, p.x(), p.y(), p.z(), w.getBlockData(p), data)) cir.setReturnValue(false);
    }
}
