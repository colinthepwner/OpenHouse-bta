package openhouse.mod.mixin;

import net.minecraft.core.player.gamemode.Gamemode;
import net.minecraft.core.player.inventory.container.ContainerInventory;
import net.minecraft.core.player.inventory.menu.MenuInventory;
import openhouse.mod.beta.SMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Gamemode.class, remap = false)
public abstract class BetaMenuMixin {
    @Inject(method = "getInventoryMenu", at = @At("RETURN"), cancellable = true, require = 0)
    private void openhouse$beta_menu(ContainerInventory i, CallbackInfoReturnable<MenuInventory> ci) {
        if (openhouse.mod.beta.ml.ModLoader.any() && i != null && ci.getReturnValue() != null) ci.setReturnValue(SMenu.his(ci.getReturnValue(), i.player));
    }
}
