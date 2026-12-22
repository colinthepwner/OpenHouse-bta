package openhouse.mod.mixin;

import net.minecraft.core.player.inventory.container.ContainerInventory;
import net.minecraft.core.player.inventory.menu.MenuInventoryCreative;
import openhouse.mod.OlderCreative;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MenuInventoryCreative.class, remap = false)
public abstract class OlderCreativeMixin {
    @Inject(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/player/inventory/menu/MenuInventoryCreative;searchPage(Ljava/lang/String;)V"), require = 0)
    private void openhouse$older(ContainerInventory inv, CallbackInfo ci) {
        try { OlderCreative.fill(MenuInventoryCreative.creativeContents); } catch (Throwable ignored) { }
    }
}
