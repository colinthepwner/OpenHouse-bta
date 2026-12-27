package openhouse.mod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "turniplabs.halplibe.helper.BlockBuilder", remap = false)
public abstract class LateBlockItemMixin {
    @Inject(method = "build(Ljava/lang/String;Ljava/lang/String;ILnet/minecraft/core/block/BlockLogicSupplier;)Lnet/minecraft/core/block/Block;", at = @At("RETURN"), require = 0, remap = false)
    private void openhouse$late_item(CallbackInfoReturnable<Object> cir) {
        openhouse.mod.LateItem.make(cir.getReturnValue());
    }
}
