package openhouse.mod.mixin;

import net.minecraft.core.player.inventory.container.ContainerInventory;
import net.minecraft.core.player.inventory.menu.MenuInventory;
import openhouse.mod.beta.SMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = { "net.minecraft.core.player.gamemode.GamemodeSurvival", "net.minecraft.core.player.gamemode.GamemodeCreative" }, remap = false)
public abstract class BetaMenu7Mixin {
    @Inject(method = "getContainer", at = @At("RETURN"), cancellable = true, require = 0)
    private void openhouse$beta_menu7(ContainerInventory i, boolean single, CallbackInfoReturnable<MenuInventory> ci) {
        if (openhouse.mod.beta.ml.ModLoader.any() && i != null && ci.getReturnValue() != null) ci.setReturnValue(SMenu.his(ci.getReturnValue(), i.player));
    }
}
