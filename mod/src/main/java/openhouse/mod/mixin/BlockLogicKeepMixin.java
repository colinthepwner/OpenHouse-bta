package openhouse.mod.mixin;

import net.minecraft.core.block.Block;
import net.minecraft.core.block.BlockLogic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Block.class, remap = false)
public abstract class BlockLogicKeepMixin {
    @Shadow private BlockLogic logic;

    @Inject(method = "init", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$keep_logic(CallbackInfo ci) { if (this.logic != null) ci.cancel(); }
}
