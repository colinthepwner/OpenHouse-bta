package openhouse.mod.mixin;

import net.minecraft.core.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ItemStack.class, remap = false)
public abstract class ItemFromMixin {
    @Inject(method = "getItemDescription", at = @At("RETURN"), cancellable = true, require = 0)
    private void openhouse$from(CallbackInfoReturnable<String> cir) {
        String s = cir.getReturnValue();
        if (s == null || s.isEmpty()) cir.setReturnValue(openhouse.mod.ItemFrom.desc((ItemStack) (Object) this));
    }
}
