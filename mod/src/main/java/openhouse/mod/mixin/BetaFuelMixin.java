package openhouse.mod.mixin;

import net.minecraft.core.item.Item;
import net.minecraft.core.crafting.LookupFuelFurnace;
import net.minecraft.core.crafting.LookupFuelFurnaceBlast;
import net.minecraft.core.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = LookupFuelFurnace.class, remap = false)
public abstract class BetaFuelMixin {
    @Inject(method = "getFuelYield(Lnet/minecraft/core/item/ItemStack;)I", at = @At("RETURN"), cancellable = true, require = 0)
    private void openhouse$beta_fuel(ItemStack s, CallbackInfoReturnable<Integer> ci) {
        if (s == null || ci.getReturnValue() != 0 || (Object) this instanceof LookupFuelFurnaceBlast || !openhouse.mod.beta.ml.ModLoader.any()) return;
        int n = openhouse.mod.beta.Recipes.fuel(s);
        if (n > 0) ci.setReturnValue(n);
    }
    @Inject(method = "getFuelYield(I)I", at = @At("RETURN"), cancellable = true, require = 0)
    private void openhouse$beta_fuel7(int id, CallbackInfoReturnable<Integer> ci) {
        if (id > 0 && id < Item.itemsList.length && Item.itemsList[id] != null) openhouse$beta_fuel(new ItemStack(Item.itemsList[id]), ci);
    }
}
