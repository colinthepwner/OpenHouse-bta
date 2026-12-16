package openhouse.mod.mixin;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.container.Container;
import net.minecraft.core.player.inventory.slot.SlotResult;
import openhouse.mod.beta.STileEntity;
import openhouse.mod.beta.forge.ForgeHooks;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = SlotResult.class, remap = false)
public abstract class BetaForgeCraftMixin {
    @Shadow @Final private Container craftSlots;
    @Shadow private Player thePlayer;

    @Inject(method = "onTake", at = @At("HEAD"), require = 0)
    private void openhouse$beta_crafted(ItemStack s, CallbackInfo ci) {
        if (ForgeHooks.any_crafter()) ForgeHooks.onTakenFromCrafting(thePlayer, s, STileEntity.as_inv(craftSlots));
    }
}
